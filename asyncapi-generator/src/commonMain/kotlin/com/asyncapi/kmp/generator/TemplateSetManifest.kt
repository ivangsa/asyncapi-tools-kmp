package com.asyncapi.kmp.generator

import com.asyncapi.kmp.handlebars.CompileOptions
import com.asyncapi.kmp.modelina.config.ModelinaConfig
import com.asyncapi.kmp.parser.AsyncApiDiagnostic
import com.asyncapi.kmp.parser.AsyncApiDiagnosticSeverity
import kotlin.coroutines.cancellation.CancellationException
import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic

/**
 * **Manifest** of a **Template set** (D36): `asyncapi-template.yaml`.
 *
 * ```yaml
 * name: my-sdk                       # required
 * description: Java SDK
 * asyncapi: ">=3.0.0 <4.0.0"         # accepted document versions (npm-semver subset, OQ27); absent = any 3.x
 * options:                           # documented, typed options (-p name=value, --config)
 *   packageName: {type: string, description: Java package, required: true}
 *   style: {type: enum, values: [imperative, reactive], default: imperative}
 * handlebars: {compat: true, ignoreStandalone: true}  # optional compile options (all false by default)
 * models:                           # optional Modelina config (D29)
 *   target: "src/main/java/{{dotPath packageName}}/model"   # optional output directory (expression), default: output root
 *   language: java
 *   completeOptions: {packageName: "{{packageName}}.model"} # string values may use {{ }} expressions (OQ27)
 * templates:
 *   - {slot: producerByService, template: Producer.java.hbs, target: "{{serviceName}}.java", when: "...", overwrite: true}
 * ```
 * Read with [parse] (YAML/JSON text) or [fromMap]; problems are diagnostics, never exceptions. Unknown keys are
 * warnings. Template files, `partials/` and `helpers/` are checked when the set is loaded/rendered, not here.
 *
 * @property name set name
 * @property description help text
 * @property asyncapi accepted `asyncapi` version range, `null` = any version the generator supports (3.x)
 * @property options declared options, in manifest order
 * @property templates `templates[]`, in manifest order
 * @property models Modelina config generated with the set (as written, expressions not rendered), `null` = no models
 * @property modelsTarget `models.target`: output directory of the models (expression rendered with the options),
 * `null` = output root
 * @property handlebars Handlebars compile options of templates, partials, `target`, `when` and `models` expressions
 *
 * Upstream: zenwave-sdk `templating.sets.TemplateSetManifest`, `TemplateSetManifestParser` (`zenwave-templates.yml`);
 * generator `lib/templates/config/validator.js` (required/unknown params)
 */
public class TemplateSetManifest internal constructor(
    public val name: String,
    public val description: String,
    public val asyncapi: String?,
    public val options: List<TemplateOption>,
    public val templates: List<TemplateEntry>,
    public val models: ModelinaConfig?,
    public val modelsTarget: String? = null,
    /** `models` map without `target`: rendered per run (string values may hold `{{ }}` expressions), then decoded. */
    internal val modelsSource: Map<String, Any?>? = null,
    public val handlebars: HandlebarsOptions = HandlebarsOptions(),
) {
    private val range: VersionRange? = asyncapi?.let { VersionRange.parse(it) }

    /** Declared option named [name], `null` when not declared. */
    public fun option(name: String): TemplateOption? = options.firstOrNull { it.name == name }

    /**
     * `null` when the set accepts [document]: AsyncAPI 3.x ([AsyncApiSemantics.check]) inside the [asyncapi] range;
     * else the reason ([AsyncApiSemantics.VERSION_UNSUPPORTED] or [VERSION_OUT_OF_RANGE]).
     */
    public fun checkDocument(document: Map<String, Any?>): AsyncApiDiagnostic? {
        AsyncApiSemantics.check(document)?.let { return it }
        val version = document["asyncapi"] as String
        val parsed = VersionRange.Version.parse(version)
        if (range == null || (parsed != null && range.matches(parsed))) return null
        return AsyncApiDiagnostic(
            code = VERSION_OUT_OF_RANGE,
            severity = AsyncApiDiagnosticSeverity.ERROR,
            message = "AsyncAPI version '$version' is not accepted by template set '$name' (asyncapi: '$asyncapi')",
            pointer = "/asyncapi",
        )
    }

    /**
     * Option values of a run (D36 precedence): [parameters] (`-p name=value`, last wins) over [config] (`--config`
     * values, typed or text) over manifest defaults. Text is converted to the option type. Errors: malformed `-p`,
     * unknown option (with a suggestion), wrong type/enum value, required option without value.
     *
     * Besides [options], the [BUILT_IN_OPTIONS] of the generator are accepted (OQ27): present in the values only
     * when given (the engine applies their defaults); a list in [config] for `operationIds`, `excludeOperationIds`,
     * `bindingTypes` is joined with `,`. A manifest option named like a built-in filter replaces its declaration
     * (`role` is reserved, [RESERVED_OPTION_NAMES]).
     */
    @JvmOverloads
    public fun resolveOptions(parameters: List<String> = emptyList(), config: Map<String, Any?> = emptyMap()): ResolvedOptions {
        val diagnostics = mutableListOf<AsyncApiDiagnostic>()
        val declared = options + BUILT_IN_OPTIONS.filter { option(it.name) == null }
        val given = LinkedHashMap<String, Any>()
        for ((key, value) in config) {
            if (value == null) continue
            given[key] = if (value is List<*> && option(key) == null && key in BUILT_IN_LIST_OPTIONS) value.joinToString(",") else value
        }
        for (parameter in parameters) {
            val eq = parameter.indexOf('=')
            if (eq <= 0) {
                diagnostics += optionError(OPTION_INVALID, "invalid parameter '$parameter': expected name=value")
                continue
            }
            given[parameter.substring(0, eq)] = parameter.substring(eq + 1)
        }
        for (key in given.keys) {
            if (declared.any { it.name == key }) continue
            val hint = suggestion(key, declared.map { it.name })?.let { " (did you mean '$it'?)" }.orEmpty()
            diagnostics += optionError(OPTION_UNKNOWN, "template set '$name' has no option '$key'$hint")
        }
        val values = LinkedHashMap<String, Any?>()
        for (option in declared) {
            val raw = given[option.name]
            if (raw == null) {
                if (option.defaultValue != null) {
                    values[option.name] = option.defaultValue
                } else if (option.required) {
                    diagnostics += optionError(OPTION_REQUIRED, "template set '$name' requires option '${option.name}'")
                }
                continue
            }
            val coerced = option.coerce(raw)
            if (coerced.error != null) {
                diagnostics += optionError(OPTION_INVALID, "option '${option.name}': ${coerced.error}")
            } else {
                values[option.name] = coerced.value
            }
        }
        val failed = diagnostics.any { it.severity == AsyncApiDiagnosticSeverity.ERROR }
        return ResolvedOptions(if (failed) null else values, diagnostics)
    }

    override fun toString(): String = "TemplateSetManifest(name=$name)"

    public companion object {
        /** Built-in option `role` (`provider`/`client`; engine default `provider`, D34). */
        public const val OPTION_ROLE: String = "role"

        /** Built-in option `operationIds`: comma-separated operation ids to include (all when absent). */
        public const val OPTION_OPERATION_IDS: String = "operationIds"

        /** Built-in option `excludeOperationIds`: comma-separated operation ids to skip. */
        public const val OPTION_EXCLUDE_OPERATION_IDS: String = "excludeOperationIds"

        /** Built-in option `bindingTypes`: comma-separated binding protocols to keep (all when absent). */
        public const val OPTION_BINDING_TYPES: String = "bindingTypes"

        /**
         * Generator options every set accepts without declaring them (OQ27(2), D34 filters): [OPTION_ROLE] (enum) and the
         * operation filters (strings, comma-separated lists). No defaults here: values only when given.
         */
        @JvmStatic
        public val BUILT_IN_OPTIONS: List<TemplateOption> = listOf(
            TemplateOption(OPTION_ROLE, TemplateOptionType.ENUM, "Role of the generated code: provider or client (default provider)", null, false, listOf("provider", "client")),
            TemplateOption(OPTION_OPERATION_IDS, TemplateOptionType.STRING, "Operation ids to include, comma-separated (all when absent)", null, false, emptyList()),
            TemplateOption(OPTION_EXCLUDE_OPERATION_IDS, TemplateOptionType.STRING, "Operation ids to exclude, comma-separated", null, false, emptyList()),
            TemplateOption(OPTION_BINDING_TYPES, TemplateOptionType.STRING, "Binding protocols to include, comma-separated (all when absent)", null, false, emptyList()),
        )

        private val BUILT_IN_LIST_OPTIONS = setOf(OPTION_OPERATION_IDS, OPTION_EXCLUDE_OPERATION_IDS, OPTION_BINDING_TYPES)

        /**
         * Names a manifest option may not have (manifest error): template-context keys the engine sets above the
         * options (`asyncapi`, `options`, `role`) and every slot context key (`serviceName`, `channelOperationIds`, ...).
         */
        @JvmStatic
        public val RESERVED_OPTION_NAMES: Set<String> = linkedSetOf("asyncapi", "options", OPTION_ROLE) + SlotWalker.CONTEXT_KEYS

        /** Manifest file name at the root of a set. */
        public const val FILE_NAME: String = "asyncapi-template.yaml"

        /** Diagnostic code: the manifest is not valid (pointer = manifest location). */
        public const val MANIFEST_INVALID: String = "TEMPLATE_MANIFEST_INVALID"

        /** Diagnostic code (warning): unknown manifest key, ignored. */
        public const val MANIFEST_UNKNOWN_KEY: String = "TEMPLATE_MANIFEST_UNKNOWN_KEY"

        /** Diagnostic code: the document's `asyncapi` version is outside the manifest range ([checkDocument]). */
        public const val VERSION_OUT_OF_RANGE: String = "ASYNCAPI_VERSION_OUT_OF_RANGE"

        /** Diagnostic code: malformed `-p` or a value not of the option's type ([resolveOptions]). */
        public const val OPTION_INVALID: String = "TEMPLATE_OPTION_INVALID"

        /** Diagnostic code: option not declared by the manifest ([resolveOptions]). */
        public const val OPTION_UNKNOWN: String = "TEMPLATE_OPTION_UNKNOWN"

        /** Diagnostic code: required option without value ([resolveOptions]). */
        public const val OPTION_REQUIRED: String = "TEMPLATE_OPTION_REQUIRED"

        /**
         * Reads a manifest from YAML (or JSON) [text]. [source] names the file in diagnostics
         * ([AsyncApiDiagnostic.source]). Suspend: the YAML reader is (no I/O is done). Java: [fromMap].
         */
        public suspend fun parse(text: String, source: String = FILE_NAME): ManifestResult {
            val value = try {
                parseYaml(text, source)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                return ManifestResult(null, listOf(manifestError("", "cannot parse YAML: ${e.message}", source)))
            }
            return ManifestDecoder(source).decode(value)
        }

        /** Reads a manifest from map-contract values (parsed YAML/JSON). [source] names the file in diagnostics. */
        @JvmStatic
        @JvmOverloads
        public fun fromMap(value: Any?, source: String = FILE_NAME): ManifestResult = ManifestDecoder(source).decode(value)
    }
}

/**
 * Manifest `handlebars`: handlebars.js compile options a set may turn on, to port handlebars.java templates as they
 * are. All `false` by default (handlebars.js behavior).
 *
 * @property compat a simple name not found in the current context is looked up in the parent contexts (handlebars.js
 * `compat`; handlebars.java resolves parent scopes by default), so no `@root.`/`../` is needed inside blocks
 * @property ignoreStandalone tags alone on a line keep the line's whitespace and line break (handlebars.js
 * `ignoreStandalone`; handlebars.java `prettyPrint=false`, its default)
 * @property preventIndent standalone partials are not indented (handlebars.js `preventIndent`)
 */
public class HandlebarsOptions @JvmOverloads constructor(
    public val compat: Boolean = false,
    public val ignoreStandalone: Boolean = false,
    public val preventIndent: Boolean = false,
) {
    internal fun compileOptions(noEscape: Boolean, srcName: String? = null): CompileOptions = CompileOptions(
        compat = compat,
        ignoreStandalone = ignoreStandalone,
        preventIndent = preventIndent,
        noEscape = noEscape,
        srcName = srcName,
    )

    override fun toString(): String = "HandlebarsOptions(compat=$compat, ignoreStandalone=$ignoreStandalone, preventIndent=$preventIndent)"

    internal companion object {
        /** Manifest keys, in documentation order. */
        val KEYS: Set<String> = linkedSetOf("compat", "ignoreStandalone", "preventIndent")
    }
}

/** Outcome of reading a manifest: [manifest] is `null` when [diagnostics] has an error. */
public class ManifestResult internal constructor(
    public val manifest: TemplateSetManifest?,
    public val diagnostics: List<AsyncApiDiagnostic>,
) {
    /** `true` when no diagnostic is an error. */
    public val isValid: Boolean get() = manifest != null
}

internal fun manifestError(pointer: String, message: String, source: String, code: String = TemplateSetManifest.MANIFEST_INVALID) =
    AsyncApiDiagnostic(code, AsyncApiDiagnosticSeverity.ERROR, message, pointer, source = source)

private fun optionError(code: String, message: String) = AsyncApiDiagnostic(code, AsyncApiDiagnosticSeverity.ERROR, message)

/** Closest of [candidates] to [name] (upstream generator `getParamSuggestion`: Levenshtein), `null` if none is close. */
private fun suggestion(name: String, candidates: List<String>): String? =
    candidates.map { levenshtein(name.lowercase(), it.lowercase()) to it }
        .filter { (d, c) -> d <= maxOf(2, c.length / 3) }
        .minByOrNull { it.first }?.second

private fun levenshtein(a: String, b: String): Int {
    var prev = IntArray(b.length + 1) { it }
    for (i in 1..a.length) {
        val cur = IntArray(b.length + 1)
        cur[0] = i
        for (j in 1..b.length) {
            cur[j] = minOf(prev[j] + 1, cur[j - 1] + 1, prev[j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1)
        }
        prev = cur
    }
    return prev[b.length]
}
