package com.asyncapi.kmp.modelina.jscompat

import com.asyncapi.kmp.modelina.util.IdentitySet

/** Thrown where JS `JSON.stringify` throws `TypeError: Converting circular structure to JSON`. */
internal class JsCircularStructureException : RuntimeException("Converting circular structure to JSON")

/**
 * JS `JSON.stringify(value)` without replacer/indent, for the map-contract value model (D15):
 * `Map` (insertion order, keys via toString), `List`, `String`, `Number`, `Boolean`, `null`.
 * Non-finite numbers -> `null`. Cycles -> [JsCircularStructureException] (identity-based).
 * JS-only behaviors not representable here (undefined, functions, toJSON) are not supported.
 */
internal fun jsonStringify(value: Any?): String {
    val sb = StringBuilder()
    writeJson(sb, value, IdentitySet())
    return sb.toString()
}

private fun writeJson(sb: StringBuilder, value: Any?, stack: IdentitySet<Any>) {
    when (value) {
        null -> sb.append("null")
        is String -> quoteJsonString(sb, value)
        is Boolean -> sb.append(value.toString())
        is Number -> {
            val d = value.toDouble()
            if (d.isNaN() || d.isInfinite()) sb.append("null") else sb.append(jsNumberToString(value))
        }
        is Map<*, *> -> {
            if (!stack.add(value)) throw JsCircularStructureException()
            sb.append('{')
            var first = true
            for ((k, v) in value) {
                if (!first) sb.append(',')
                first = false
                quoteJsonString(sb, k.toString())
                sb.append(':')
                writeJson(sb, v, stack)
            }
            sb.append('}')
            stack.remove(value)
        }
        is List<*> -> {
            if (!stack.add(value)) throw JsCircularStructureException()
            sb.append('[')
            value.forEachIndexed { i, v ->
                if (i > 0) sb.append(',')
                writeJson(sb, v, stack)
            }
            sb.append(']')
            stack.remove(value)
        }
        else -> throw IllegalArgumentException("jsonStringify: unsupported value type ${value::class}")
    }
}

/** ECMAScript QuoteJSONString (well-formed JSON.stringify, ES2019). */
internal fun quoteJsonString(sb: StringBuilder, s: String) {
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
            c < ' ' -> sb.append("\\u").append(hex4(c))
            c.isHighSurrogate() && i + 1 < s.length && s[i + 1].isLowSurrogate() -> {
                sb.append(c).append(s[i + 1])
                i++
            }
            c.isSurrogate() -> sb.append("\\u").append(hex4(c))
            else -> sb.append(c)
        }
        i++
    }
    sb.append('"')
}

private fun hex4(c: Char): String = c.code.toString(16).padStart(4, '0')

/**
 * Equality of map-contract values as JS `Set`/`includes` (SameValueZero) sees them: numbers by value
 * (`1L == 1.0`, NaN equals NaN), strings/booleans by value, containers by identity (rule 7).
 * Shows in generated enums (`1`/`1.0` dedup).
 */
internal fun jsonValueEquals(a: Any?, b: Any?): Boolean = when {
    a is Number && b is Number -> a.toDouble().let { x -> b.toDouble().let { y -> x == y || (x.isNaN() && y.isNaN()) } }
    a is String && b is String -> a == b
    a is Boolean && b is Boolean -> a == b
    else -> a === b
}
