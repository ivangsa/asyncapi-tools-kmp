package com.asyncapi.kmp.generator.markdown

import com.asyncapi.kmp.generator.sampler.jsEntries

/**
 * `yaml@1.10` `YAML.stringify` with default options, for front matter (maps, lists, scalars). Strings are plain unless
 * they would read back as something else, then double-quoted (single-quoted when they contain `"` only); multi-line
 * strings use block literals. Not supported: line folding of long strings (lineWidth 80), anchors, comments.
 *
 * Upstream: eemeli/yaml 1.10 `stringify` (as markdown-template `components/FrontMatter.js` uses it).
 */
internal object YamlText {
    fun stringify(value: Any?): String {
        val sb = StringBuilder()
        when {
            value is Map<*, *> && value.isNotEmpty() -> block(sb, value, "")
            value is List<*> && value.isNotEmpty() -> block(sb, value, "")
            else -> sb.append(scalar(value, "")).append('\n')
        }
        return sb.toString()
    }

    private fun isBlock(value: Any?) = (value is Map<*, *> && value.isNotEmpty()) || (value is List<*> && value.isNotEmpty())

    private fun block(sb: StringBuilder, value: Any?, indent: String) {
        when (value) {
            is Map<*, *> -> {
                val entries = jsEntries(value.entries.associate { it.key.toString() to it.value })
                for ((k, v) in entries) {
                    sb.append(indent).append(string(k, indent)).append(':')
                    if (isBlock(v)) {
                        sb.append('\n')
                        block(sb, v, "$indent  ")
                    } else {
                        sb.append(' ').append(scalar(v, "$indent  ")).append('\n')
                    }
                }
            }
            is List<*> -> for (item in value) {
                sb.append(indent).append("- ")
                if (isBlock(item)) {
                    val nested = StringBuilder()
                    block(nested, item, "$indent  ")
                    sb.append(nested.substring(indent.length + 2))
                } else {
                    sb.append(scalar(item, "$indent  ")).append('\n')
                }
            }
        }
    }

    private fun scalar(value: Any?, indent: String): String = when (value) {
        null -> "null"
        is Boolean -> value.toString()
        is Number -> JsText.number(value)
        is String -> string(value, indent)
        is Map<*, *> -> "{}"
        is List<*> -> "[]"
        else -> string(value.toString(), indent)
    }

    private val CORE = listOf(
        Regex("^(?:~|null|Null|NULL)$"),
        Regex("^(?:true|True|TRUE|false|False|FALSE)$"),
        Regex("^[-+]?[0-9]+$"),
        Regex("^0o[0-7]+$"),
        Regex("^0x[0-9a-fA-F]+$"),
        Regex("^[-+]?(?:\\.[0-9]+|[0-9]+(?:\\.[0-9]*)?)(?:[eE][-+]?[0-9]+)?$"),
        Regex("^[-+]?\\.(?:inf|Inf|INF)$"),
        Regex("^\\.(?:nan|NaN|NAN)$"),
    )

    private const val INDICATORS = "{[]},#&*!|>'\"%@`"

    private fun string(s: String, indent: String): String {
        if ('\n' in s) {
            val chomp = if (s.endsWith("\n")) "" else "-"
            val body = s.removeSuffix("\n").split('\n').joinToString("\n") { if (it.isEmpty()) it else indent + it }
            return "|$chomp\n$body"
        }
        val quote = s.isEmpty() || s != s.trim() || s[0] in INDICATORS ||
            s.startsWith("- ") || s.startsWith("? ") || s.startsWith(": ") || s == "-" || s == "?" || s == ":" ||
            ": " in s || " #" in s || s.endsWith(":") || CORE.any { it.matches(s) }
        if (!quote) return s
        if ('"' in s && '\'' !in s) return "'$s'"
        return JsText.json(s)
    }
}
