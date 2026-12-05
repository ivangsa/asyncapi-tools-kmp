package com.asyncapi.kmp.modelina.interpreter

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame

// Port of test/interpreter/unit/InterpretAdditionalItems.spec.ts as behavior specs (D20).
class InterpretAdditionalItemsTest {
    @Test
    fun `should try and interpret additionalItems schema`() {
        val additionalItems = obj("type" to "string")
        val model = assertNotNull(interpretSchema(obj("type" to "array", "additionalItems" to additionalItems)))
        assertEquals("string", model.additionalItemsModel?.typeValue)
        assertSame(additionalItems, model.additionalItemsModel?.input)
    }

    @Test
    fun `should be able to define additionalItems as false`() {
        val model = assertNotNull(interpretSchema(obj("type" to "array", "additionalItems" to false)))
        assertNull(model.additionalItemsModel)
    }

    @Test
    fun `should only work if model is array type`() {
        val model = assertNotNull(interpretSchema(obj("type" to "string", "additionalItems" to obj("type" to "string"))))
        assertNull(model.additionalItemsModel)
    }

    @Test
    fun `should apply to models without type`() {
        val model = assertNotNull(interpretSchema(obj("additionalItems" to obj("type" to "string"))))
        assertEquals("string", model.additionalItemsModel?.typeValue)
    }

    @Test
    fun `should default to true`() {
        val model = assertNotNull(interpretSchema(obj("type" to "array")))
        assertEquals(ALL_TYPES, model.additionalItemsModel?.typeValue)
        assertEquals(true, model.additionalItemsModel?.input)
    }

    @Test
    fun `should apply ignoreAdditionalItems for schemas with items`() {
        val schema = obj("type" to "array", "items" to obj("type" to "string"))
        val model = assertNotNull(interpretSchema(schema, ignoreAdditionalItems = true))
        assertNull(model.additionalItemsModel)
    }

    @Test
    fun `should not apply ignoreAdditionalItems for schemas without items`() {
        val model = assertNotNull(interpretSchema(obj("type" to "array"), ignoreAdditionalItems = true))
        assertEquals(ALL_TYPES, model.additionalItemsModel?.typeValue)
    }

    @Test
    fun `should not apply ignoreAdditionalItems for schemas with explicit additionalItems`() {
        val schema = obj("type" to "array", "items" to obj("type" to "string"), "additionalItems" to obj("type" to "number"))
        val model = assertNotNull(interpretSchema(schema, ignoreAdditionalItems = true))
        assertEquals("number", model.additionalItemsModel?.typeValue)
    }
}
