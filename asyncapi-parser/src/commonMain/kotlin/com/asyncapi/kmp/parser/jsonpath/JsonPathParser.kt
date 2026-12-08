package com.asyncapi.kmp.parser.jsonpath

internal sealed interface Segment {
    data class Key(val name: String) : Segment
    data class Index(val index: Int) : Segment
    data object Wildcard : Segment
    data object Descent : Segment
    class Filter(private val expression: FilterExpression) : Segment {
        fun matches(node: Any?): Boolean = expression.matches(node)
    }
}

/** Parses upstream path syntax; `null` when the path is malformed (e.g. bad filter): it then matches nothing. */
internal object JsonPathParser {
    fun parse(path: String): List<Segment>? {
        val p = when {
            path.startsWith("$..") -> path.substring(1)
            path.startsWith("$.") -> path.substring(2)
            path.startsWith("$") -> path.substring(1)
            else -> path
        }
        val segments = mutableListOf<Segment>()
        val current = StringBuilder()
        fun flush() {
            if (current.isEmpty()) return
            val name = current.toString()
            segments += if (name == "*") Segment.Wildcard else Segment.Key(name)
            current.clear()
        }
        var i = 0
        while (i < p.length) {
            val c = p[i]
            when {
                c == '.' && p.getOrNull(i + 1) == '.' -> {
                    flush(); segments += Segment.Descent; i += 2; continue
                }
                c == '.' -> flush()
                c == '[' -> {
                    flush()
                    val close = closingBracket(p, i)
                    if (close < 0) {
                        current.append(c)
                    } else {
                        segments += bracket(p.substring(i + 1, close)) ?: return null
                        i = close
                    }
                }
                else -> current.append(c)
            }
            i++
        }
        flush()
        return segments
    }

    private fun bracket(content: String): Segment? {
        val text = content.trim()
        return when {
            text == "*" -> Segment.Wildcard
            text.startsWith("?") -> FilterExpression.parse(text.substring(1))?.let { Segment.Filter(it) }
            text.length >= 2 && (text[0] == '\'' || text[0] == '"') && text.last() == text[0] ->
                Segment.Key(text.substring(1, text.length - 1))
            text.toIntOrNull() != null -> Segment.Index(text.toInt())
            else -> Segment.Key(text)
        }
    }

    /** Index of the `]` matching the `[` at [open], ignoring brackets inside quotes. */
    private fun closingBracket(p: String, open: Int): Int {
        var quote: Char? = null
        for (i in open + 1 until p.length) {
            val c = p[i]
            when {
                quote != null -> if (c == quote) quote = null
                c == '\'' || c == '"' -> quote = c
                c == ']' -> return i
            }
        }
        return -1
    }
}

/** `||` of `&&` of terms. */
internal class FilterExpression private constructor(private val anyOf: List<List<Term>>) {
    fun matches(node: Any?): Boolean = anyOf.any { all -> all.all { it.matches(node) } }

    class Term(private val path: List<String>, private val op: String?, private val literal: Any?) {
        fun matches(node: Any?): Boolean {
            val value = JSONPath.navigate(node, path)
            if (op == null) return value != null
            return when (op) {
                "==" -> primitiveEquals(value, literal)
                "!=" -> !primitiveEquals(value, literal)
                else -> compare(value, literal)?.let {
                    when (op) {
                        "<" -> it < 0
                        "<=" -> it <= 0
                        ">" -> it > 0
                        else -> it >= 0
                    }
                } ?: false
            }
        }
    }

    companion object {
        fun parse(raw: String): FilterExpression? {
            var text = raw.trim()
            if (text.startsWith("(") && text.endsWith(")")) text = text.substring(1, text.length - 1)
            val groups = splitTopLevel(text, "||").map { group ->
                splitTopLevel(group, "&&").map { parseTerm(it.trim()) ?: return null }
            }
            return FilterExpression(groups)
        }

        private fun parseTerm(text: String): Term? {
            if (!text.startsWith("@")) return null
            val opIndex = findOperator(text)
            val left = (if (opIndex == null) text else text.substring(0, opIndex.first)).trim()
            val path = relativePath(left) ?: return null
            if (opIndex == null) return Term(path, null, null)
            val literal = parseLiteral(text.substring(opIndex.first + opIndex.second.length).trim()) ?: return null
            return Term(path, opIndex.second, literal.value)
        }

        private fun relativePath(left: String): List<String>? {
            if (left == "@") return emptyList()
            if (!left.startsWith("@.")) return null
            return left.substring(2).split('.').takeIf { parts -> parts.none { it.isEmpty() } }
        }

        private class Lit(val value: Any?)

        private fun parseLiteral(text: String): Lit? = when {
            text == "true" -> Lit(true)
            text == "false" -> Lit(false)
            text == "null" -> Lit(null)
            text.length >= 2 && (text[0] == '\'' || text[0] == '"') && text.last() == text[0] ->
                Lit(text.substring(1, text.length - 1))
            else -> text.toDoubleOrNull()?.let { Lit(it) }
        }

        /** Position and text of the first comparison operator outside quotes. */
        private fun findOperator(text: String): Pair<Int, String>? {
            var quote: Char? = null
            var i = 0
            while (i < text.length) {
                val c = text[i]
                if (quote != null) {
                    if (c == quote) quote = null
                } else if (c == '\'' || c == '"') {
                    quote = c
                } else {
                    for (op in listOf("==", "!=", "<=", ">=", "<", ">")) if (text.startsWith(op, i)) return i to op
                }
                i++
            }
            return null
        }

        private fun splitTopLevel(text: String, separator: String): List<String> {
            val parts = mutableListOf<String>()
            var quote: Char? = null
            var start = 0
            var i = 0
            while (i < text.length) {
                val c = text[i]
                if (quote != null) {
                    if (c == quote) quote = null
                } else if (c == '\'' || c == '"') {
                    quote = c
                } else if (text.startsWith(separator, i)) {
                    parts += text.substring(start, i)
                    i += separator.length
                    start = i
                    continue
                }
                i++
            }
            parts += text.substring(start)
            return parts
        }

        private fun primitiveEquals(a: Any?, b: Any?): Boolean = when {
            a is Number && b is Number -> a.toDouble() == b.toDouble()
            a is Map<*, *> || a is List<*> -> false
            else -> a == b
        }

        private fun compare(a: Any?, b: Any?): Int? = when {
            a is Number && b is Number -> a.toDouble().compareTo(b.toDouble())
            a is String && b is String -> a.compareTo(b)
            else -> null
        }
    }
}
