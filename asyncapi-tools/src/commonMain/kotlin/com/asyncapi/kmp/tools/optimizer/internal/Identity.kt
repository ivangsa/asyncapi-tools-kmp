package com.asyncapi.kmp.tools.optimizer.internal

/**
 * Identity-keyed set for map-contract graphs (shared nodes and cycles). No structural equals/hashCode.
 *
 * Linear scans: common Kotlin has no identity hash, so [IdentityMap]/[IdentitySet] lookups are O(n) and `compareComponents`
 * (one pairing lookup per container) is O(n^2) in the container count of the compared subtrees. Optimizer documents are small;
 * a hash-based version needs expect/actual `identityHashCode` and is not worth it here.
 */
internal class IdentitySet {
    private val values = mutableListOf<Any>()
    internal val size: Int get() = values.size
    internal fun isEmpty(): Boolean = values.isEmpty()
    internal operator fun contains(value: Any): Boolean = values.any { it === value }
    /** @return true if added (was absent). */
    internal fun add(value: Any): Boolean {
        if (contains(value)) return false
        values += value
        return true
    }
    internal fun remove(value: Any): Boolean {
        val index = values.indexOfFirst { it === value }
        if (index < 0) return false
        values.removeAt(index)
        return true
    }
    internal fun clear() = values.clear()
    internal fun toList(): List<Any> = values.toList()
}

/** Identity-keyed map (insertion order). */
internal class IdentityMap<V> {
    private val keys = mutableListOf<Any>()
    private val vals = mutableListOf<V>()
    internal operator fun get(key: Any): V? {
        val i = keys.indexOfFirst { it === key }
        return if (i < 0) null else vals[i]
    }
    internal operator fun set(key: Any, value: V) {
        val i = keys.indexOfFirst { it === key }
        if (i < 0) {
            keys += key
            vals += value
        } else {
            vals[i] = value
        }
    }
    internal fun containsKey(key: Any): Boolean = keys.any { it === key }
}
