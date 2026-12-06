package com.asyncapi.kmp.modelina.interpreter

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

// Port of test/interpreter/unit/InterpretConst.spec.ts as behavior specs (D20).
class InterpretConstTest {
    @Test
    fun `should not do anything if schema does not contain const`() {
        val model = assertNotNull(interpretSchema(obj("type" to "string")))
        assertEquals(false, model.hasConst)
        assertNull(model.enumValues)
        assertEquals("string", model.typeValue)
    }

    @Test
    fun `should not infer type from const if schema have type`() {
        val model = assertNotNull(interpretSchema(obj("type" to "number", "const" to "test")))
        assertEquals("number", model.typeValue)
        assertEquals("test", model.constValue)
        // const becomes enum only with a discriminator (AsyncAPI/OpenAPI/Swagger, M3.001)
        assertNull(model.enumValues)
    }

    @Test
    fun `should infer type from const`() {
        val model = assertNotNull(interpretSchema(obj("const" to "test")))
        assertEquals("string", model.typeValue)
        assertEquals("test", model.constValue)
    }

    @Test
    fun `should keep JSON null const`() {
        val model = assertNotNull(interpretSchema(obj("const" to null)))
        assertEquals(true, model.hasConst)
        assertNull(model.constValue)
        assertEquals("null", model.typeValue)
    }

    @Test
    fun `should keep falsy const`() {
        val model = assertNotNull(interpretSchema(obj("const" to false)))
        assertEquals(false, model.constValue)
        assertEquals("boolean", model.typeValue)
    }

    // AsyncAPI dialect (upstream AsyncapiV2Schema, M3.001); `should not infer unknown type` dropped: mock-only
    // (inferTypeFromValue returns a type for every JSON value).
    @Test
    fun `should not infer type from const if schema have type (AsyncAPI, discriminator)`() {
        val model = assertNotNull(interpretWithDiscriminator(obj("type" to "string", "const" to "test")))
        assertEquals("string", model.typeValue)
        assertEquals(listOf<Any?>("test"), model.enumValues)
    }

    @Test
    fun `should infer type and enum`() {
        val model = assertNotNull(interpretWithDiscriminator(obj("const" to "test")))
        assertEquals(listOf<Any?>("test"), model.enumValues)
        assertEquals("test", model.constValue)
        assertEquals("string", model.typeValue)
    }

    private fun interpretWithDiscriminator(schema: Any?) =
        Interpreter(SchemaDialect.ASYNCAPI).interpret(schema, InterpretContext(discriminator = "test"))
}
