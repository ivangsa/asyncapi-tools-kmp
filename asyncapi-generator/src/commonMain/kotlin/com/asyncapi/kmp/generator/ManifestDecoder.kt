package com.asyncapi.kmp.generator

import com.asyncapi.kmp.modelina.config.ModelinaConfig
import com.asyncapi.kmp.modelina.config.ModelinaConfigException
import com.asyncapi.kmp.parser.AsyncApiDiagnostic
import com.asyncapi.kmp.parser.AsyncApiDiagnosticSeverity
import io.zenwave360.jsonrefparser.SchemaText

/**
 * YAML/JSON text → map-contract values, with the YAML reader of the AsyncAPI parser (json-schema-ref-parser-kmp `SchemaText.parse`).
 * `$ref`s are kept as is.
 */
internal fun parseYaml(text: String, source: String): Any? = SchemaText.parse(text, "memory://$source")

/**
 * Decodes and validates a manifest map, collecting every problem as a diagnostic (pointer into the manifest).
 *
 * Upstream: zenwave-sdk `templating.sets.TemplateSetManifestParser`
 */
internal class ManifestDecoder(private val source: String) {
    private val diagnostics = mutableListOf<AsyncApiDiagnostic>()

    fun decode(value: Any?): ManifestResult {
        val root = obj(value, "") ?: return result(null)
        unknownKeys(root, "", ROOT_KEYS)
        val name = string(root, "name", "", required = true)
        val description = string(root, "description", "", required = false).orEmpty()
        val asyncapi = string(root, "asyncapi", "", required = false)
        if (asyncapi != null && VersionRange.parse(asyncapi) == null) {
            error("/asyncapi", "invalid version range '$asyncapi'")
        }
        val options = options(root["options"])
        val templates = templates(root["templates"])
        val handlebars = root["handlebars"]?.let { handlebars(it) } ?: HandlebarsOptions()
        val modelsMap = root["models"]?.let { obj(it, "/models") }
        val modelsTarget = modelsMap?.let { string(it, MODELS_TARGET, "/models", required = false) }
        val modelsSource = modelsMap?.filterKeys { it != MODELS_TARGET }
        val models = modelsSource?.let { models(it) }
        if (templates.isEmpty() && root["models"] == null && diagnostics.none { it.pointer == "/templates" }) {
            error("", "template set declares no templates and no models")
        }
        val failed = diagnostics.any { it.severity == AsyncApiDiagnosticSeverity.ERROR }
        return result(if (failed || name == null) null else TemplateSetManifest(name, description, asyncapi, options, templates, models, modelsTarget, modelsSource, handlebars))
    }

    private fun result(manifest: TemplateSetManifest?) = ManifestResult(manifest, diagnostics.toList())

    private fun options(value: Any?): List<TemplateOption> {
        if (value == null) return emptyList()
        val map = obj(value, "/options") ?: return emptyList()
        return map.mapNotNull { (name, spec) -> option(name, spec, "/options/${escape(name)}") }
    }

    private fun option(name: String, value: Any?, pointer: String): TemplateOption? {
        if (name.isEmpty() || name.contains('=')) {
            error(pointer, "invalid option name '$name' (non-empty, no '=')")
            return null
        }
        if (name in TemplateSetManifest.RESERVED_OPTION_NAMES) {
            error(pointer, "option name '$name' is reserved: it is a template context key set by the generator")
            return null
        }
        val spec = obj(value ?: emptyMap<String, Any?>(), pointer) ?: return null
        unknownKeys(spec, pointer, OPTION_KEYS)
        val typeText = string(spec, "type", pointer, required = false)
        val type = if (typeText == null) TemplateOptionType.STRING else TemplateOptionType.fromId(typeText)
        if (type == null) {
            error("$pointer/type", "unknown type '$typeText' (expected one of: ${TemplateOptionType.entries.joinToString(", ") { it.id }})")
        }
        val values = stringList(spec["values"], "$pointer/values")
        if (type == TemplateOptionType.ENUM && values.isEmpty()) error("$pointer/values", "required (non-empty) for enum options")
        if (type != null && type != TemplateOptionType.ENUM && spec["values"] != null) error("$pointer/values", "only for enum options")
        val required = boolean(spec, "required", pointer) ?: false
        val description = string(spec, "description", pointer, required = false).orEmpty()
        if (type == null) return null
        val untyped = TemplateOption(name, type, description, null, required, values)
        val default = spec["default"]?.let { raw ->
            val coerced = untyped.coerce(raw)
            if (coerced.error != null) error("$pointer/default", coerced.error)
            coerced.value
        }
        return TemplateOption(name, type, description, default, required, values)
    }

    private fun templates(value: Any?): List<TemplateEntry> {
        if (value == null) return emptyList()
        if (value !is List<*>) {
            error("/templates", "expected list (got ${kind(value)})")
            return emptyList()
        }
        return value.mapIndexedNotNull { i, entry -> template(entry, "/templates/$i") }
    }

    private fun template(value: Any?, pointer: String): TemplateEntry? {
        val map = obj(value, pointer) ?: return null
        unknownKeys(map, pointer, TEMPLATE_KEYS)
        val slotText = string(map, "slot", pointer, required = true)
        val slot = slotText?.let { TemplateSlot.fromId(it) }
        if (slotText != null && slot == null) {
            error("$pointer/slot", "unknown slot '$slotText' (expected one of: ${TemplateSlot.entries.joinToString(", ") { it.id }})")
        }
        val template = string(map, "template", pointer, required = true)
        if (template != null && !isRelativePath(template)) {
            error("$pointer/template", "must be a relative path inside the set (got '$template')")
        }
        val target = string(map, "target", pointer, required = true)
        val condition = string(map, "when", pointer, required = false)
        val overwrite = boolean(map, "overwrite", pointer) ?: true
        if (slot == null || template == null || target == null) return null
        return TemplateEntry(slot, template, target, condition, overwrite)
    }

    private fun handlebars(value: Any): HandlebarsOptions? {
        val map = obj(value, "/handlebars") ?: return null
        unknownKeys(map, "/handlebars", HandlebarsOptions.KEYS)
        return HandlebarsOptions(
            compat = boolean(map, "compat", "/handlebars") ?: false,
            ignoreStandalone = boolean(map, "ignoreStandalone", "/handlebars") ?: false,
            preventIndent = boolean(map, "preventIndent", "/handlebars") ?: false,
        )
    }

    private fun models(value: Any): ModelinaConfig? =
        try {
            ModelinaConfig.fromMap(value).also { it.validate() }
        } catch (e: ModelinaConfigException) {
            for (err in e.errors) error("/models${configPointer(err.path)}", err.message)
            null
        }

    // --- readers -------------------------------------------------------------------------------------------------

    private fun obj(value: Any?, pointer: String): Map<String, Any?>? {
        if (value !is Map<*, *>) {
            error(pointer, "expected object (got ${kind(value)})")
            return null
        }
        val out = LinkedHashMap<String, Any?>()
        for ((k, v) in value) {
            if (k is String) out[k] = v else error(pointer, "keys must be strings")
        }
        return out
    }

    private fun string(map: Map<String, Any?>, key: String, pointer: String, required: Boolean): String? {
        val value = map[key]
        if (value == null) {
            if (required) error("$pointer/$key", "required")
            return null
        }
        if (value !is String || (required && value.isBlank())) {
            error("$pointer/$key", if (value is String) "must not be blank" else "expected string (got ${kind(value)})")
            return null
        }
        return value
    }

    private fun boolean(map: Map<String, Any?>, key: String, pointer: String): Boolean? {
        val value = map[key] ?: return null
        if (value !is Boolean) error("$pointer/$key", "expected boolean (got ${kind(value)})")
        return value as? Boolean
    }

    private fun stringList(value: Any?, pointer: String): List<String> {
        if (value == null) return emptyList()
        if (value !is List<*>) {
            error(pointer, "expected list (got ${kind(value)})")
            return emptyList()
        }
        return value.mapIndexedNotNull { i, v ->
            if (v is String) v else null.also { error("$pointer/$i", "expected string (got ${kind(v)})") }
        }
    }

    private fun unknownKeys(map: Map<String, Any?>, pointer: String, known: Set<String>) {
        for (key in map.keys) {
            if (key in known) continue
            diagnostics += AsyncApiDiagnostic(
                TemplateSetManifest.MANIFEST_UNKNOWN_KEY,
                AsyncApiDiagnosticSeverity.WARNING,
                "unknown key '$key' (ignored; expected: ${known.joinToString(", ")})",
                "$pointer/${escape(key)}",
                source = source,
            )
        }
    }

    private fun error(pointer: String, message: String) {
        diagnostics += manifestError(pointer, message, source)
    }

    private companion object {
        /** `models.target`: output directory of the models (expression); the other `models` keys are the Modelina config. */
        const val MODELS_TARGET = "target"

        val ROOT_KEYS = linkedSetOf("name", "description", "asyncapi", "options", "handlebars", "models", "templates")
        val OPTION_KEYS = linkedSetOf("type", "description", "default", "required", "values")
        val TEMPLATE_KEYS = linkedSetOf("slot", "template", "target", "when", "overwrite")

        // Explicit classes (D15).
        val CONFIG_INDEX = Regex("""\[([0-9]+)\]""")

        fun kind(value: Any?): String = when (value) {
            null -> "null"
            is String -> "string"
            is Boolean -> "boolean"
            is Number -> "number"
            is Map<*, *> -> "object"
            is List<*> -> "list"
            else -> "value"
        }

        fun escape(token: String): String = token.replace("~", "~0").replace("/", "~1")

        /** Modelina config path (`presets[1].options.x`) → JSON pointer suffix (`/presets/1/options/x`). */
        fun configPointer(path: String): String =
            if (path.isEmpty()) "" else "/" + path.replace(CONFIG_INDEX, ".$1").split('.').filter { it.isNotEmpty() }.joinToString("/") { escape(it) }

        /** Relative, inside the set: no leading `/` or `\`, no drive letter, no `..` segment. */
        fun isRelativePath(path: String): Boolean {
            if (path.isBlank() || path.startsWith("/") || path.startsWith("\\") || (path.length > 1 && path[1] == ':')) return false
            return path.split('/', '\\').none { it == ".." }
        }
    }
}
