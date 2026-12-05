package com.asyncapi.kmp.modelina.jscompat

/**
 * JS operator semantics over map-contract values (D15). Kotlin `null` = JS `undefined`/`null`.
 * Containers (Map/List/class instances) compare by identity, never `equals` (rule 7).
 */

/** JS ToBoolean: `null`, `false`, `0`, `-0`, `NaN`, `""` are falsy; everything else truthy. */
internal fun jsTruthy(value: Any?): Boolean = when (value) {
    null -> false
    is Boolean -> value
    is Number -> value.toDouble().let { !(it == 0.0 || it.isNaN()) }
    is String -> value.isNotEmpty()
    else -> true
}

/** JS `a || b`. */
internal inline fun jsOr(a: Any?, b: () -> Any?): Any? = if (jsTruthy(a)) a else b()

/** JS `a === b`. */
internal fun jsStrictEquals(a: Any?, b: Any?): Boolean = when {
    a is Number && b is Number -> a.toDouble() == b.toDouble()
    a is String && b is String -> a == b
    a is Boolean && b is Boolean -> a == b
    else -> a === b
}

/** SameValueZero (`Array.prototype.includes`, `Set`, `Map` keys): `===` except `NaN` equals `NaN`. */
internal fun jsSameValueZero(a: Any?, b: Any?): Boolean {
    if (a is Number && b is Number) {
        val x = a.toDouble()
        val y = b.toDouble()
        return x == y || (x.isNaN() && y.isNaN())
    }
    return jsStrictEquals(a, b)
}

/** `[...new Set(values)]`: first occurrence wins, SameValueZero. */
internal fun jsUnique(values: List<Any?>): MutableList<Any?> {
    val out = ArrayList<Any?>(values.size)
    for (v in values) if (out.none { jsSameValueZero(it, v) }) out.add(v)
    return out
}

/** `x.includes(y)` where x is `string | any[]` (TS union): substring for strings, SameValueZero for arrays. */
internal fun jsIncludes(haystack: Any?, needle: Any?): Boolean = when (haystack) {
    is String -> needle is String && haystack.contains(needle)
    is List<*> -> haystack.any { jsSameValueZero(it, needle) }
    else -> throw IllegalArgumentException("includes is not a function")
}
