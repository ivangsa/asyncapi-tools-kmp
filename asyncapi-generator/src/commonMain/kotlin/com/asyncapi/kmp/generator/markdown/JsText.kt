package com.asyncapi.kmp.generator.markdown

import com.asyncapi.kmp.generator.sampler.Undefined
import kotlin.math.abs
import kotlin.math.floor

/**
 * JS text conversions the markdown set shows in its output (D15 rule: only where JS behavior is visible in text):
 * `String(n)`, template-literal interpolation, `Array.prototype.toString`, `JSON.stringify(v, null, 2)`, `typeof`.
 * Values are map-contract values; [Undefined] is JS `undefined`.
 */
internal object JsText {
    /** `` `${value}` `` / `String(value)`. */
    fun string(value: Any?): String = when (value) {
        Undefined -> "undefined"
        null -> "null"
        is String -> value
        is Boolean -> value.toString()
        is Number -> number(value)
        is List<*> -> arrayToString(value)
        is Map<*, *> -> "[object Object]"
        else -> value.toString()
    }

    /** `Array.prototype.toString` (= `join(',')`; null/undefined elements are empty). */
    fun arrayToString(list: List<*>): String = list.joinToString(",") { if (it == null || it === Undefined) "" else string(it) }

    /** `Number.prototype.toString()`. */
    fun number(value: Number): String {
        // only Long is tested by type: on Kotlin/JS every number passes `is Int`/`is Short`/`is Byte`
        if (value is Long && abs(value) <= 9_007_199_254_740_992L) return value.toString()
        val d = value.toDouble()
        if (d.isNaN()) return "NaN"
        if (d.isInfinite()) return if (d > 0) "Infinity" else "-Infinity"
        if (d == 0.0) return "0"
        if (d == floor(d) && abs(d) < 1e15) return d.toLong().toString()
        return jsLayout(d)
    }

    /** ECMAScript Number::toString layout from the platform's shortest round-trip digits. */
    private fun jsLayout(d: Double): String {
        val negative = d < 0
        val text = abs(d).toString().lowercase()
        val mantissa = text.substringBefore('e')
        val exponent = if ('e' in text) text.substringAfter('e').toInt() else 0
        val intPart = mantissa.substringBefore('.')
        val fracPart = if ('.' in mantissa) mantissa.substringAfter('.') else ""
        var digits = (intPart + fracPart).trimStart('0')
        val leadingZeros = (intPart + fracPart).length - (intPart + fracPart).trimStart('0').length
        var n = intPart.length + exponent - leadingZeros
        digits = digits.trimEnd('0')
        if (digits.isEmpty()) {
            digits = "0"
            n = 1
        }
        val k = digits.length
        val body = when {
            n in k..21 -> digits + "0".repeat(n - k)
            n in 1..21 -> digits.substring(0, n) + "." + digits.substring(n)
            n in -5..0 -> "0." + "0".repeat(-n) + digits
            else -> {
                val e = n - 1
                val sign = if (e < 0) "-" else "+"
                val m = if (k == 1) digits else digits.substring(0, 1) + "." + digits.substring(1)
                "${m}e$sign${abs(e)}"
            }
        }
        return if (negative) "-$body" else body
    }

    /** `typeof value` (`null` is `object`). */
    fun typeOf(value: Any?): String = when (value) {
        Undefined -> "undefined"
        is String -> "string"
        is Boolean -> "boolean"
        is Number -> "number"
        else -> "object"
    }

    /** JS truthiness. */
    fun truthy(value: Any?): Boolean = when (value) {
        null, Undefined -> false
        is Boolean -> value
        is String -> value.isNotEmpty()
        is Number -> value.toDouble().let { it != 0.0 && !it.isNaN() }
        else -> true
    }

    /** `JSON.stringify(value)` (no indent); [Undefined] → `undefined` (as the template literal shows it). */
    fun json(value: Any?): String = if (value === Undefined) "undefined" else StringBuilder().also { write(it, value, null, "") }.toString()

    /** `JSON.stringify(value, null, 2)`. */
    fun jsonPretty(value: Any?): String = if (value === Undefined) "undefined" else StringBuilder().also { write(it, value, "  ", "") }.toString()

    private fun write(sb: StringBuilder, value: Any?, gap: String?, indent: String) {
        when (value) {
            null, Undefined -> sb.append("null")
            is String -> quote(sb, value)
            is Boolean -> sb.append(value.toString())
            is Number -> {
                val d = value.toDouble()
                if (d.isNaN() || d.isInfinite()) sb.append("null") else sb.append(number(value))
            }
            is Map<*, *> -> {
                val entries = value.entries.filter { it.value !== Undefined }
                if (entries.isEmpty()) {
                    sb.append("{}")
                    return
                }
                val inner = if (gap != null) indent + gap else indent
                sb.append('{')
                entries.forEachIndexed { i, (k, v) ->
                    if (i > 0) sb.append(',')
                    if (gap != null) sb.append('\n').append(inner)
                    quote(sb, k.toString())
                    sb.append(if (gap != null) ": " else ":")
                    write(sb, v, gap, inner)
                }
                if (gap != null) sb.append('\n').append(indent)
                sb.append('}')
            }
            is List<*> -> {
                if (value.isEmpty()) {
                    sb.append("[]")
                    return
                }
                val inner = if (gap != null) indent + gap else indent
                sb.append('[')
                value.forEachIndexed { i, v ->
                    if (i > 0) sb.append(',')
                    if (gap != null) sb.append('\n').append(inner)
                    write(sb, v, gap, inner)
                }
                if (gap != null) sb.append('\n').append(indent)
                sb.append(']')
            }
            else -> quote(sb, value.toString())
        }
    }

    /** ECMAScript QuoteJSONString (well-formed `JSON.stringify`). */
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
                c < ' ' -> sb.append("\\u").append(c.code.toString(16).padStart(4, '0'))
                c.isHighSurrogate() && i + 1 < s.length && s[i + 1].isLowSurrogate() -> {
                    sb.append(c).append(s[i + 1])
                    i++
                }
                c.isSurrogate() -> sb.append("\\u").append(c.code.toString(16).padStart(4, '0'))
                else -> sb.append(c)
            }
            i++
        }
        sb.append('"')
    }
}
