package com.asyncapi.kmp.modelina.interpreter

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

// Port of test/interpreter/unit/InterpretEnum.spec.ts as behavior specs (D20).
class InterpretEnumTest {
    @Test
    fun `should not infer type if schema have type`() {
        val model = assertNotNull(interpretSchema(obj("type" to "number", "enum" to arr("test"))))
        assertEquals("number", model.typeValue)
        assertEquals(listOf<Any?>("test"), model.enumValues)
    }

    @Test
    fun `Should not add enum if it already exist`() {
        val model = assertNotNull(interpretSchema(obj("enum" to arr("test", "test"))))
        assertEquals(listOf<Any?>("test"), model.enumValues)
    }

    @Test
    fun `should not do anything if schema does not contain enum`() {
        val model = assertNotNull(interpretSchema(obj()))
        assertNull(model.typeValue)
        assertNull(model.enumValues)
    }

    @Test
    fun `should add inferred value`() {
        val model = assertNotNull(interpretSchema(obj("enum" to arr("test"))))
        assertEquals("string", model.typeValue)
        assertEquals(listOf<Any?>("test"), model.enumValues)
    }

    @Test
    fun `should infer one type per distinct value type`() {
        val model = assertNotNull(interpretSchema(obj("enum" to arr("a", null, "b", true))))
        assertEquals(listOf("string", "null", "boolean"), model.typeValue)
        assertEquals(listOf<Any?>("a", null, "b", true), model.enumValues)
    }
}
