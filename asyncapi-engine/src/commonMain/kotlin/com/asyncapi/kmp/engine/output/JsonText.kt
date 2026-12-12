package com.asyncapi.kmp.engine.output

import com.asyncapi.kmp.engine.InternalEngineApi
/**
 * `JSON.stringify(value, null, indent)` for plain values, so `--json` output is byte-identical to upstream.
 * Maps keep insertion order; non-finite numbers → `null`; other values → their string form.
 */
@InternalEngineApi
public object JsonText {
    fun stringify(value: Any?, indent: String = ""): String = StringBuilder().also { write(it, value, indent, "") }.toString()

    private fun write(sb: StringBuilder, value: Any?, indent: String, current: String) {
        when (value) {
            null -> sb.append("null")
            is Boolean -> sb.append(value)
            // Double first: on Kotlin/JS every number (NaN too) also passes `is Int`
            is Double, is Float -> sb.append(number(value.toDouble()))
            is Byte, is Short, is Int, is Long -> sb.append(value)
            is Number -> sb.append(number(value.toDouble()))
            is String -> quote(sb, value)
            is Map<*, *> -> container(sb, value.entries.toList(), '{', '}', indent, current) { e, inner ->
                e as Map.Entry<*, *>
                quote(sb, e.key.toString())
                sb.append(if (indent.isEmpty()) ":" else ": ")
                write(sb, e.value, indent, inner)
            }
            is Iterable<*> -> container(sb, value.toList(), '[', ']', indent, current) { e, inner -> write(sb, e, indent, inner) }
            is Array<*> -> write(sb, value.asList(), indent, current)
            else -> quote(sb, value.toString())
        }
    }

    private inline fun container(
        sb: StringBuilder, items: List<Any?>, open: Char, close: Char, indent: String, current: String,
        item: (Any?, String) -> Unit,
    ) {
        sb.append(open)
        if (items.isNotEmpty()) {
            val inner = current + indent
            items.forEachIndexed { i, e ->
                if (i > 0) sb.append(',')
                if (indent.isNotEmpty()) sb.append('\n').append(inner)
                item(e, inner)
            }
            if (indent.isNotEmpty()) sb.append('\n').append(current)
        }
        sb.append(close)
    }

    /** JS `Number#toString` for doubles: plain decimal for 1e-6 ≤ |d| < 1e21, else `<m>e±<x>`. */
    fun number(d: Double): String {
        if (d.isNaN() || d.isInfinite()) return "null"
        if (d == 0.0) return "0"
        if (d == kotlin.math.floor(d) && kotlin.math.abs(d) < 1e15) return d.toLong().toString()
        val s = d.toString().uppercase() // JVM: 1.0E-4, JS: 1e-4 / 1.0E-4 already shortest digits
        val ePos = s.indexOf('E')
        val mantissa = if (ePos < 0) s else s.substring(0, ePos)
        val exp = if (ePos < 0) 0 else s.substring(ePos + 1).toInt()
        val neg = mantissa.startsWith("-")
        val m = mantissa.removePrefix("-")
        val dot = m.indexOf('.').let { if (it < 0) m.length else it }
        val digits = (m.substring(0, dot) + m.substring(minOf(dot + 1, m.length))).trimEnd('0').ifEmpty { "0" }
        val lead = digits.length - digits.trimStart('0').length
        val sig = digits.trimStart('0')
        val point = dot + exp - lead // decimal point position relative to sig
        val body = if (point > -6 && point <= 21) {
            when {
                point <= 0 -> "0." + "0".repeat(-point) + sig
                point >= sig.length -> sig + "0".repeat(point - sig.length)
                else -> sig.substring(0, point) + "." + sig.substring(point)
            }
        } else {
            val x = point - 1
            (if (sig.length > 1) sig[0] + "." + sig.substring(1) else sig) + "e" + (if (x >= 0) "+" else "") + x
        }
        return if (neg) "-$body" else body
    }

    private fun quote(sb: StringBuilder, s: String) {
        sb.append('"')
        var i = 0
        while (i < s.length) {
            val c = s[i]
            when {
                c == '"' -> sb.append("\\\"")
                c == '\\' -> sb.append("\\\\")
                c == '\b' -> sb.append("\\b")
                c == '\u000C' -> sb.append("\\f")
                c == '\n' -> sb.append("\\n")
                c == '\r' -> sb.append("\\r")
                c == '\t' -> sb.append("\\t")
                c < ' ' -> sb.append(unicodeEscape(c))
                c.isHighSurrogate() && i + 1 < s.length && s[i + 1].isLowSurrogate() -> { sb.append(c).append(s[i + 1]); i++ }
                c.isSurrogate() -> sb.append(unicodeEscape(c)) // lone surrogate (well-formed JSON.stringify)
                else -> sb.append(c)
            }
            i++
        }
        sb.append('"')
    }

    private fun unicodeEscape(c: Char) = "\\u" + c.code.toString(16).padStart(4, '0')
}
