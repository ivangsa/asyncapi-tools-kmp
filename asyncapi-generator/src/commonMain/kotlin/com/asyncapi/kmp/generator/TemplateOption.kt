package com.asyncapi.kmp.generator

import com.asyncapi.kmp.parser.AsyncApiDiagnostic
import kotlin.jvm.JvmStatic

/** Type of a [TemplateOption]; [id] is the manifest spelling. */
public enum class TemplateOptionType(public val id: String) {
    /** Any text. Scalars from `--config` are taken as their text. */
    STRING("string"),
    /** `true`/`false` (text: case-insensitive). */
    BOOLEAN("boolean"),
    /** Integer ([Long]) or decimal ([Double]). */
    NUMBER("number"),
    /** One of [TemplateOption.values] (exact text). */
    ENUM("enum"),
    /**
     * A JSON or YAML file (OQ27): given as a path; the caller that reads files (the CLI, relative to its working
     * directory) replaces it with the parsed content before generation. API callers may pass the content directly
     * (a map, list or scalar from `--config`/code). The generator itself does no I/O: a path that reaches a template
     * is still text.
     */
    FILE("file"),
    ;

    public companion object {
        /** Type spelled [id], `null` when unknown. */
        @JvmStatic
        public fun fromId(id: String): TemplateOptionType? = entries.firstOrNull { it.id == id }
    }
}

/**
 * Documented, typed option of a **Template set** (manifest `options.<name>`), set with `-p name=value` or `--config`.
 *
 * @property name option name (the `-p` key)
 * @property type value type
 * @property description help text
 * @property defaultValue value when not given, already typed; `null` = none
 * @property required a value must be given when there is no [defaultValue]
 * @property values allowed values of an [TemplateOptionType.ENUM] option (empty otherwise)
 *
 * Upstream: zenwave-sdk `io.zenwave360.sdk.doc.DocumentedOption`, `templating.sets.TemplateSetOption`
 */
public class TemplateOption internal constructor(
    public val name: String,
    public val type: TemplateOptionType,
    public val description: String,
    public val defaultValue: Any?,
    public val required: Boolean,
    public val values: List<String>,
) {
    override fun toString(): String = "TemplateOption(name=$name, type=${type.id})"

    /** [raw] (text from `-p`, or a `--config`/manifest value) as a value of [type]; problem text on failure. */
    internal fun coerce(raw: Any): Coerced = when (type) {
        TemplateOptionType.STRING ->
            if (raw is String || raw is Boolean || raw is Number) Coerced(scalarText(raw)) else Coerced(error = "expected string")
        TemplateOptionType.BOOLEAN -> when {
            raw is Boolean -> Coerced(raw)
            raw is String && raw.trim().equals("true", ignoreCase = true) -> Coerced(true)
            raw is String && raw.trim().equals("false", ignoreCase = true) -> Coerced(false)
            else -> Coerced(error = "expected boolean (true or false), got ${shown(raw)}")
        }
        TemplateOptionType.NUMBER -> coerceNumber(raw)?.let { Coerced(it) } ?: Coerced(error = "expected number, got ${shown(raw)}")
        TemplateOptionType.ENUM -> {
            val text = if (raw is String || raw is Boolean || raw is Number) scalarText(raw) else null
            if (text != null && text in values) Coerced(text) else Coerced(error = "expected one of: ${values.joinToString(", ")}; got ${shown(raw)}")
        }
        TemplateOptionType.FILE -> Coerced(raw)
    }

    internal class Coerced(val value: Any? = null, val error: String? = null)
}

/**
 * Option values of a run, typed and in declaration order: given values (`-p` over `--config`) else manifest defaults;
 * options with neither are absent. [values] is `null` when [diagnostics] has an error.
 */
public class ResolvedOptions internal constructor(
    public val values: Map<String, Any?>?,
    public val diagnostics: List<AsyncApiDiagnostic>,
) {
    /** `true` when no diagnostic is an error. */
    public val isValid: Boolean get() = values != null
}

private val NUMBER = Regex("""-?(?:[0-9]+(?:\.[0-9]*)?|\.[0-9]+)(?:[eE][+-]?[0-9]+)?""")
private val INTEGER = Regex("""-?[0-9]{1,18}""")

private fun coerceNumber(raw: Any): Number? = when (raw) {
    is Int -> raw.toLong()
    is Short -> raw.toLong()
    is Byte -> raw.toLong()
    is Long -> raw
    is Double -> raw.takeIf { it.isFinite() }
    is Float -> raw.toDouble().takeIf { it.isFinite() }
    is String -> {
        val text = raw.trim()
        when {
            INTEGER.matches(text) -> text.toLong()
            NUMBER.matches(text) -> text.toDouble().takeIf { it.isFinite() }
            else -> null
        }
    }
    else -> null
}

/** Text of a scalar; integral doubles without `.0` so JVM and JS agree. */
private fun scalarText(value: Any): String =
    if (value is Double && value.isFinite() && value == kotlin.math.floor(value) && kotlin.math.abs(value) < 1e15) {
        value.toLong().toString()
    } else {
        value.toString()
    }

private fun shown(value: Any): String = when (value) {
    is String -> "'$value'"
    is Map<*, *> -> "object"
    is List<*> -> "list"
    else -> scalarText(value)
}
