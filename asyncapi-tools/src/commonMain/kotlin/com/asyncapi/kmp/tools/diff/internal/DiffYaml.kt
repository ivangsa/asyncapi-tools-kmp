package com.asyncapi.kmp.tools.diff.internal

import com.asyncapi.kmp.tools.optimizer.internal.IdentitySet
import com.asyncapi.kmp.tools.optimizer.internal.JsonText

/**
 * Block-style YAML for diff output. Same shape as the optimizer emitter, except a plain scalar may
 * start with `<` (`x-parser-schema-id: <anonymous-schema-2>`, js-yaml 4 default dump) and a cycle
 * back-edge is `null`.
 *
 * Upstream: packages/diff/src/helpers/output/convertToYAML.ts (`yaml.dump`).
 */
internal object DiffYaml {
    internal fun emit(value: Any?): String {
        val stack = IdentitySet()
        val resolved = if (isBackEdge(value, stack)) null else value
        if (isInline(resolved)) return inline(resolved) + "\n"
        val lines = mutableListOf<String>()
        block(resolved, 0, lines, stack)
        return lines.joinToString("\n", postfix = "\n")
    }

    private fun isBackEdge(value: Any?, stack: IdentitySet): Boolean {
        if (value !is Map<*, *> && value !is Iterable<*>) return false
        return stack.contains(value)
    }

    private fun isInline(v: Any?) =
        !(v is Map<*, *> && v.isNotEmpty()) && !(v is Iterable<*> && v.iterator().hasNext())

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

    private fun block(value: Any?, indent: Int, out: MutableList<String>, stack: IdentitySet) {
        val pad = " ".repeat(indent)
        when (value) {
            is Map<*, *> -> {
                stack.add(value)
                try {
                    for ((k, v) in value) {
                        val child = if (isBackEdge(v, stack)) null else v
                        val key = scalar(k.toString())
                        when {
                            isInline(child) -> out += "$pad$key: ${inline(child)}"
                            else -> {
                                out += "$pad$key:"
                                block(child, indent + 2, out, stack)
                            }
                        }
                    }
                } finally {
                    stack.remove(value)
                }
            }
            is Iterable<*> -> {
                stack.add(value)
                try {
                    for (item in value) {
                        val child = if (isBackEdge(item, stack)) null else item
                        if (isInline(child)) {
                            out += "$pad- ${inline(child)}"
                        } else {
                            val nested = mutableListOf<String>()
                            block(child, indent + 2, nested, stack)
                            out += "$pad- " + nested.first().substring(indent + 2)
                            out.addAll(nested.drop(1))
                        }
                    }
                } finally {
                    stack.remove(value)
                }
            }
            else -> out += pad + inline(value)
        }
    }

    private val reserved = setOf("null", "true", "false", "yes", "no", "on", "off", "y", "n", "~")
    private val numberLike = Regex(
        """^[-+]?(\d[\d_,]*)?(\.\d*)?([eE][-+]?\d+)?$|^0[xob][0-9a-fA-F_]+$|^\d{4}-\d{1,2}-\d{1,2}.*$|^\d+(:\d+)+(\.\d*)?$""",
    )

    private fun scalar(s: String): String = if (isPlainSafe(s)) s else quoted(s)

    private fun isPlainSafe(s: String): Boolean {
        if (s.isEmpty() || s.lowercase() in reserved || numberLike.matches(s)) return false
        if (!(s[0].isAsciiLetterOrDigit() || s[0] == '_' || s[0] == '/' || s[0] == '$' ||
                s[0] == '<' ||
                s[0] == '.' && s.length > 1 && s[1].isAsciiLetterOrDigit())
        ) {
            return false
        }
        if (s.last() == ' ' || s.last() == ':') return false
        if (s.startsWith(".") && s.lowercase().let { it == ".inf" || it == ".nan" }) return false
        for ((i, c) in s.withIndex()) {
            val ok = when {
                c.isAsciiLetterOrDigit() -> true
                c in " _./$()+=*,-@%&!?^~;<>" -> true
                c == ':' -> i + 1 < s.length && s[i + 1] != ' '
                c == '#' -> i > 0 && s[i - 1] != ' '
                c == '{' || c == '}' || c == '[' || c == ']' -> false
                c.code >= 0xA0 ->
                    c.code != 0x2028 && c.code != 0x2029 && c.code != 0xFEFF && !c.isSurrogate() ||
                        isPairedSurrogate(s, i)
                else -> false
            }
            if (!ok) return false
        }
        return true
    }

    private fun isPairedSurrogate(s: String, i: Int) =
        (s[i].isHighSurrogate() && i + 1 < s.length && s[i + 1].isLowSurrogate()) ||
            (s[i].isLowSurrogate() && i > 0 && s[i - 1].isHighSurrogate())

    private fun Char.isAsciiLetterOrDigit() =
        this in 'a'..'z' || this in 'A'..'Z' || this in '0'..'9'

    private fun quoted(s: String): String = JsonText.stringify(s)
}
