package com.asyncapi.kmp.parser

import com.asyncapi.kmp.parser.bundle.BundleOptions
import com.asyncapi.kmp.parser.bundle.Bundler
import com.asyncapi.kmp.parser.bundle.resolveBundlePath
import com.asyncapi.kmp.parser.validation.DocumentValidation
import com.asyncapi.kmp.parser.validation.LoaderConfig
import io.zenwave360.jsonrefparser.RefParser
import io.zenwave360.jsonrefparser.io.DocumentLoader
import io.zenwave360.jsonrefparser.io.InMemoryLoader
import io.zenwave360.jsonrefparser.io.defaultLoaders
import io.zenwave360.jsonrefparser.model.AuthenticationValue
import io.zenwave360.jsonrefparser.model.ParsedDocument
import kotlin.coroutines.cancellation.CancellationException
import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic

class AsyncApiParser private constructor(
    private val options: AsyncApiParserOptions,
    private var delegate: RefParser,
) {
    val uri: String get() = delegate.uri

    @JvmOverloads
    constructor(
        uri: String,
        options: AsyncApiParserOptions = AsyncApiParserOptions(),
    ) : this(options, RefParser(uri, options.refParserOptions))

    private var parsed = false
    private var sourceDocument: ParsedDocument? = null
    private var effectiveDocument: ParsedDocument? = null
    private var effectiveRoot: Any? = null
    private var version: AsyncApiVersion = AsyncApiVersion.UNKNOWN
    private val diagnostics = mutableListOf<AsyncApiDiagnostic>()
    private var authentication: List<AuthenticationValue> = emptyList()
    /** Chain set on [delegate] (JSRP: a later call replaces an earlier one). Null: JSRP default chain (non-JVM only). */
    private var loaderConfig: LoaderConfig? = null

    /** Last [withLoaders] / [withDefaultLoaders] call as given; [loaderConfig] is the chain actually set. */
    private var userLoaders: LoaderConfig? = null
    /** Root document loader of [fromText] (kept first in the chain). */
    private var inMemory: DocumentLoader? = null

    init {
        applyArchiveChain()
    }

    fun withAuthentication(vararg auth: AuthenticationValue): AsyncApiParser = configured {
        authentication = auth.toList()
        delegate = delegate.withAuthentication(*auth)
        applyArchiveChain()
    }

    fun withLoaders(vararg loaders: DocumentLoader): AsyncApiParser = withLoaders(loaders.toList())

    fun withLoaders(loaders: List<DocumentLoader>): AsyncApiParser = configured {
        configureLoaders(LoaderConfig(loaders.toList(), replaceChain = true))
    }

    fun withDefaultLoaders(vararg loaders: DocumentLoader): AsyncApiParser = withDefaultLoaders(loaders.toList())

    fun withDefaultLoaders(loaders: List<DocumentLoader>): AsyncApiParser = configured {
        configureLoaders(LoaderConfig(loaders.toList(), replaceChain = false))
    }

    private fun configureLoaders(config: LoaderConfig) {
        userLoaders = config
        if (applyArchiveChain()) return
        loaderConfig = config
        delegate = if (config.replaceChain) delegate.withLoaders(config.loaders) else delegate.withDefaultLoaders(config.loaders)
    }

    /**
     * JVM: puts the `classpath:`/`jar:` loaders ([archiveDocumentLoaders]) right after the root in-memory loader, before
     * JSRP's file loader (which would claim `jar:` URIs). Same chain JSRP builds otherwise: defaults (with
     * [authentication]), custom default loaders replacing a default of the same class. `false` (nothing done) when
     * the platform has no archive loaders.
     */
    private fun applyArchiveChain(): Boolean {
        val archives = archiveDocumentLoaders()
        if (archives.isEmpty()) return false
        val user = userLoaders
        val chain = when {
            user == null -> listOfNotNull(inMemory) + archives + defaultLoaders(authentication)
            user.replaceChain -> user.loaders.filterIsInstance<InMemoryLoader>() + archives + user.loaders.filterNot { it is InMemoryLoader }
            else -> listOfNotNull(inMemory) + archives + mergeDefaultLoaders(defaultLoaders(authentication), user.loaders)
        }
        loaderConfig = LoaderConfig(chain, replaceChain = true)
        delegate = delegate.withLoaders(chain)
        return true
    }

    suspend fun parse(): AsyncApiParser {
        diagnostics.clear()
        delegate.parse()
        val parsedDocument = delegate.getParsedDocument()
        sourceDocument = copyDocumentGraph(parsedDocument)
        effectiveDocument = copyDocumentGraph(parsedDocument)
        effectiveRoot = effectiveDocument!!.root
        version = parseVersion(sourceDocument!!)
        parsed = true
        return this
    }

    suspend fun dereference(): AsyncApiParser {
        if (!parsed) parse()
        delegate.dereference()
        refreshEffective(delegate.getParsedDocument())
        return this
    }

    suspend fun mergeAllOf(): AsyncApiParser {
        if (!parsed) parse()
        delegate.mergeAllOf()
        refreshEffective(delegate.getParsedDocument())
        return this
    }

    fun applyTraits(): AsyncApiParser {
        check(parsed) { "parse() or dereference() must be called before applyTraits()" }
        val root = effectiveRoot.asMutableStringMap() ?: return this
        if (!version.isSupported) return this

        diagnostics += TraitsProcessor().apply(
            root = root,
            rules = AsyncApiTraitPresets.forVersion(version.major),
            handling = options.invalidTraitHandling,
            sourceLocations = sourceDocument!!.locations,
        )
        return this
    }

    /**
     * Converts non-JSON-Schema message schemas to JSON Schema in the effective graph (D4), as parser-js
     * `parseSchemas` with the Avro and OpenAPI schema parsers: 2.x message payloads by the message `schemaFormat`,
     * 3.x multi-format schemas (`{schemaFormat, schema}`) of message payloads/headers and component schemas.
     *
     * The converted schema replaces the original, which is kept in `x-parser-original-payload` on the message (2.x)
     * or the multi-format schema (3.x); `schemaFormat` is left unchanged. Supported formats: Avro 1.8.2/1.9.0, OpenAPI 3.0.0 Schema Objects.
     * AsyncAPI and JSON Schema draft-07 formats are left as is; other formats are left unconverted with a
     * `SCHEMA_FORMAT_UNSUPPORTED` warning, failed conversions with a `SCHEMA_FORMAT_CONVERSION_FAILED` error
     * (see [AsyncApiDocument.parserDiagnostics]). Schemas are not validated.
     *
     * Call after [dereference] and [applyTraits], before [assignParserIds]. Idempotent; the source view is never modified.
     */
    fun convertSchemaFormats(): AsyncApiParser {
        check(parsed) { "parse() or dereference() must be called before convertSchemaFormats()" }
        val root = effectiveRoot.asMutableStringMap() ?: return this
        if (!version.isSupported) return this
        diagnostics += SchemaFormatConverter(root, version.major, version.raw) { sourceDocument!!.locations[it] }.convert()
        return this
    }

    /**
     * Structural validation (D28). Opt-in: load errors, missing or unsupported `asyncapi`
     * (`asyncapi-is-asyncapi`), unresolved `$ref` (`invalid-ref`), and JSON Schema against the vendored
     * `@asyncapi/specs` schema of the document version (`asyncapi-document-resolved` /
     * `asyncapi-document-unresolved`). Results are added to [AsyncApiDocument.parserDiagnostics].
     * The effective graph is not modified. Document problems are diagnostics; this does not throw for them.
     *
     * Call on its own, or after [parse]. Idempotent for the validation codes above.
     *
     * Upstream: parser-js `packages/parser/src/validate.ts`, `src/ruleset/`.
     */
    suspend fun validate(): AsyncApiParser {
        if (!parsed && !parseOrFail()) return this
        diagnostics.removeAll { it.code in DocumentValidation.CODES }
        diagnostics += DocumentValidation.collect(uri, options.refParserOptions, delegate, loaderConfig)
        return this
    }

    /**
     * Writes the parser-js ids into the effective graph (D2), as parser-js does at the end of parsing:
     * `x-parser-message-name` on messages, `x-parser-schema-id` on schemas (component key, 2.x parameter key,
     * `$id`, or `<anonymous-schema-N>`) and, for 3.x, `x-parser-unique-object-id` on channels, operations and messages.
     * Values and counters match parser-js 3.x; existing ids are kept. The source view is never modified.
     *
     * Call after [dereference] (ids are written into shared `$ref` targets) and after [applyTraits] and
     * [convertSchemaFormats], the parser-js order. No-op for unsupported AsyncAPI versions.
     */
    fun assignParserIds(): AsyncApiParser {
        check(parsed) { "parse() or dereference() must be called before assignParserIds()" }
        val root = effectiveRoot.asMutableStringMap() ?: return this
        if (!version.isSupported) return this
        ParserIdAssigner(root, version.major).assign()
        return this
    }

    /**
     * Inlines external `$ref`s (and 2.x local `$ref`s / 3.x local `$ref`s that the spec does not require
     * to stay as Reference Objects) into the effective document. Extra [BundleOptions.files] are merged
     * left-to-right; [BundleOptions.base] wins. Circular `$ref`s stay as `$ref`. Document problems go to
     * [AsyncApiDocument.parserDiagnostics] (D33).
     *
     * Upstream: packages/bundler (`@asyncapi/bundler` 1.1.1)
     */
    suspend fun bundle(options: BundleOptions = BundleOptions()): AsyncApiParser {
        if (!parsed) {
            val resolved = resolveBundlePath(delegate.uri, options.baseDir)
            if (resolved != delegate.uri) {
                delegate = newRefParser(resolved)
            }
            // A main document that fails to load is a `parser` diagnostic, as in validate().
            if (!parseOrFail()) return this
        }
        val bundled = Bundler(
            options = options,
            newParser = { uri -> newRefParser(uri) },
            diagnostics = diagnostics,
        ).bundle(
            root = effectiveRoot,
            documentUri = uri,
            extraFiles = options.files,
        )
        replaceEffective(bundled)
        return this
    }

    fun getDocument(): AsyncApiDocument {
        check(parsed) { "parse() or dereference() must be called before getDocument()" }
        val root = effectiveRoot
        return AsyncApiDocument(
            version = version,
            source = sourceDocument!!,
            effective = effectiveDocument!!,
            effectiveRoot = root,
            effectiveSchema = root.asStringMap() ?: emptyMap(),
            parserDiagnostics = diagnostics.toList(),
        )
    }

    /** [parse], turning a load failure into a `parser` diagnostic. False when the document did not load. */
    private suspend fun parseOrFail(): Boolean {
        try {
            parse()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failed: Throwable) {
            failLoad(failed)
            return false
        }
        return true
    }

    private fun failLoad(error: Throwable) {
        val emptyRoot = emptyMap<String, Any?>()
        val empty = ParsedDocument(root = emptyRoot, schema = emptyMap(), locations = emptyMap())
        sourceDocument = empty
        effectiveDocument = empty
        effectiveRoot = emptyRoot
        version = AsyncApiVersion.UNKNOWN
        parsed = true
        diagnostics.clear()
        val message = generateSequence(error) { it.cause }
            .mapNotNull { it.message?.takeIf { text -> text.isNotBlank() } }
            .firstOrNull()
            ?: "failed to load document"
        diagnostics += AsyncApiDiagnostic(
            code = "parser",
            severity = AsyncApiDiagnosticSeverity.ERROR,
            message = message.take(500),
            pointer = "",
        )
    }

    private fun configured(block: () -> Unit): AsyncApiParser {
        check(!parsed) { "Parser configuration cannot change after parsing has started" }
        block()
        return this
    }

    private fun newRefParser(uri: String): RefParser {
        var parser = RefParser(uri, options.refParserOptions)
        if (authentication.isNotEmpty()) parser = parser.withAuthentication(*authentication.toTypedArray())
        val config = loaderConfig ?: return parser
        return if (config.replaceChain) parser.withLoaders(config.loaders) else parser.withDefaultLoaders(config.loaders)
    }

    private fun replaceEffective(root: Any?) {
        val source = sourceDocument ?: return
        val map = root.asStringMap() ?: emptyMap()
        effectiveDocument = source.copy(
            root = root,
            schema = map,
            resolvedRefs = emptyList(),
            originalAllOfs = emptyList(),
        )
        effectiveRoot = root
        version = parseVersionFromRoot(map)
    }

    private fun parseVersionFromRoot(root: Map<String, Any?>): AsyncApiVersion {
        val rawValue = root["asyncapi"]
        if (rawValue !is String) return version
        val match = VERSION.matchEntire(rawValue) ?: return version
        return AsyncApiVersion(
            raw = rawValue,
            major = match.groupValues[1].toInt(),
            minor = match.groupValues[2].toInt(),
            patch = match.groupValues[3].toInt(),
            suffix = match.groupValues[4].ifEmpty { null },
        )
    }

    private fun refreshEffective(parsedDocument: ParsedDocument) {
        val source = sourceDocument ?: copyDocumentGraph(parsedDocument)
        val effective = copyDocumentGraph(parsedDocument)
        sourceDocument = source.copy(
            documentLocations = parsedDocument.documentLocations,
            resolvedRefs = effective.resolvedRefs,
            originalAllOfs = effective.originalAllOfs,
            hasCircularRefs = parsedDocument.hasCircularRefs,
        )
        effectiveDocument = effective
        effectiveRoot = effective.root
    }

    private fun parseVersion(document: ParsedDocument): AsyncApiVersion {
        val root = document.root.asStringMap()
        if (root == null || !root.containsKey("asyncapi")) {
            diagnostics += versionDiagnostic(
                "ASYNCAPI_VERSION_MISSING",
                "The AsyncAPI document has no 'asyncapi' version",
                document,
            )
            return AsyncApiVersion.UNKNOWN
        }
        val rawValue = root["asyncapi"]
        if (rawValue !is String) {
            diagnostics += versionDiagnostic(
                "ASYNCAPI_VERSION_INVALID",
                "The AsyncAPI version must be a string",
                document,
            )
            return AsyncApiVersion(rawValue.toString(), -1, -1, -1)
        }

        val match = VERSION.matchEntire(rawValue)
        if (match == null) {
            diagnostics += versionDiagnostic(
                "ASYNCAPI_VERSION_INVALID",
                "Malformed AsyncAPI version: $rawValue",
                document,
            )
            return AsyncApiVersion(rawValue, -1, -1, -1)
        }

        val parsedVersion = AsyncApiVersion(
            raw = rawValue,
            major = match.groupValues[1].toInt(),
            minor = match.groupValues[2].toInt(),
            patch = match.groupValues[3].toInt(),
            suffix = match.groupValues[4].ifEmpty { null },
        )
        if (!parsedVersion.isSupported) {
            diagnostics += versionDiagnostic(
                "ASYNCAPI_VERSION_UNSUPPORTED",
                "Unsupported AsyncAPI major version: ${parsedVersion.major}",
                document,
            )
        }
        return parsedVersion
    }

    private fun versionDiagnostic(
        code: String,
        message: String,
        document: ParsedDocument,
    ) = AsyncApiDiagnostic(
        code = code,
        severity = AsyncApiDiagnosticSeverity.ERROR,
        message = message,
        pointer = "/asyncapi",
        sourceLocation = document.locations["/asyncapi"],
    )

    companion object {
        private val VERSION = Regex("""(\d+)\.(\d+)\.(\d+)((?:-[0-9A-Za-z.-]+)?(?:\+[0-9A-Za-z.-]+)?)""")

        @JvmStatic
        @JvmOverloads
        fun fromText(
            text: String,
            baseUri: String = "memory://anonymous",
            options: AsyncApiParserOptions = AsyncApiParserOptions(),
        ): AsyncApiParser = AsyncApiParser(
            options = options,
            delegate = RefParser.fromText(
                text = text,
                baseUri = baseUri,
                options = options.refParserOptions,
            ),
        ).apply {
            inMemory = InMemoryLoader(baseUri, text)
            applyArchiveChain()
        }
    }
}

private fun copyDocumentGraph(document: ParsedDocument): ParsedDocument {
    val copier = JsonGraphCopier()
    val root = copier.copy(document.root)
    return document.copy(
        root = root,
        schema = root.asStringMap() ?: emptyMap(),
        locations = document.locations.toMap(),
        documentLocations = document.documentLocations.mapValues { it.value.toMap() },
        resolvedRefs = document.resolvedRefs.map { resolvedRef ->
            resolvedRef.copy(
                resolvedTo = copier.copy(resolvedRef.resolvedTo),
                replacedValue = copier.copy(resolvedRef.replacedValue),
            )
        },
        originalAllOfs = document.originalAllOfs.map { originalAllOf ->
            originalAllOf.copy(
                mergedMap = requireNotNull(copier.copy(originalAllOf.mergedMap).asStringMap()),
                allOfItems = requireNotNull(copier.copy(originalAllOf.allOfItems) as? List<Any?>),
            )
        },
    )
}

/** JSRP `withDefaultLoaders` merge: a custom loader replaces the default of the same class, others are appended. */
private fun mergeDefaultLoaders(defaults: List<DocumentLoader>, custom: List<DocumentLoader>): List<DocumentLoader> {
    val out = defaults.toMutableList()
    for (loader in custom) {
        val index = out.indexOfFirst { it::class == loader::class }
        if (index >= 0) out[index] = loader else out += loader
    }
    return out
}
