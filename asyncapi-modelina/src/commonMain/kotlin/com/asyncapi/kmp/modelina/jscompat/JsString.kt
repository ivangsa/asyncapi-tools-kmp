package com.asyncapi.kmp.modelina.jscompat

import com.asyncapi.kmp.modelina.util.IdentitySet

/**
 * JS `str.split(regexp)` (ES2015+ @@split): capture groups are spliced into the result
 * (unmatched groups -> null = `undefined`), empty match at the previous split end is skipped,
 * no match is attempted at the end of the string. Kotlin `split(Regex)` drops captures.
 */
internal fun jsSplit(input: String, regex: Regex): List<String?> {
    val size = input.length
    if (size == 0) {
        val m = regex.find(input)
        return if (m != null && m.range.first == 0) emptyList() else listOf(input)
    }
    val result = ArrayList<String?>()
    var p = 0
    var q = 0
    while (q < size) {
        val m = regex.find(input, q) ?: break
        val start = m.range.first
        if (start >= size) break
        val e = m.range.last + 1
        if (e == p) {
            q = start + 1
            continue
        }
        result.add(input.substring(p, start))
        for (g in 1 until m.groups.size) result.add(m.groups[g]?.value)
        p = e
        q = p
    }
    result.add(input.substring(p))
    return result
}

/** JS `[...str]`: iterate by code point (surrogate pairs kept together, lone surrogates alone). */
internal fun jsCodePoints(input: String): List<String> {
    val out = ArrayList<String>(input.length)
    var i = 0
    while (i < input.length) {
        val c = input[i]
        if (c.isHighSurrogate() && i + 1 < input.length && input[i + 1].isLowSurrogate()) {
            out.add(input.substring(i, i + 2))
            i += 2
        } else {
            out.add(c.toString())
            i++
        }
    }
    return out
}

/**
 * JS `String(value)` / `'' + value` for map-contract values: `null` -> "null", numbers via
 * [jsNumberToString], `Map` -> "[object Object]", `List` -> `Array.prototype.join(',')`
 * (null elements and cyclic re-entry -> "", like V8).
 */
internal fun jsToString(value: Any?): String = jsToString(value, IdentitySet())

private fun jsToString(value: Any?, stack: IdentitySet<Any>): String = when (value) {
    null -> "null"
    is String -> value
    is Number -> jsNumberToString(value)
    is Boolean -> value.toString()
    is Map<*, *> -> "[object Object]"
    is List<*> -> {
        if (!stack.add(value)) {
            ""
        } else {
            val s = value.joinToString(",") { if (it == null) "" else jsToString(it, stack) }
            stack.remove(value)
            s
        }
    }
    else -> value.toString()
}
