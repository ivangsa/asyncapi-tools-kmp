package com.asyncapi.kmp.parser.validation

import com.asyncapi.kmp.parser.AsyncApiDiagnostic
import com.asyncapi.kmp.parser.AsyncApiDiagnosticSeverity
import com.asyncapi.kmp.parser.IdentitySet
import com.asyncapi.kmp.parser.pointerChild
import io.zenwave360.jsonrefparser.RefParser
import io.zenwave360.jsonrefparser.io.DocumentLoader
import io.zenwave360.jsonrefparser.model.MissingRefException
import io.zenwave360.jsonrefparser.model.OnMissing
import io.zenwave360.jsonrefparser.model.ParsedDocument
import io.zenwave360.jsonrefparser.model.RefParserOptions
import io.zenwave360.jsonrefparser.model.SourceLocation
import kotlin.coroutines.cancellation.CancellationException

/**
 * Structural validation of one document (D28). Uses a private parser so the caller's graph is left as it is.
 * Upstream: parser-js `packages/parser/src/validate.ts`, `src/ruleset/`.
 */
internal object DocumentValidation {
    val CODES: Set<String> = setOf(
        "parser",
        "asyncapi-is-asyncapi",
        "invalid-ref",
        "asyncapi-document-resolved",
        "asyncapi-document-unresolved",
    )

    private const val LATEST = "3.1.0"

    suspend fun collect(
        uri: String,
        options: RefParserOptions,
        delegate: RefParser,
        loaders: LoaderConfig?,
    ): List<AsyncApiDiagnostic> {
        var probing = delegate.withOptions(options.copy(onMissing = OnMissing.SKIP))
        // Custom and default loaders alike report failures as MissingRefException so a failing `$ref` is `invalid-ref`.
        if (loaders != null) {
            val wrapped = loaders.loaders.map { ErrorCapturingLoader(it) }
            probing = if (loaders.replaceChain) probing.withLoaders(wrapped) else probing.withDefaultLoaders(wrapped)
        }
        try {
            completing { probing.parse() }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failed: Throwable) {
            return listOf(loadDiagnostic(failed))
        }

        val unresolved = probing.getParsedDocument()
        val root = unresolved.root
        val out = mutableListOf<AsyncApiDiagnostic>()
        isAsyncApi(root, unresolved)?.let { out += it }

        val schemaVersion = SpecSchemaValidator.schemaVersion((root as? Map<*, *>)?.get("asyncapi"))
        if (schemaVersion != null) {
            val errors = SpecSchemaValidator.validate(SpecSchemaValidator.schema(schemaVersion, resolved = false), root)
            for (pointer in SpecSchemaValidator.unresolvedPointers(errors)) {
                out += schemaDiagnostic(
                    code = "asyncapi-document-unresolved",
                    pointer = pointer,
                    message = "Referencing in this place is not allowed",
                    document = unresolved,
                    atUri = uri,
                )
            }
        }

        val refs = collectRefs(root)
        val resolved = try {
            completing { probing.dereference() }
            probing.getParsedDocument()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Throwable) {
            null
        }

        out += invalidRefs(refs, resolved, uri, unresolved)
        if (schemaVersion != null) {
            val graph = resolved?.root ?: root
            val errors = SpecSchemaValidator.validate(SpecSchemaValidator.schema(schemaVersion, resolved = true), graph)
            val index = if (resolved != null && uri.startsWith("file:")) RefIndex(resolved, uri) else null
            for (pointer in SpecSchemaValidator.resolvedPointers(errors)) {
                val mapped = index?.map(pointer)
                val atPointer = mapped?.pointer ?: pointer
                val atUri = mapped?.uri ?: uri
                out += schemaDiagnostic(
                    code = "asyncapi-document-resolved",
                    pointer = atPointer,
                    message = "Does not match AsyncAPI $schemaVersion schema",
                    document = resolved ?: unresolved,
                    atUri = atUri,
                    source = mapped?.source,
                )
            }
        }
        return out
    }

    private fun isAsyncApi(root: Any?, document: ParsedDocument): AsyncApiDiagnostic? {
        val obj = root as? Map<*, *>
        val version = obj?.get("asyncapi")
        val message = when {
            obj == null || version !is String ->
                "This is not an AsyncAPI document. The \"asyncapi\" field as string is missing."
            version !in VendoredSpecSchemas.versions ->
                "Version \"$version\" is not supported. Please use \"$LATEST\" (latest) version of the specification."
            else -> return null
        }
        return AsyncApiDiagnostic(
            code = "asyncapi-is-asyncapi",
            severity = AsyncApiDiagnosticSeverity.ERROR,
            message = message,
            pointer = "",
            sourceLocation = document.locations[""],
        )
    }

    private fun invalidRefs(
        refs: List<FoundRef>,
        resolved: ParsedDocument?,
        mainUri: String,
        unresolved: ParsedDocument,
    ): List<AsyncApiDiagnostic> {
        val out = mutableListOf<AsyncApiDiagnostic>()
        val seenMissing = HashSet<String>()
        for (ref in refs) {
            if (ref.local) {
                if (!ref.localTargetExists) {
                    out += refDiagnostic(ref, "'${ref.ref}' does not exist", unresolved)
                }
                continue
            }
            if (resolved != null && wasResolved(ref, resolved, mainUri)) continue
            val url = normUri(resolveAgainst(mainUri, ref.ref))
            val loaded = resolved != null && fileLoaded(resolved, url)
            if (!loaded && !seenMissing.add(url)) continue
            out += refDiagnostic(ref, "Cannot resolve '${ref.ref}'", unresolved)
        }
        return out
    }

    private fun wasResolved(ref: FoundRef, document: ParsedDocument, mainUri: String): Boolean =
        document.resolvedRefs.any { resolved ->
            norm(resolved.sourceUri ?: mainUri) == norm(mainUri) && resolved.sourcePointer == ref.pointer
        }

    private fun fileLoaded(document: ParsedDocument, normalized: String): Boolean {
        if (document.documentLocations.keys.any { normUri(it) == normalized }) return true
        return document.resolvedRefs.any { resolved -> resolved.targetUri?.let { normUri(it) == normalized } == true }
    }

    private class FoundRef(val pointer: String, val ref: String, val local: Boolean, val localTargetExists: Boolean)

    /** `$ref` objects in source order. Does not walk inside a `$ref` (JSRP `resolveRef`). Identity stops anchor cycles. */
    private fun collectRefs(root: Any?): List<FoundRef> {
        val found = mutableListOf<FoundRef>()
        val seen = IdentitySet()
        fun walk(value: Any?, pointer: String) {
            when (value) {
                is Map<*, *> -> {
                    if (!seen.add(value)) return
                    val ref = value["\$ref"]
                    if (ref is String) {
                        val local = ref.substringBefore('#').isEmpty()
                        found += FoundRef(pointer, ref, local, local && localTargetExists(root, ref))
                        return
                    }
                    value.forEach { (key, child) ->
                        if (key is String) walk(child, pointerChild(pointer, key))
                    }
                }
                is List<*> -> {
                    if (!seen.add(value)) return
                    value.forEachIndexed { index, child -> walk(child, pointerChild(pointer, index.toString())) }
                }
            }
        }
        walk(root, "")
        return found
    }

    private fun localTargetExists(root: Any?, ref: String): Boolean {
        val fragment = ref.substringAfter('#', "")
        if (fragment.isEmpty() || fragment == "/") return root != null
        if (!fragment.startsWith("/")) return false
        var current = root
        for (raw in fragment.substring(1).split('/')) {
            val token = decodePointerToken(raw)
            current = when (current) {
                is Map<*, *> -> if (current.containsKey(token)) current[token] else return false
                is List<*> -> {
                    val index = token.toIntOrNull() ?: return false
                    if (index !in current.indices) return false
                    current[index]
                }
                else -> return false
            }
        }
        return true
    }

    private fun refDiagnostic(ref: FoundRef, message: String, document: ParsedDocument): AsyncApiDiagnostic {
        val pointer = pointerChild(ref.pointer, "\$ref")
        return AsyncApiDiagnostic(
            code = "invalid-ref",
            severity = AsyncApiDiagnosticSeverity.ERROR,
            message = message,
            pointer = pointer,
            sourceLocation = document.locations[pointer] ?: document.locations[ref.pointer],
        )
    }

    private fun schemaDiagnostic(
        code: String,
        pointer: String,
        message: String,
        document: ParsedDocument,
        atUri: String,
        source: String? = null,
    ) = AsyncApiDiagnostic(
        code = code,
        severity = AsyncApiDiagnosticSeverity.ERROR,
        message = message,
        pointer = pointer,
        sourceLocation = findLocation(document, atUri, pointer),
        source = source,
    )

    private fun loadDiagnostic(error: Throwable): AsyncApiDiagnostic {
        val message = generateSequence(error) { it.cause }
            .mapNotNull { it.message?.takeIf { text -> text.isNotBlank() } }
            .firstOrNull()
            ?: "failed to load document"
        return AsyncApiDiagnostic(
            code = "parser",
            severity = AsyncApiDiagnosticSeverity.ERROR,
            message = message.take(500),
            pointer = "",
        )
    }

    private fun findLocation(document: ParsedDocument, uri: String, pointer: String): SourceLocation? {
        document.documentLocations[uri]?.get(pointer)?.let { return it }
        val wanted = norm(uri)
        document.documentLocations.entries.firstOrNull { norm(it.key) == wanted }?.value?.get(pointer)?.let { return it }
        return document.locations[pointer]
    }

    /**
     * Spectral `findAssociatedItemForPath`: a resolved path → where the value is defined, through `$ref`s.
     * [source] is a filesystem path when that file is not the main document.
     */
    private class RefIndex(document: ParsedDocument, private val mainUri: String) {
        private val refs = HashMap<String, Pair<String, String>>()

        init {
            for (resolved in document.resolvedRefs) {
                val sourcePointer = resolved.sourcePointer ?: continue
                val from = resolved.sourceUri ?: mainUri
                val fragment = resolved.refString.substringAfter('#', "")
                refs["${norm(from)}#$sourcePointer"] = (resolved.targetUri ?: from) to decodeFragment(fragment)
            }
        }

        fun map(pointer: String): Mapped {
            var uri = mainUri
            var current = ""
            val segments = if (pointer.isEmpty()) emptyList() else pointer.substring(1).split('/')
            for (segment in segments) {
                current = "$current/$segment"
                var guard = 0
                while (guard++ < 50) {
                    val target = refs["${norm(uri)}#$current"] ?: break
                    uri = target.first
                    current = target.second
                }
            }
            val source = if (norm(uri) == norm(mainUri)) null else fileSystemPath(uri)
            return Mapped(source, current, uri)
        }
    }

    private class Mapped(val source: String?, val pointer: String, val uri: String)

    internal class ErrorCapturingLoader(private val inner: DocumentLoader) : DocumentLoader {
        override fun canLoad(uri: String): Boolean = inner.canLoad(uri)
        override suspend fun load(uri: String): String =
            try {
                completing { inner.load(uri) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failed: Throwable) {
                val message = failed.message?.takeIf { it.isNotBlank() } ?: "failed to load $uri"
                throw MissingRefException(message, failed)
            }
    }
}

/** Loaders set on the parser: [replaceChain] true = `withLoaders`, false = `withDefaultLoaders`. */
internal class LoaderConfig(val loaders: List<DocumentLoader>, val replaceChain: Boolean)

private fun norm(uri: String): String = uri.lowercase().replace('\\', '/')

/** File identity: `file:///C:/a` and `file://C:/a` compare equal. Other schemes keep their path. */
private fun normUri(uri: String): String {
    var value = uri.substringBefore('#').substringBefore('?').replace('\\', '/').lowercase()
    if (value.startsWith("file:")) {
        value = value.removePrefix("file:")
        while (value.startsWith("/")) value = value.substring(1)
    }
    return value.trimEnd('/')
}

private fun decodeFragment(fragment: String): String =
    fragment.replace("%7B", "{").replace("%7D", "}").replace("%20", " ")

private fun decodePointerToken(token: String): String =
    decodeFragment(token).replace("~1", "/").replace("~0", "~")

private fun fileSystemPath(uri: String): String {
    val path = uri.substringBefore('#').removePrefix("file://").removePrefix("/").let { stripped ->
        if (Regex("^[A-Za-z]:").containsMatchIn(stripped)) stripped else "/$stripped"
    }
    return path.replace('\\', '/')
}

/** Resolve [ref] (no fragment) against [baseUri]. Common code: no `java.net`. */
private fun resolveAgainst(baseUri: String, ref: String): String {
    val raw = ref.substringBefore('#')
    if (raw.isEmpty()) return baseUri.substringBefore('#')
    if ("://" in raw) return raw
    val base = baseUri.substringBefore('#').substringBefore('?')
    val schemeSep = base.indexOf("://")
    val origin: String
    val basePath: String
    if (schemeSep < 0) {
        origin = ""
        basePath = base
    } else {
        val pathStart = base.indexOf('/', schemeSep + 3)
        if (pathStart < 0) {
            origin = base
            basePath = "/"
        } else {
            origin = base.substring(0, pathStart)
            basePath = base.substring(pathStart)
        }
    }
    val slash = basePath.lastIndexOf('/')
    val directory = if (slash < 0) "/" else basePath.substring(0, slash + 1)
    val combined = if (raw.startsWith("/")) raw else directory + raw
    return origin + normalizeDots(combined)
}

private fun normalizeDots(path: String): String {
    val absolute = path.startsWith("/")
    val parts = mutableListOf<String>()
    for (part in path.split('/')) {
        when (part) {
            "", "." -> Unit
            ".." -> if (parts.isNotEmpty()) parts.removeAt(parts.lastIndex) else if (!absolute) parts += ".."
            else -> parts += part
        }
    }
    val joined = parts.joinToString("/")
    return if (absolute) "/$joined" else joined
}
