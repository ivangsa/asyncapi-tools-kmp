package com.asyncapi.kmp.modelina.metamodel

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNotEquals

class Draft4SchemaTest {
    // describe('Draft4Schema') > describe('toSchema')

    @Test
    fun `should throw error when trying to convert non-object`() {
        val expectedError = "Could not convert input to expected copy of Draft4Schema"
        val e = assertFailsWith<Exception> { Draft4Schema.toSchema(1) }
        assertEquals(expectedError, e.message)
    }

    @Test
    fun `should handle recursive schemas`() {
        val recursiveDoc = linkedMapOf<String, Any?>("type" to "object", "properties" to linkedMapOf<String, Any?>())
        val doc = linkedMapOf<String, Any?>("type" to "object", "properties" to linkedMapOf<String, Any?>("test" to recursiveDoc))
        @Suppress("UNCHECKED_CAST")
        (recursiveDoc["properties"] as MutableMap<String, Any?>)["test"] = doc
        val d = Draft4Schema.toSchema(doc)
        assertIs<Draft4Schema>(d)
        val d2 = Draft4Schema.toSchema(d)
        assertIs<Draft4Schema>(d2)
    }

    @Test
    fun `should never return the same instance of properties`() {
        val doc = mapOf("type" to "string", "properties" to mapOf("test" to mapOf("type" to "string")))
        val d = Draft4Schema.toSchema(doc)
        assertIs<Draft4Schema>(d)
        val d2 = Draft4Schema.toSchema(d)
        assertIs<Draft4Schema>(d2)
        d.properties!!["test"]!!.id = "test"
        assertEquals("test", d.properties!!["test"]!!.id)
        assertNotEquals("test", d2.properties!!["test"]!!.id)
    }

    @Test
    fun `should never return the same instance of items`() {
        val doc = mapOf("type" to "string", "items" to listOf(mapOf("type" to "string")))
        val d = Draft4Schema.toSchema(doc)
        assertIs<Draft4Schema>(d)
        val d2 = Draft4Schema.toSchema(d)
        assertIs<Draft4Schema>(d2)
        @Suppress("UNCHECKED_CAST")
        val dItems = d.items as List<Draft4Schema>
        @Suppress("UNCHECKED_CAST")
        val d2Items = d2.items as List<Draft4Schema>
        dItems[0].id = "test"
        assertEquals("test", dItems[0].id)
        assertNotEquals("test", d2Items[0].id)
    }

    @Test
    fun `should never convert value properties`() {
        val doc = mapOf("enum" to listOf(mapOf("test" to mapOf("type" to "string"))))
        val d = Draft4Schema.toSchema(doc)
        assertIs<Draft4Schema>(d)
        assertEquals(false, d.enum!![0] is Draft4Schema)
    }
}
