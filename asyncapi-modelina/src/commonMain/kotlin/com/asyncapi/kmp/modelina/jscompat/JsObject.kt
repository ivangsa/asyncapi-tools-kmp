package com.asyncapi.kmp.modelina.jscompat

/**
 * Entries of a JSON object in JS `Object.entries` order: integer-like keys (array indices) first, ascending, then
 * the other keys in insertion order. Shows in model order, e.g. OpenAPI `responses` `{"201": …, "200": …}`
 * (goldens `openapi/petstore-*`).
 */
internal fun <V> jsObjectEntries(map: Map<String, V>): List<Map.Entry<String, V>> {
    val (indices, others) = map.entries.partition { isArrayIndex(it.key) }
    if (indices.isEmpty()) return others
    return indices.sortedBy { it.key.toLong() } + others
}

/** Canonical array index: `0` or no leading zero, at most 2^32 - 2. */
private fun isArrayIndex(key: String): Boolean {
    if (key.isEmpty() || key.length > 10 || key.any { it !in '0'..'9' }) return false
    if (key.length > 1 && key[0] == '0') return false
    return key.toLong() <= 4294967294L
}
