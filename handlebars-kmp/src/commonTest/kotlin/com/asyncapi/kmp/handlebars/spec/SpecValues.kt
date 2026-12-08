package com.asyncapi.kmp.handlebars.spec

import com.asyncapi.kmp.handlebars.runtime.Undefined

/**
 * Decodes extract-specs markers. `{"$js":"undefined"}` becomes [Undefined] (a one-key map is truthy,
 * so `GH-150` / strict / assumeObjects would take the wrong branch). `{"$fn"}` / `{"$cycle"}` stay
 * maps until [JsFixtures] replaces them.
 */
internal fun decodeJs(value: Any?): Any? = when (value) {
    is Map<*, *> -> when {
        value.size == 1 && value.containsKey("\$js") -> jsToken(value["\$js"])
        value.containsKey("\$fn") || value.containsKey("\$cycle") ||
            value.containsKey("\$instance") || value.containsKey("\$regex") -> value
        else -> {
            val out = LinkedHashMap<String, Any?>()
            for ((key, child) in value) if (key is String) out[key] = decodeJs(child)
            out
        }
    }
    is List<*> -> value.map { decodeJs(it) }
    else -> value
}

private fun jsToken(token: Any?): Any = when (token) {
    "undefined" -> Undefined
    "NaN" -> Double.NaN
    "Infinity" -> Double.POSITIVE_INFINITY
    "-Infinity" -> Double.NEGATIVE_INFINITY
    else -> throw SpecBindException("unknown {\$js: $token}")
}

internal class SpecBindException(message: String) : IllegalStateException(message)
