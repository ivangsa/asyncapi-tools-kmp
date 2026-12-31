package com.asyncapi.kmp.modelina.config

import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic

// Declarative Modelina configuration (D29): data only (plain values, no callbacks), decoded from map-contract values
// (`Map`/`List`/primitives, as parsed from JSON or YAML by the caller; this module has no text parser, D8/D1).

/** The 12 built-in output languages. [id] is the config spelling. */
public enum class ModelinaLanguage(public val id: String) {
    TYPESCRIPT("typescript"),
    CSHARP("csharp"),
    GO("go"),
    JAVA("java"),
    JAVASCRIPT("javascript"),
    DART("dart"),
    PYTHON("python"),
    RUST("rust"),
    KOTLIN("kotlin"),
    PHP("php"),
    CPLUSPLUS("cplusplus"),
    SCALA("scala"),
    BLOOD("blood"),
    ;

    public companion object {
        /** Language for a config/CLI [id] (case-insensitive; `golang` is accepted for [GO]); `null` if unknown. */
        @JvmStatic
        public fun fromId(id: String): ModelinaLanguage? {
            val wanted = id.lowercase()
            if (wanted == "golang") return GO
            return entries.firstOrNull { it.id == wanted }
        }
    }
}

/**
 * One built-in preset to apply, in order, after the default preset.
 *
 * @property name canonical preset name of the language (see [ModelinaPresets]); upstream constant names such as
 * `TS_COMMON_PRESET` are accepted as aliases
 * @property options preset options by name (the preset option data class properties)
 */
public data class PresetConfig @JvmOverloads constructor(
    val name: String,
    val options: Map<String, Any?> = emptyMap(),
)

/**
 * How `generateToFiles` writes the models.
 *
 * @property asPackage write a package instead of the plain model files: a crate for Rust (`Cargo.toml`, `src/lib.rs`,
 * models in `src/`), the models and `package.blood` for Blood; an error for the other languages
 */
public data class FileOptions @JvmOverloads constructor(
    val asPackage: Boolean = false,
)

/** One validation problem of a config: [path] like `presets[1].options.marshalling`, then the [message]. */
public data class ConfigError(val path: String, val message: String) {
    override fun toString(): String = "${path.ifEmpty { "config" }}: $message"
}

/** A config is invalid; [errors] lists every problem found. The message has one `path: message` line per error. */
public class ModelinaConfigException(public val errors: List<ConfigError>) :
    IllegalArgumentException(errors.joinToString("\n"))

/**
 * Everything needed to run Modelina on an input, as plain data.
 *
 * Config keys (see `docs/porting/cli-port.md` for the per-language reference):
 * `language`, `options`, `completeOptions`, `fileOptions`, `presets`, `processor`.
 *
 * Not expressible (callbacks): custom `typeMapping`, `constraints`, custom presets, dependency manager, logger.
 * Use the generators directly for those.
 *
 * @property language output language
 * @property options generator options of the language (`<Lang>Options` properties, `indentation`); none of
 * `presets`, `processorOptions`, `typeMapping`, `constraints`, ...
 * @property completeOptions complete-model options of the language (`<Lang>CompleteModelOptions`, e.g. `packageName`);
 * `null` = render the scattered models (`generate`), non-null (even empty) = render complete models (imports,
 * package/namespace). `generateToFiles` always renders complete models.
 * @property fileOptions file output options
 * @property presets built-in presets, run in order after the default preset
 * @property processor input processing: `jsonSchema{allowInheritance, ignoreAdditionalProperties,
 * ignoreAdditionalItems, interpretSingleEnumAsConst, propertyNameForAdditionalProperties}`,
 * `openapi{includeComponentSchemas}`, `avro` (opt-in, D22)
 */
public data class ModelinaConfig @JvmOverloads constructor(
    val language: ModelinaLanguage,
    val options: Map<String, Any?> = emptyMap(),
    val completeOptions: Map<String, Any?>? = null,
    val fileOptions: FileOptions = FileOptions(),
    val presets: List<PresetConfig> = emptyList(),
    val processor: Map<String, Any?> = emptyMap(),
) {
    /** Throws [ModelinaConfigException] if the config is invalid (unknown or mistyped options, unknown presets, ...). */
    public fun validate() {
        val errors = ConfigErrors()
        LanguageBindings.of(language).plan(this, errors)
        errors.throwIfAny()
    }

    /** The config as map-contract values (inverse of [fromMap]); only non-default sections are included. */
    public fun toMap(): Map<String, Any?> {
        val map = LinkedHashMap<String, Any?>()
        map["language"] = language.id
        if (options.isNotEmpty()) map["options"] = options
        if (completeOptions != null) map["completeOptions"] = completeOptions
        if (fileOptions != FileOptions()) map["fileOptions"] = mapOf("asPackage" to fileOptions.asPackage)
        if (presets.isNotEmpty()) {
            map["presets"] = presets.map { p ->
                if (p.options.isEmpty()) mapOf("name" to p.name) else mapOf("name" to p.name, "options" to p.options)
            }
        }
        if (processor.isNotEmpty()) map["processor"] = processor
        return map
    }

    public companion object {
        /**
         * Decodes and strictly validates a config given as map-contract values (parsed JSON/YAML). A preset may be
         * a bare name (`- common`) or `{name, options}`.
         *
         * @throws ModelinaConfigException on unknown keys, wrong types, unknown languages/presets/options; every
         * error has a path such as `presets[1].options.marshalling: expected boolean`
         */
        @JvmStatic
        public fun fromMap(value: Any?): ModelinaConfig {
            val errors = ConfigErrors()
            val config = decode(value, errors)
            errors.throwIfAny()
            return config!!
        }

        private fun decode(value: Any?, errors: ConfigErrors): ModelinaConfig? {
            val root = readObject(value, "", errors) ?: return null
            val languageText = root.requiredString("language")
            val language = languageText?.let {
                ModelinaLanguage.fromId(it) ?: null.also { _ ->
                    root.error("language", "unknown language '$it' (expected one of: ${ModelinaLanguage.entries.joinToString(", ") { l -> l.id }})")
                }
            }
            val options = root.sectionMap("options", errors)
            val completeOptions = if (root.raw("completeOptions") == null) null else root.sectionMap("completeOptions", errors)
            val fileOptions = root.obj("fileOptions") { FileOptions(asPackage = it.boolean("asPackage", false)) } ?: FileOptions()
            val presets = readPresets(root, errors)
            val processor = root.sectionMap("processor", errors)
            root.finish()
            if (language == null || errors.list.isNotEmpty()) return null
            val config = ModelinaConfig(language, options, completeOptions, fileOptions, presets, processor)
            LanguageBindings.of(language).plan(config, errors)
            return config
        }

        private fun ObjReader.sectionMap(key: String, errors: ConfigErrors): Map<String, Any?> =
            readMap(raw(key), pathOf(key), errors) ?: emptyMap()

        private fun readPresets(root: ObjReader, errors: ConfigErrors): List<PresetConfig> {
            val raw = root.raw("presets") ?: return emptyList()
            if (raw !is List<*>) {
                root.error("presets", "expected list")
                return emptyList()
            }
            return raw.mapIndexedNotNull { i, item ->
                val path = "presets[$i]"
                when (item) {
                    is String -> PresetConfig(item)
                    is Map<*, *> -> decodeObject(item, path, errors) { r ->
                        val name = r.requiredString("name")
                        val options = readMap(r.raw("options"), r.pathOf("options"), errors) ?: emptyMap()
                        name?.let { PresetConfig(it, options) }
                    }
                    else -> null.also { errors.add(path, "expected preset name or object") }
                }
            }
        }
    }
}
