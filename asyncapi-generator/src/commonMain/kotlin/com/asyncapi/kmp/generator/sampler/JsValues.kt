package com.asyncapi.kmp.generator.sampler

import kotlin.math.floor

/**
 * JS `undefined`: a schema keyword that is absent (`null` is a present JSON null) or a sample with no value.
 * Never leaves the sampler: an undefined sample is dropped from objects, `null` in arrays and at the top.
 */
internal data object Undefined

/** Keyword of a schema map: [Undefined] when the key is absent. */
internal fun Map<String, Any?>.js(key: String): Any? = if (containsKey(key)) this[key] else Undefined

/** JS truthiness over map-contract values. */
internal fun truthy(value: Any?): Boolean = when (value) {
    null, Undefined -> false
    is Boolean -> value
    is String -> value.isNotEmpty()
    is Number -> value.toDouble().let { it != 0.0 && !it.isNaN() }
    else -> true
}

/** JS `Number(value)` for the values schemas hold. */
internal fun num(value: Any?): Double = when (value) {
    is Number -> value.toDouble()
    is Boolean -> if (value) 1.0 else 0.0
    null -> 0.0
    is String -> if (value.isBlank()) 0.0 else value.trim().toDoubleOrNull() ?: Double.NaN
    else -> Double.NaN
}

/** Whole doubles become `Long` so samples print as `2`, not `2.0`. */
internal fun normalize(value: Double): Any =
    if (value.isFinite() && value == floor(value) && value >= -9.007199254740992E15 && value <= 9.007199254740992E15) value.toLong() else value

/** JS `x | 0`. */
internal fun toInt32(value: Any?): Int {
    val d = num(value)
    return if (d.isFinite()) d.toLong().toInt() else 0
}

/** Containers the sampler merges: JS `typeof === 'object'` without null. */
internal fun isContainer(value: Any?): Boolean = value is Map<*, *> || value is List<*>

/** Integer-like keys first (ascending), then the others in insertion order: JS own-property order. */
internal fun <V> jsOrdered(map: MutableMap<String, V>): MutableMap<String, V> {
    if (map.keys.none(::isArrayIndex)) return map
    val (indices, others) = map.entries.partition { isArrayIndex(it.key) }
    val out = LinkedHashMap<String, V>()
    for (e in indices.sortedBy { it.key.toLong() } + others) out[e.key] = e.value
    return out
}

internal fun <V> jsEntries(map: Map<String, V>): List<Map.Entry<String, V>> =
    if (map.keys.none(::isArrayIndex)) map.entries.toList() else jsOrdered(LinkedHashMap(map)).entries.toList()

/** Canonical array index: `0` or no leading zero, at most 2^32 - 2. */
private fun isArrayIndex(key: String): Boolean {
    if (key.isEmpty() || key.length > 10 || key.any { it !in '0'..'9' }) return false
    if (key.length > 1 && key[0] == '0') return false
    return key.toLong() <= 4294967294L
}

/** `Object.keys` of a map or list. */
private fun keysOf(value: Any?): List<String> = when (value) {
    is Map<*, *> -> value.keys.map { it.toString() }
    is List<*> -> value.indices.map { it.toString() }
    else -> emptyList()
}

private fun read(container: Any?, key: String): Any? = when (container) {
    is Map<*, *> -> if (container.containsKey(key)) container[key] else Undefined
    is List<*> -> key.toIntOrNull()?.let { container.getOrElse(it) { Undefined } } ?: Undefined
    else -> Undefined
}

/** upstream `utils.js` `mergeDeep`: new container; nested containers merge recursively, anything else is replaced. */
@Suppress("UNCHECKED_CAST")
internal fun mergeDeep(vararg objects: Any?): Any {
    val intoList = objects.lastOrNull() is List<*>
    val map = LinkedHashMap<String, Any?>()
    val list = ArrayList<Any?>()
    for (obj in objects) {
        for (key in keysOf(obj)) {
            val oVal = read(obj, key)
            if (oVal === Undefined) continue
            val pVal = if (intoList) read(list, key) else read(map, key)
            val merged = if (isContainer(pVal) && isContainer(oVal)) mergeDeep(pVal, oVal) else oVal
            if (intoList) {
                val index = key.toIntOrNull() ?: continue
                while (list.size <= index) list.add(null)
                list[index] = merged
            } else {
                map[key] = merged
            }
        }
    }
    return if (intoList) list else jsOrdered(map)
}

/** `decodeURIComponent`; malformed input throws [IllegalArgumentException]. */
internal fun decodeUriComponent(text: String): String {
    if ('%' !in text) return text
    val out = StringBuilder()
    var i = 0
    while (i < text.length) {
        if (text[i] != '%') {
            out.append(text[i++])
            continue
        }
        val bytes = ArrayList<Byte>()
        while (i < text.length && text[i] == '%') {
            val hex = text.substring(i + 1, minOf(i + 3, text.length))
            require(hex.length == 2 && hex.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) { "URI malformed" }
            bytes.add(hex.toInt(16).toByte())
            i += 3
        }
        try {
            out.append(bytes.toByteArray().decodeToString(throwOnInvalidSequence = true))
        } catch (e: CharacterCodingException) {
            throw IllegalArgumentException("URI malformed")
        }
    }
    return out.toString()
}

/** json-pointer `get`: RFC 6901 pointer into maps and lists. */
internal fun jsonPointerGet(root: Any?, pointer: String): Any? {
    if (pointer.isEmpty()) return root
    require(pointer[0] == '/') { "Invalid JSON pointer: $pointer" }
    var current = root
    for (raw in pointer.substring(1).split('/')) {
        val part = raw.replace(Regex("~[01]")) { if (it.value == "~0") "~" else "/" }
        val next = read(current, part)
        require(next !== Undefined) { "Invalid reference token: $part" }
        current = next
    }
    return current
}
