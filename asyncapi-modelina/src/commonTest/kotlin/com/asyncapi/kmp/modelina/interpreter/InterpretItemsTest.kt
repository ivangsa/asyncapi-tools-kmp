package com.asyncapi.kmp.modelina.interpreter

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame

// Port of test/interpreter/unit/InterpretItems.spec.ts as behavior specs (D20).
class InterpretItemsTest {
    @Test
    fun `should not do anything if schema does not contain items`() {
        val model = assertNotNull(interpretSchema(obj()))
        assertNull(model.typeValue)
        assertNull(model.itemModel)
        assertNull(model.tupleModels)
    }

    @Test
    fun `should ignore model if interpreter cannot interpret item schema`() {
        val model = assertNotNull(interpretSchema(obj("items" to false)))
        assertEquals("array", model.typeValue)
        assertNull(model.itemModel)
        assertNull(model.tupleModels)
    }

    // describe('single item schemas')
    @Test
    fun `single item schemas should set items`() {
        val items = obj("type" to "string")
        val model = assertNotNull(interpretSchema(obj("items" to items)))
        assertEquals("string", model.itemModel?.typeValue)
        assertSame(items, model.itemModel?.input)
    }

    @Test
    fun `single item schemas should infer type of model`() {
        val model = assertNotNull(interpretSchema(obj("items" to obj("type" to "string"))))
        assertEquals("array", model.typeValue)
    }

    // describe('multiple item schemas')
    @Test
    fun `multiple item schemas should set items`() {
        val model = assertNotNull(interpretSchema(obj("items" to arr(obj("type" to "string"), obj("type" to "number")))))
        assertEquals(listOf<Any?>("string", "number"), model.tupleModels?.map { it.typeValue })
    }

    @Test
    fun `multiple item schemas should infer type of model`() {
        val model = assertNotNull(interpretSchema(obj("items" to arr(obj("type" to "string"), obj("type" to "number")))))
        assertEquals("array", model.typeValue)
    }

    @Test
    fun `multiple item schemas should fill gaps left by false item schemas`() {
        // QUIRK Q14 (fixed): upstream leaves a hole (sparse array) and crashes in CommonModelToMetaModel
        val model = assertNotNull(interpretSchema(obj("items" to arr(false, obj("type" to "string"), false))))
        assertEquals(listOf<Any?>(ALL_TYPES, "string"), model.tupleModels?.map { it.typeValue })
    }

    @Test
    fun `should merge items from allOf`() {
        val schema = obj(
            "allOf" to arr(
                obj("items" to obj("type" to "string")),
                obj("items" to obj("type" to "number")),
            ),
        )
        val model = assertNotNull(interpretSchema(schema))
        assertEquals("array", model.typeValue)
        assertEquals(listOf("string", "number"), model.itemModel?.typeValue)
    }
}
