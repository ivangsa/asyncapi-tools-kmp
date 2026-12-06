package com.asyncapi.kmp.modelina.interpreter

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

// Port of test/interpreter/unit/InterpretOneOf.spec.ts as behavior specs (D20).
class InterpretOneOfTest {
    @Test
    fun `should not do anything if schema does not contain oneOf`() {
        val model = assertNotNull(interpretSchema(obj("type" to "string")))
        assertNull(model.unionModels)
    }

    @Test
    fun `should add oneOf items to CommonModel union`() {
        val model = assertNotNull(interpretSchema(obj("oneOf" to arr(obj("type" to "string"), false, obj("type" to "number")))))
        assertEquals(listOf<Any?>("string", "number"), model.unionModels?.map { it.typeValue })
        assertNull(model.discriminatorName)
    }

    // describe('discriminator'): AsyncAPI dialect (upstream AsyncapiV2Schema, M3.001)
    @Test
    fun `should set discriminator when discriminator is set in schema`() {
        val item1 = obj("type" to "object", "\$id" to "test", "properties" to obj("test" to obj("const" to "a")))
        val schema = obj("discriminator" to "test", "oneOf" to arr(item1))
        val model = assertNotNull(interpretSchema(schema, dialect = SchemaDialect.ASYNCAPI))
        assertEquals("test", model.discriminatorName)
        // the oneOf item is interpreted with the discriminator: its discriminator property const becomes an enum
        val item = assertNotNull(model.unionModels?.single())
        assertEquals("test", item.id)
        assertEquals(listOf<Any?>("a"), item.property("test")?.enumValues)
    }

    @Test
    fun `should set discriminator when discriminator is set in one of the oneOf models`() {
        // the item's own oneOf sets its model discriminator (upstream mocks the interpreted model)
        val item1 = obj("discriminator" to "test", "type" to "object", "\$id" to "test", "oneOf" to arr(obj("type" to "object")))
        val model = assertNotNull(interpretSchema(obj("oneOf" to arr(item1)), dialect = SchemaDialect.ASYNCAPI))
        assertEquals("test", model.discriminatorName)
    }
}
