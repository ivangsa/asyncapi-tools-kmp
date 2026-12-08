package com.asyncapi.kmp.handlebars.runtime

import com.asyncapi.kmp.handlebars.DataFrame
import com.asyncapi.kmp.handlebars.SafeString
import com.asyncapi.kmp.handlebars.parser.jsNumberToString

/**
 * JS `undefined`. Distinct from null so helpers can tell a missing path from an explicit null.
 * Template output of both is empty. `toString()` is `"undefined"` so `"Hello " + missing` matches JS.
 *
 * Upstream: `lib/handlebars/compiler/compiler.js` literal `undefined` and missing lookups.
 */
internal object Undefined {
    override fun toString(): String = "undefined"
}

/** Empty object used as `this` when the template context is null. `{{.}}` still sees the real null. */
internal object NullContext

internal fun isNullish(value: Any?): Boolean = value == null || value === Undefined

internal fun isJsFalsy(value: Any?): Boolean = when {
    isNullish(value) -> true
    value is Boolean -> !value
    value is Number -> {
        val n = value.toDouble()
        n == 0.0 || n.isNaN()
    }
    value is String -> value.isEmpty()
    else -> false
}

internal fun sameContext(a: Any?, b: Any?): Boolean {
    if (a === b) return true
    if (isNullish(a) && isNullish(b)) return true
    if (a is Number && b is Number) return a.toDouble() == b.toDouble()
    if (a is String && b is String) return a == b
    if (a is Boolean && b is Boolean) return a == b
    return false
}

@Suppress("UNCHECKED_CAST")
internal fun asStringMap(value: Any?): Map<String, Any?>? = value as? Map<String, Any?>

internal fun describe(value: Any?): String = when {
    isNullish(value) -> "undefined"
    value is Map<*, *> || value is DataFrame || value === NullContext -> "[object Object]"
    else -> stringify(value)
}

internal fun stringify(value: Any?): String = stringify(value, IdentitySet())

private fun stringify(value: Any?, seen: IdentitySet): String = when {
    value == null || value === Undefined -> ""
    value is SafeString -> value.string
    value is String -> value
    value is Boolean -> if (value) "true" else "false"
    value is Number -> jsNumberToString(value.toDouble())
    value is Char -> value.toString()
    value === NullContext || value is Map<*, *> || value is DataFrame -> "[object Object]"
    value is List<*> -> {
        if (!seen.add(value)) {
            ""
        } else {
            val text = buildString {
                for (i in value.indices) {
                    if (i > 0) append(',')
                    append(stringify(value[i], seen))
                }
            }
            seen.remove(value)
            text
        }
    }
    else -> value.toString()
}

private val ESCAPE = charArrayOf('&', '<', '>', '"', '\'', '`', '=')
private val ESCAPE_TO = arrayOf("&amp;", "&lt;", "&gt;", "&quot;", "&#x27;", "&#x60;", "&#x3D;")

/** Upstream: `lib/handlebars/utils.js` `escapeExpression`. */
internal fun escapeExpression(value: Any?): String {
    if (value is SafeString) return value.string
    if (isNullish(value)) return ""
    if (value is Boolean && !value) return "false"
    if (value is Number) {
        val n = value.toDouble()
        if (n == 0.0 || n.isNaN()) return jsNumberToString(n)
    }
    if (value is String && value.isEmpty()) return ""
    val text = if (value is String) value else stringify(value)
    if (text.isEmpty()) return text
    var hit = false
    for (c in text) {
        if (c == '&' || c == '<' || c == '>' || c == '"' || c == '\'' || c == '`' || c == '=') {
            hit = true
            break
        }
    }
    if (!hit) return text
    val out = StringBuilder(text.length)
    for (c in text) {
        val idx = ESCAPE.indexOf(c)
        if (idx >= 0) out.append(ESCAPE_TO[idx]) else out.append(c)
    }
    return out.toString()
}

/** `utils.isEmpty`: falsy except numeric 0; empty lists; empty maps are not empty. */
internal fun isEmpty(value: Any?): Boolean {
    if (isJsFalsy(value) && !isZero(value)) return true
    if (value is List<*> && value.isEmpty()) return true
    return false
}

private fun isZero(value: Any?): Boolean = value is Number && value.toDouble() == 0.0

/** JS property key: `null`/`undefined` spell themselves, numbers use [jsNumberToString]. */
internal fun jsPropertyName(value: Any?): String = when {
    value == null -> "null"
    value === Undefined -> "undefined"
    value is String -> value
    value is Number -> jsNumberToString(value.toDouble())
    value is Boolean -> if (value) "true" else "false"
    value is Char -> value.toString()
    value is List<*> -> value.joinToString(",") { stringify(it) }
    else -> "[object Object]"
}

/** Own-key read used by `lookup` and [com.asyncapi.kmp.handlebars.HelperOptions.lookupProperty]. */
internal fun lookupProperty(base: Any?, property: Any?): Any? = lookupOwn(base, jsPropertyName(property))

/** Own property. Missing is [Undefined]; an explicit null stays null. No prototype walk. */
internal fun lookupOwn(base: Any?, name: String): Any? {
    if (base == null || base === Undefined || base === NullContext) return Undefined
    val map = asStringMap(base)
    if (map != null) return if (map.containsKey(name)) map[name] else Undefined
    if (base is List<*>) {
        if (name == "length") return base.size
        val index = canonicalIndex(name) ?: return Undefined
        return if (index < base.size) base[index] else Undefined
    }
    if (base is String) {
        if (name == "length") return base.length
        val index = canonicalIndex(name) ?: return Undefined
        return if (index < base.length) base[index].toString() else Undefined
    }
    if (base is DataFrame) return base.read(name)
    return Undefined
}

internal fun hasOwn(base: Any?, name: String): Boolean {
    if (base == null || base === Undefined || base === NullContext) return false
    val map = asStringMap(base)
    if (map != null) return map.containsKey(name)
    if (base is List<*>) {
        if (name == "length") return true
        val index = canonicalIndex(name) ?: return false
        return index < base.size
    }
    if (base is String) {
        if (name == "length") return true
        val index = canonicalIndex(name) ?: return false
        return index < base.length
    }
    if (base is DataFrame) return base.contains(name)
    return false
}

/** `"0"` is an index. `"01"` is not. */
internal fun canonicalIndex(name: String): Int? {
    if (name.isEmpty() || (name.length > 1 && name[0] == '0')) return null
    for (c in name) if (c !in '0'..'9') return null
    return name.toIntOrNull()
}

/** Identity set. Context graphs may be cyclic: never hashed or compared with `equals`. */
internal class IdentitySet {
    private val values = mutableListOf<Any>()

    fun add(value: Any): Boolean {
        if (values.any { it === value }) return false
        values.add(value)
        return true
    }

    fun remove(value: Any): Boolean {
        val index = values.indexOfFirst { it === value }
        if (index < 0) return false
        values.removeAt(index)
        return true
    }
}
