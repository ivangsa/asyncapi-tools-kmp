package com.asyncapi.kmp.generator

import com.asyncapi.kmp.handlebars.HelperOptions

/** Primitive text for helpers. Maps and lists are not stringified (documents are cyclic). Null → empty. */
internal fun renderText(value: Any?): String = when (value) {
    null -> ""
    is String -> value
    is Number, is Boolean, is Char -> value.toString()
    else -> ""
}

/** Argument that is already text, or a number/boolean rendered as text. Anything else (including null) → null. */
internal fun textArg(value: Any?): String? = when (value) {
    is String -> value
    is Number, is Boolean -> value.toString()
    else -> null
}

/**
 * ZenWave `String.valueOf` for [eq]/[neq], without walking a document: null → `"null"`; maps and lists are not
 * converted (callers compare them by identity).
 */
internal fun eqText(value: Any?): String = when {
    value == null || HelperOptions.isUndefined(value) -> "null"
    else -> eqTextOf(value)
}

private fun eqTextOf(value: Any): String = when (value) {
    is String -> value
    is Number, is Boolean, is Char -> value.toString()
    else -> ""
}

/**
 * ZenWave truth: null, blank text and the string `false` (any case) are false; booleans are themselves; a number is
 * true even when `0` (it is not the string `false`). Maps and lists are true. Never calls [toString] on a container.
 * A missing path (Handlebars `undefined`) is false, like null.
 */
internal fun isHelperTruthy(value: Any?): Boolean = when {
    value == null || HelperOptions.isUndefined(value) -> false
    else -> isTruthyValue(value)
}

private fun isTruthyValue(value: Any): Boolean = when (value) {
    is Boolean -> value
    is String -> value.isNotBlank() && !value.equals("false", ignoreCase = true)
    is Map<*, *>, is List<*> -> true
    else -> {
        val text = value.toString()
        text.isNotBlank() && !text.equals("false", ignoreCase = true)
    }
}

/** Java `Boolean.valueOf`: true only for the string `true` (any case) or boolean true. Containers count as true. */
internal fun helperNot(value: Any?): Boolean = when (value) {
    null -> true
    is Boolean -> !value
    is Map<*, *>, is List<*> -> false
    else -> !value.toString().equals("true", ignoreCase = true)
}

internal fun sameValue(a: Any?, b: Any?): Boolean = when {
    a is Map<*, *> || a is List<*> || b is Map<*, *> || b is List<*> -> a === b
    else -> a == b
}

/** List that matches maps and lists by identity and primitives by value. */
internal class IdentityList {
    private val values = mutableListOf<Any?>()

    fun contains(value: Any?): Boolean = values.any { sameValue(it, value) }

    fun add(value: Any?) {
        if (!contains(value)) values += value
    }
}

@Suppress("UNCHECKED_CAST")
internal fun asNode(value: Any?): Map<String, Any?>? = value as? Map<String, Any?>

/** Root template context (`@root`), else [context] when that is a mutable map. */
@Suppress("UNCHECKED_CAST")
internal fun rootMap(context: Any?, options: HelperOptions): MutableMap<String, Any?>? {
    val data = options.data
    val root = if (data != null && data.contains("root")) data["root"] else null
    if (root is MutableMap<*, *>) return root as MutableMap<String, Any?>
    if (context is MutableMap<*, *>) return context as MutableMap<String, Any?>
    return null
}

internal fun hashFlag(options: HelperOptions, name: String): Boolean = when (val value = options.hash[name]) {
    is Boolean -> value
    is String -> value.equals("true", ignoreCase = true)
    else -> false
}

internal fun intHash(options: HelperOptions, name: String, default: Int): Int = when (val value = options.hash[name]) {
    is Number -> value.toInt()
    is String -> value.toIntOrNull() ?: default
    else -> default
}

/** Comma-separated string or list of strings. Other values (including maps) → empty. */
internal fun stringList(value: Any?): List<String> = when (value) {
    null -> emptyList()
    is List<*> -> value.mapNotNull { textArg(it)?.trim()?.ifEmpty { null } }
    is String -> value.split(',').map { it.trim() }.filter { it.isNotEmpty() }
    else -> emptyList()
}
