package com.asyncapi.kmp.modelina.util

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class IdentityTest {
    @Test
    fun equalButDistinctMapsAreDifferentKeys() {
        val a = mutableMapOf<String, Any?>("type" to "string")
        val b = mutableMapOf<String, Any?>("type" to "string")
        val m = IdentityMap<Any, String>()
        m[a] = "A"
        m[b] = "B"
        assertEquals(2, m.size)
        assertEquals("A", m[a])
        assertEquals("B", m[b])
        assertNull(m[mutableMapOf<String, Any?>("type" to "string")])
    }

    @Test
    fun cyclicGraphsDoNotRecurse() {
        val node = LinkedHashMap<String, Any?>()
        node["properties"] = mapOf("self" to node)
        val set = IdentitySet<Any>()
        assertTrue(set.add(node))
        assertFalse(set.add(node))
        assertTrue(node in set)
        val m = IdentityMap<Any, Int>()
        m[node] = 1
        assertEquals(1, m[node])
    }

    @Test
    fun insertionOrderIsKept() {
        val keys = (1..50).map { mutableListOf<Any>(it) }
        val m = IdentityMap<Any, Int>()
        keys.forEachIndexed { i, k -> m[k] = i }
        m.remove(keys[10])
        assertEquals(keys.filterIndexed { i, _ -> i != 10 }, m.keys)
        val s = IdentitySet<Any>()
        keys.reversed().forEach { s.add(it) }
        assertEquals(keys.reversed(), s.toList())
    }
}
