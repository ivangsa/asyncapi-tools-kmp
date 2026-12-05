package com.asyncapi.kmp.modelina.util

/**
 * Identity-keyed, insertion-ordered collections for schema graphs (map contract: shared nodes and
 * cycles are the same instance). Structural `equals`/`hashCode` on a cyclic `LinkedHashMap` recurses
 * forever, and JS `Map`/`WeakMap` key objects by identity: these mirror the JS semantics.
 */
internal expect fun identityHashCode(value: Any): Int

private class IdentityKey<K : Any>(val ref: K) {
    private val hash = identityHashCode(ref)
    override fun equals(other: Any?): Boolean = other is IdentityKey<*> && other.ref === ref
    override fun hashCode(): Int = hash
}

/** Insertion-ordered map keyed by reference identity (JS `Map` with object keys). */
internal class IdentityMap<K : Any, V> {
    private val inner = LinkedHashMap<IdentityKey<K>, V>()
    val size: Int get() = inner.size
    fun isEmpty(): Boolean = inner.isEmpty()
    operator fun get(key: K): V? = inner[IdentityKey(key)]
    fun containsKey(key: K): Boolean = inner.containsKey(IdentityKey(key))
    operator fun set(key: K, value: V) {
        inner[IdentityKey(key)] = value
    }
    fun put(key: K, value: V): V? = inner.put(IdentityKey(key), value)
    fun remove(key: K): V? = inner.remove(IdentityKey(key))
    fun getOrPut(key: K, defaultValue: () -> V): V = inner.getOrPut(IdentityKey(key), defaultValue)
    val keys: List<K> get() = inner.keys.map { it.ref }
    val values: Collection<V> get() = inner.values
    val entries: List<Pair<K, V>> get() = inner.entries.map { it.key.ref to it.value }
    fun clear() = inner.clear()
}

/** Insertion-ordered set keyed by reference identity (JS `Set` with object members). */
internal class IdentitySet<T : Any> : Iterable<T> {
    private val inner = LinkedHashSet<IdentityKey<T>>()
    val size: Int get() = inner.size
    fun isEmpty(): Boolean = inner.isEmpty()
    operator fun contains(value: T): Boolean = inner.contains(IdentityKey(value))
    /** @return true if added (was absent). */
    fun add(value: T): Boolean = inner.add(IdentityKey(value))
    fun remove(value: T): Boolean = inner.remove(IdentityKey(value))
    override fun iterator(): Iterator<T> = inner.map { it.ref }.iterator()
    fun clear() = inner.clear()
}
