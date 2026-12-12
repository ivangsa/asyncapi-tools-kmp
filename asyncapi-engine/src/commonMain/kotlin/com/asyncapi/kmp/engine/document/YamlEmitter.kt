package com.asyncapi.kmp.engine.document

import com.asyncapi.kmp.engine.InternalEngineApi
import com.asyncapi.kmp.engine.output.JsonText

/**
 * Small block-style YAML 1.2 emitter for the map contract (maps with insertion order, lists, scalars).
 * No YAML emitter is available on the KMP classpath (the reference parser only reads YAML).
 * Strings are plain when unambiguous, else double-quoted with JSON escapes (valid YAML); multi-line strings
 * are always double-quoted. Anchors/aliases/comments do not exist in plain values.
 */
@InternalEngineApi
public object YamlEmitter {
    fun emit(value: Any?): String {
        if (isInline(value)) return inline(value) + "\n"
        val lines = mutableListOf<String>()
        block(value, 0, lines)
        return lines.joinToString("\n", postfix = "\n")
    }

    private fun isInline(v: Any?) = !(v is Map<*, *> && v.isNotEmpty()) && !(v is Iterable<*> && v.iterator().hasNext())

    private fun inline(v: Any?): String = when (v) {
        null -> "null"
        is Map<*, *> -> "{}"
        is Iterable<*> -> "[]"
        is Array<*> -> "[]"
        is Boolean -> v.toString()
        is String -> scalar(v)
        is Double, is Float -> v.toDouble().let { d ->
            when {
                d.isNaN() -> ".nan"
                d == Double.POSITIVE_INFINITY -> ".inf"
                d == Double.NEGATIVE_INFINITY -> "-.inf"
                else -> JsonText.stringify(d)
            }
        }
        is Number -> JsonText.stringify(v)
        else -> scalar(v.toString())
    }

    /** Appends the lines of a non-empty map/list [value] at [indent]. */
    private fun block(value: Any?, indent: Int, out: MutableList<String>) {
        val pad = " ".repeat(indent)
        when (value) {
            is Map<*, *> -> for ((k, v) in value) {
                val key = scalar(k.toString())
                when {
                    isInline(v) -> out += "$pad$key: ${inline(v)}"
                    else -> {
                        out += "$pad$key:"
                        block(v, indent + 2, out)
                    }
                }
            }
            is Iterable<*> -> for (item in value) {
                if (isInline(item)) {
                    out += "$pad- ${inline(item)}"
                } else {
                    val nested = mutableListOf<String>()
                    block(item, indent + 2, nested)
                    out += "$pad- " + nested.first().substring(indent + 2)
                    out.addAll(nested.drop(1))
                }
            }
            else -> out += pad + inline(value)
        }
    }

    private val reserved = setOf("null", "true", "false", "yes", "no", "on", "off", "y", "n", "~")
    private val numberLike = Regex("""^[-+]?(\d[\d_,]*)?(\.\d*)?([eE][-+]?\d+)?$|^0[xob][0-9a-fA-F_]+$|^\d{4}-\d{1,2}-\d{1,2}.*$|^\d+(:\d+)+(\.\d*)?$""")

    private fun scalar(s: String): String = if (isPlainSafe(s)) s else quoted(s)

    private fun isPlainSafe(s: String): Boolean {
        if (s.isEmpty() || s.lowercase() in reserved || numberLike.matches(s)) return false
        if (!(s[0].isAsciiLetterOrDigit() || s[0] == '_' || s[0] == '/' || s[0] == '$' || s[0] == '.' && s.length > 1 && s[1].isAsciiLetterOrDigit())) return false
        if (s.last() == ' ' || s.last() == ':') return false
        if (s.startsWith(".") && s.lowercase().let { it == ".inf" || it == ".nan" }) return false
        for ((i, c) in s.withIndex()) {
            val ok = when {
                c.isAsciiLetterOrDigit() -> true
                c in " _./$()+=*,-@%&!?^~;<>" -> true
                c == ':' -> i + 1 < s.length && s[i + 1] != ' '
                c == '#' -> i > 0 && s[i - 1] != ' '
                c == '{' || c == '}' || c == '[' || c == ']' -> false
                c.code >= 0xA0 -> c.code != 0x2028 && c.code != 0x2029 && c.code != 0xFEFF && !c.isSurrogate() || isPairedSurrogate(s, i)
                else -> false
            }
            if (!ok) return false
        }
        return true
    }

    private fun isPairedSurrogate(s: String, i: Int) =
        (s[i].isHighSurrogate() && i + 1 < s.length && s[i + 1].isLowSurrogate()) ||
            (s[i].isLowSurrogate() && i > 0 && s[i - 1].isHighSurrogate())

    private fun Char.isAsciiLetterOrDigit() = this in 'a'..'z' || this in 'A'..'Z' || this in '0'..'9'

    /** Double-quoted; JSON string escapes are valid YAML escapes. */
    private fun quoted(s: String): String = JsonText.stringify(s)
}
