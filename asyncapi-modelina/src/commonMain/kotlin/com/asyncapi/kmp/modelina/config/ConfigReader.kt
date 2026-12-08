package com.asyncapi.kmp.modelina.config

/** Collects [ConfigError]s while a config is decoded (all errors are reported at once). */
internal class ConfigErrors {
    val list: MutableList<ConfigError> = mutableListOf()

    fun add(path: String, message: String) {
        list += ConfigError(path, message)
    }

    fun throwIfAny() {
        if (list.isNotEmpty()) throw ModelinaConfigException(list.toList())
    }
}

/** Display name of a value kind in error messages. */
private fun describe(value: Any?): String = when (value) {
    null -> "null"
    is Boolean -> "boolean"
    is Number -> "number"
    is String -> "string"
    is Map<*, *> -> "object"
    is List<*> -> "list"
    else -> "value"
}

/** `INDEXED_OBJECT` -> `indexedObject`: the config spelling of an enum entry. */
internal fun Enum<*>.configName(): String {
    val parts = name.lowercase().split('_')
    return parts.first() + parts.drop(1).joinToString("") { it.replaceFirstChar(Char::uppercase) }
}

/** Enum values are matched case-insensitively, ignoring `-`, `_` and spaces (`indexed-object`, `INDEXED_OBJECT`). */
private fun normalizeName(name: String): String = name.filter { it != '-' && it != '_' && it != ' ' }.lowercase()

internal fun normalizeConfigName(name: String): String = normalizeName(name)

/**
 * Path-aware, strict reader of one config object. Every `read` marks its key as known; [finish] reports the rest as
 * unknown. A `null` value counts as unset (YAML `key:`).
 */
internal class ObjReader(
    private val map: Map<String, Any?>,
    val path: String,
    private val errors: ConfigErrors,
) {
    private val known = LinkedHashSet<String>()

    fun pathOf(key: String): String = if (path.isEmpty()) key else "$path.$key"

    fun error(key: String, message: String) = errors.add(pathOf(key), message)

    /** The value at [key] (marks it known); `null` if absent or `null`. */
    fun raw(key: String): Any? {
        known += key
        return map[key]
    }

    fun boolean(key: String, default: Boolean): Boolean = when (val v = raw(key)) {
        null -> default
        is Boolean -> v
        else -> default.also { error(key, "expected boolean") }
    }

    fun string(key: String, default: String): String = when (val v = raw(key)) {
        null -> default
        is String -> v
        else -> default.also { error(key, "expected string") }
    }

    fun requiredString(key: String): String? = when (val v = raw(key)) {
        null -> null.also { error(key, "required") }
        is String -> v
        else -> null.also { error(key, "expected string") }
    }

    fun int(key: String, default: Int): Int = when (val v = raw(key)) {
        null -> default
        is Number -> {
            val d = v.toDouble()
            if (d == kotlin.math.floor(d) && d >= Int.MIN_VALUE && d <= Int.MAX_VALUE) d.toInt()
            else default.also { error(key, "expected integer") }
        }
        else -> default.also { error(key, "expected integer") }
    }

    fun stringList(key: String, default: List<String>): List<String> {
        val v = raw(key) ?: return default
        if (v !is List<*>) return default.also { error(key, "expected list of strings") }
        var ok = true
        v.forEachIndexed { i, item ->
            if (item !is String) {
                ok = false
                errors.add("${pathOf(key)}[$i]", "expected string")
            }
        }
        return if (ok) v.map { it as String } else default
    }

    inline fun <reified E : Enum<E>> enum(key: String, default: E): E = enumOf(key, default, enumValues<E>())

    fun <E : Enum<E>> enumOf(key: String, default: E, values: Array<E>): E {
        val v = raw(key) ?: return default
        if (v !is String) return default.also { error(key, "expected one of: ${values.joinToString(", ") { it.configName() }}") }
        val wanted = normalizeName(v)
        return values.firstOrNull { normalizeName(it.name) == wanted }
            ?: default.also { error(key, "expected one of: ${values.joinToString(", ") { e -> e.configName() }}") }
    }

    fun <E : Enum<E>> enumList(key: String, default: List<E>, values: Array<E>): List<E> {
        val v = raw(key) ?: return default
        if (v !is List<*>) return default.also { error(key, "expected list") }
        val result = mutableListOf<E>()
        var ok = true
        v.forEachIndexed { i, item ->
            val wanted = (item as? String)?.let(::normalizeName)
            val match = values.firstOrNull { normalizeName(it.name) == wanted }
            if (match == null) {
                ok = false
                errors.add("${pathOf(key)}[$i]", "expected one of: ${values.joinToString(", ") { e -> e.configName() }}")
            } else {
                result += match
            }
        }
        return if (ok) result else default
    }

    /** Sub-object at [key] decoded by [block]; `null` if absent or not an object (error recorded). */
    fun <T> obj(key: String, block: (ObjReader) -> T): T? {
        val v = raw(key) ?: return null
        val sub = readObject(v, pathOf(key), errors) ?: return null
        return block(sub).also { sub.finish() }
    }

    /** Reports every key no read asked for. */
    fun finish() {
        for (key in map.keys) {
            if (key in known) continue
            val allowed = if (known.isEmpty()) "no options" else "allowed: ${known.joinToString(", ")}"
            errors.add(pathOf(key), "unknown key ($allowed)")
        }
    }
}

/** [value] as a string-keyed object reader; records `expected object` (and non-string keys) otherwise. */
internal fun readObject(value: Any?, path: String, errors: ConfigErrors): ObjReader? {
    if (value !is Map<*, *>) {
        errors.add(path, "expected object (got ${describe(value)})")
        return null
    }
    val typed = LinkedHashMap<String, Any?>()
    for ((k, v) in value) {
        if (k is String) typed[k] = v else errors.add(path, "keys must be strings")
    }
    return ObjReader(typed, path, errors)
}

/** Decodes [value] with [block] and reports unknown keys; `null` if [value] is not an object. */
internal fun <T> decodeObject(value: Any?, path: String, errors: ConfigErrors, block: (ObjReader) -> T): T? {
    val reader = readObject(value, path, errors) ?: return null
    return block(reader).also { reader.finish() }
}

/** Plain copy of an object value as `Map<String, Any?>`, `null` + error if it is not one. */
internal fun readMap(value: Any?, path: String, errors: ConfigErrors): Map<String, Any?>? {
    if (value == null) return emptyMap()
    if (value !is Map<*, *>) {
        errors.add(path, "expected object (got ${describe(value)})")
        return null
    }
    val typed = LinkedHashMap<String, Any?>()
    for ((k, v) in value) {
        if (k is String) typed[k] = v else errors.add(path, "keys must be strings")
    }
    return typed
}
