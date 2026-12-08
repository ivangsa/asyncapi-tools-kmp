package com.asyncapi.kmp.parser.jsonpath

import com.asyncapi.kmp.parser.AsyncApiParser
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue

class JSONPathCycleTest {

    @Test
    fun `recursive descent terminates on cyclic maps`() {
        val a = linkedMapOf<String, Any?>("name" to "a")
        val b = linkedMapOf<String, Any?>("name" to "b", "parent" to a)
        a["child"] = b
        a["self"] = a
        a["list"] = mutableListOf<Any?>(a, b)
        assertEquals(listOf<Any?>("a", "b"), JSONPath.get<List<Any?>>(a, "$..name"))
        assertSame(b, JSONPath.get<List<Any?>>(a, "$..child")?.single())
        assertEquals(2, JSONPath.get(a, "$..name", emptyList<Any?>()).size)
    }

    @Test
    fun `shared node is matched once`() {
        val shared = linkedMapOf<String, Any?>("id" to "s")
        val root = linkedMapOf<String, Any?>("x" to shared, "y" to shared, "z" to mutableListOf<Any?>(shared))
        assertEquals(listOf<Any?>("s"), JSONPath.get<List<Any?>>(root, "$..id"))
    }

    @Test
    fun `equal but distinct maps are both matched`() {
        val root = linkedMapOf<String, Any?>(
            "x" to linkedMapOf<String, Any?>("id" to "s"),
            "y" to linkedMapOf<String, Any?>("id" to "s"),
        )
        assertEquals(listOf<Any?>("s", "s"), JSONPath.get<List<Any?>>(root, "$..id"))
    }

    @Test
    fun `cyclic list and descent without remaining path`() {
        val list = mutableListOf<Any?>()
        list.add(list)
        list.add(linkedMapOf<String, Any?>("k" to 1))
        assertEquals(listOf<Any?>(1), JSONPath.get<List<Any?>>(list, "$..k"))
        assertEquals(2, JSONPath.getAll(list, "$..").size) // upstream: bare `..` returns the node (lists spliced)
    }

    @Test
    fun `wildcards and filters on cyclic maps are bounded by the path`() {
        val a = linkedMapOf<String, Any?>("t" to "x")
        a["a"] = a
        assertSame(a, JSONPath.get<List<Any?>>(a, "$.a.a.a[?(@.t == 'x')]")?.single())
        assertEquals(listOf<Any?>("x"), JSONPath.get<List<Any?>>(a, "$.a[*].t"))
    }

    @Test
    fun `resolved recursive schema`() = runTest {
        val doc = AsyncApiParser.fromText(
            """
            asyncapi: 3.0.0
            info: {title: t, version: '1'}
            channels:
              c:
                address: c
                messages:
                  m:
                    payload:
                      ${'$'}ref: '#/components/schemas/Node'
            operations:
              o:
                action: send
                channel: {${'$'}ref: '#/channels/c'}
            components:
              schemas:
                Node:
                  type: object
                  properties:
                    name: {type: string}
                    next: {${'$'}ref: '#/components/schemas/Node'}
            """.trimIndent(),
        ).dereference().assignParserIds().getDocument().effectiveRoot
        val types = JSONPath.get(doc, "$..type", emptyList<String>())
        assertTrue(types.isNotEmpty())
        assertTrue(JSONPath.get(doc, "$..x-parser-schema-id", emptyList<String>()).isNotEmpty())
        assertEquals(1, JSONPath.get(doc, "$..next", emptyList<Any?>()).size)
    }
}
