package com.asyncapi.kmp.tools.optimizer.util

import com.asyncapi.kmp.tools.optimizer.internal.PathSeg
import com.asyncapi.kmp.tools.optimizer.internal.pathGet
import com.asyncapi.kmp.tools.optimizer.internal.pathSet
import kotlin.test.Test
import kotlin.test.assertEquals

class JsonGraphTest {
    @Test
    fun `pathGet Index reads a list element`() {
        val root = mapOf("items" to listOf("a", "b"))
        assertEquals("b", pathGet(root, listOf(PathSeg.Key("items"), PathSeg.Index(1))))
    }

    @Test
    fun `pathGet Index reads a map with a numeric string key`() {
        val root = mapOf("items" to mapOf("0" to "zero", "1" to "one"))
        assertEquals("one", pathGet(root, listOf(PathSeg.Key("items"), PathSeg.Index(1))))
    }

    @Test
    fun `pathSet Index writes a map with a numeric string key`() {
        val root = linkedMapOf<String, Any?>("items" to linkedMapOf<String, Any?>("0" to "zero"))
        pathSet(root, listOf(PathSeg.Key("items"), PathSeg.Index(1)), "one")
        val items = root["items"] as Map<*, *>
        assertEquals("one", items["1"])
    }
}
