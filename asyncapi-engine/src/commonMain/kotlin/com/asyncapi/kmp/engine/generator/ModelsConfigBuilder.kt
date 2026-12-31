package com.asyncapi.kmp.engine.generator

import com.asyncapi.kmp.engine.InternalEngineApi
import com.asyncapi.kmp.engine.errors.ApplicationError
import com.asyncapi.kmp.engine.errors.CliErrorCode
import com.asyncapi.kmp.modelina.config.ModelinaConfig
import com.asyncapi.kmp.modelina.config.ModelinaConfigException
import com.asyncapi.kmp.modelina.config.ModelinaLanguage
import com.asyncapi.kmp.modelina.config.ModelinaPresets

/**
 * `generate models` config (D29): `--config` map + `--preset` / `--option` / `--packageName` / `--namespace` →
 * [ModelinaConfig]. Shared by the CLI command and [com.asyncapi.kmp.engine.api.AsyncApiGeneration] (Maven plugin).
 * Language-specific flags go through [ensure] / [opt] / [complete] in the `languageFlags` callback of [build].
 */
@InternalEngineApi
public class ModelsConfigBuilder(
    private val language: ModelinaLanguage,
    /** Language as given (messages). */
    private val languageArg: String,
    private val map: MutableMap<String, Any?>,
) {
    private var slots: MutableList<PresetSlot>? = null

    /** `completeOptions` section. */
    var complete: MutableMap<String, Any?> = linkedMapOf()
        private set

    /** Adds (or merges options into) preset [name]. */
    fun ensure(name: String, opts: Map<String, Any?> = emptyMap()) {
        slots?.let { ensurePreset(language, it, name, opts) }
    }

    /** Generator option; dotted keys nest maps. */
    fun opt(key: String, value: Any?) = putDotted(section(map, "options"), key, value)

    fun build(
        presets: List<String>,
        options: List<String>,
        packageName: String?,
        namespace: String?,
        languageFlags: ModelsConfigBuilder.() -> Unit = {},
    ): ModelinaConfig {
        val declared = map["language"]
        if (declared != null) {
            val configLanguage = (declared as? String)?.let { ModelinaLanguage.fromId(it) }
            if (configLanguage != language) {
                throw ApplicationError(
                    CliErrorCode.CLI_OPTIONS_CONFLICT,
                    "Config language '$declared' does not match '$languageArg'.",
                    linkedMapOf("config" to declared.toString(), "language" to languageArg),
                )
            }
        }
        map["language"] = language.id
        slots = currentSlots(map)
        complete = section(map, "completeOptions")
        for (text in presets) {
            val (name, opts) = parsePreset(text)
            ensure(name, opts)
        }
        for (raw in options) {
            val eq = raw.indexOf('=')
            val key = if (eq > 0) raw.substring(0, eq).trim() else ""
            if (eq <= 0 || key.isEmpty() || key.split('.').any { it.isEmpty() }) {
                throw ApplicationError(CliErrorCode.CLI_FLAG_VALUE_INVALID, "Invalid --option '$raw' (expected k=v).")
            }
            opt(key, coerce(raw.substring(eq + 1).trim()))
        }
        languageFlags()
        if (language in PACKAGE_LANGUAGES) packageName?.takeIf { it.isNotBlank() }?.let { complete["packageName"] = it }
        namespace?.takeIf { it.isNotBlank() }?.let { value ->
            when (language) {
                ModelinaLanguage.CSHARP, ModelinaLanguage.PHP, ModelinaLanguage.BLOOD -> complete["namespace"] = value
                ModelinaLanguage.CPLUSPLUS -> section(map, "options")["namespace"] = value
                else -> {}
            }
        }
        slots?.let { if (it.isEmpty()) map.remove("presets") else map["presets"] = writeSlots(it) }
        val optionsMap = map["options"] as? Map<*, *>
        if (optionsMap != null && optionsMap.isEmpty()) map.remove("options")
        requireNames()
        val processor = section(map, "processor")
        if (!processor.containsKey("avro")) processor["avro"] = true
        return try {
            ModelinaConfig.fromMap(map)
        } catch (error: ModelinaConfigException) {
            throw ApplicationError(CliErrorCode.CLI_FLAG_VALUE_INVALID, error.message ?: "Invalid Modelina config.", cause = error)
        }
    }

    private fun requireNames() {
        val complete = map["completeOptions"] as? Map<*, *>
        val options = map["options"] as? Map<*, *>
        when {
            language in PACKAGE_LANGUAGES -> {
                val name = (complete?.get("packageName") as? String)?.takeIf { it.isNotBlank() }
                if (name == null) throw ApplicationError(CliErrorCode.MODEL_GENERATION_FAILED, packageMessage(display(language)))
            }
            language == ModelinaLanguage.CSHARP || language == ModelinaLanguage.PHP -> {
                val name = (complete?.get("namespace") as? String)?.takeIf { it.isNotBlank() }
                if (name == null) throw ApplicationError(CliErrorCode.MODEL_GENERATION_FAILED, namespaceMessage(display(language)))
            }
            language == ModelinaLanguage.CPLUSPLUS -> {
                val name = (options?.get("namespace") as? String)?.takeIf { it.isNotBlank() }
                if (name == null) throw ApplicationError(CliErrorCode.MODEL_GENERATION_FAILED, namespaceMessage("C++"))
            }
        }
    }

    companion object {
        /** `--config` value as a mutable plain copy. */
        fun copyConfig(value: Map<*, *>): MutableMap<String, Any?> {
            @Suppress("UNCHECKED_CAST")
            return copyPlain(value) as MutableMap<String, Any?>
        }
    }
}

private val PACKAGE_LANGUAGES = setOf(
    ModelinaLanguage.JAVA,
    ModelinaLanguage.GO,
    ModelinaLanguage.KOTLIN,
    ModelinaLanguage.PYTHON,
    ModelinaLanguage.DART,
    ModelinaLanguage.SCALA,
)


private val INTEGER = Regex("-?(0|[1-9]\\d*)")

private fun display(language: ModelinaLanguage): String = when (language) {
    ModelinaLanguage.JAVA -> "Java"
    ModelinaLanguage.GO -> "Go"
    ModelinaLanguage.KOTLIN -> "Kotlin"
    ModelinaLanguage.PYTHON -> "Python"
    ModelinaLanguage.DART -> "Dart"
    ModelinaLanguage.SCALA -> "Scala"
    ModelinaLanguage.CSHARP -> "C#"
    ModelinaLanguage.PHP -> "PHP"
    ModelinaLanguage.CPLUSPLUS -> "C++"
    else -> language.id
}

private fun packageMessage(display: String) =
    "In order to generate models to $display, we need to know which package they are under. Add `--packageName=PACKAGENAME` to set the desired package name."

private fun namespaceMessage(display: String) =
    "In order to generate models to $display, we need to know which namespace they are under. Add `--namespace=NAMESPACE` to set the desired namespace."

private class PresetSlot(var name: String, val options: MutableMap<String, Any?>)

private fun currentSlots(map: MutableMap<String, Any?>): MutableList<PresetSlot>? {
    val raw = map["presets"] ?: return mutableListOf()
    if (raw !is List<*>) return null
    val slots = mutableListOf<PresetSlot>()
    for (item in raw) {
        when (item) {
            is String -> slots += PresetSlot(item, linkedMapOf())
            is Map<*, *> -> {
                val name = item["name"] as? String ?: return null
                val opts = item["options"]
                val copied = linkedMapOf<String, Any?>()
                if (opts is Map<*, *>) opts.forEach { (key, value) -> if (key is String) copied[key] = value }
                else if (opts != null) return null
                slots += PresetSlot(name, copied)
            }
            else -> return null
        }
    }
    return slots
}

private fun ensurePreset(language: ModelinaLanguage, slots: MutableList<PresetSlot>, name: String, opts: Map<String, Any?>) {
    val canonical = ModelinaPresets.canonicalName(language, name)
    val wanted = canonical ?: name
    val existing = slots.find { slot -> (ModelinaPresets.canonicalName(language, slot.name) ?: slot.name) == wanted }
    if (existing == null) {
        slots += PresetSlot(wanted, LinkedHashMap(opts))
    } else {
        existing.name = wanted
        existing.options.putAll(opts)
    }
}

private fun writeSlots(slots: List<PresetSlot>): List<Any?> = slots.map { slot ->
    if (slot.options.isEmpty()) slot.name else linkedMapOf("name" to slot.name, "options" to slot.options)
}

private fun parsePreset(text: String): Pair<String, Map<String, Any?>> {
    val colon = text.indexOf(':')
    if (colon < 0) {
        if (text.isBlank()) badPreset(text)
        return text to emptyMap()
    }
    val name = text.substring(0, colon)
    if (name.isBlank()) badPreset(text)
    val rest = text.substring(colon + 1)
    if (rest.isEmpty()) return name to emptyMap()
    val opts = linkedMapOf<String, Any?>()
    for (part in rest.split(',')) {
        val eq = part.indexOf('=')
        if (eq <= 0) badPreset(text)
        val key = part.substring(0, eq).trim()
        if (key.isEmpty()) badPreset(text)
        opts[key] = coerce(part.substring(eq + 1).trim())
    }
    return name to opts
}

private fun badPreset(text: String): Nothing =
    throw ApplicationError(CliErrorCode.CLI_FLAG_VALUE_INVALID, "Invalid --preset '$text' (expected name or name:k=v,k2=v2).")

private fun coerce(raw: String): Any = when {
    raw == "true" -> true
    raw == "false" -> false
    INTEGER.matches(raw) -> {
        val number = raw.toLongOrNull()
        if (number != null && number in Int.MIN_VALUE.toLong()..Int.MAX_VALUE.toLong()) number.toInt() else raw
    }
    else -> raw
}

private fun putDotted(root: MutableMap<String, Any?>, key: String, value: Any?) {
    val parts = key.split('.')
    var cursor = root
    for (part in parts.dropLast(1)) {
        val next = cursor[part]
        if (next is MutableMap<*, *>) {
            @Suppress("UNCHECKED_CAST")
            cursor = next as MutableMap<String, Any?>
        } else {
            val created = linkedMapOf<String, Any?>()
            cursor[part] = created
            cursor = created
        }
    }
    cursor[parts.last()] = value
}

private fun section(map: MutableMap<String, Any?>, key: String): MutableMap<String, Any?> {
    when (val raw = map[key]) {
        null -> {
            val created = linkedMapOf<String, Any?>()
            map[key] = created
            return created
        }
        is MutableMap<*, *> -> {
            @Suppress("UNCHECKED_CAST")
            return raw as MutableMap<String, Any?>
        }
        is Map<*, *> -> {
            val copy = linkedMapOf<String, Any?>()
            raw.forEach { (k, v) -> if (k is String) copy[k] = v }
            map[key] = copy
            return copy
        }
        else -> throw ApplicationError(CliErrorCode.CLI_FLAG_VALUE_INVALID, "$key: expected object")
    }
}

private fun copyPlain(value: Any?): Any? = when (value) {
    is Map<*, *> -> linkedMapOf<String, Any?>().apply {
        value.forEach { (key, item) -> if (key is String) put(key, copyPlain(item)) }
    }
    is List<*> -> value.map { copyPlain(it) }
    else -> value
}
