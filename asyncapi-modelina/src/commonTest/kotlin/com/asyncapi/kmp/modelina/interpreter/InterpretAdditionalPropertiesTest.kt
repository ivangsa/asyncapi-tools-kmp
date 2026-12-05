package com.asyncapi.kmp.modelina.interpreter

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame

// Port of test/interpreter/unit/InterpretAdditionalProperties.spec.ts as behavior specs (D20).
class InterpretAdditionalPropertiesTest {
    @Test
    fun `should try and interpret additionalProperties schema`() {
        val additionalProperties = obj("type" to "string")
        val model = assertNotNull(interpretSchema(obj("type" to "object", "additionalProperties" to additionalProperties)))
        assertEquals("string", model.additionalPropertiesModel?.typeValue)
        assertSame(additionalProperties, model.additionalPropertiesModel?.input)
    }

    @Test
    fun `should be able to define additionalProperties as false`() {
        val model = assertNotNull(interpretSchema(obj("type" to "object", "additionalProperties" to false)))
        assertNull(model.additionalPropertiesModel)
    }

    @Test
    fun `should only work if model is object type`() {
        val schema = obj("type" to "string", "additionalProperties" to obj("type" to "string"))
        assertNull(interpretSchema(schema)?.additionalPropertiesModel)
        // no type yet when additionalProperties is interpreted (`properties` adds `object` later)
        val untyped = obj("properties" to obj("a" to obj("type" to "string")), "additionalProperties" to obj("type" to "string"))
        assertNull(interpretSchema(untyped)?.additionalPropertiesModel)
    }

    @Test
    fun `should default to true`() {
        val model = assertNotNull(interpretSchema(obj("type" to "object")))
        assertEquals(ALL_TYPES, model.additionalPropertiesModel?.typeValue)
        assertEquals(true, model.additionalPropertiesModel?.input)
    }

    @Test
    fun `should apply ignoreAdditionalProperties for schemas with properties`() {
        val schema = obj("type" to "object", "properties" to obj("property1" to obj("type" to "string")))
        val model = assertNotNull(interpretSchema(schema, ignoreAdditionalProperties = true))
        assertNull(model.additionalPropertiesModel)
    }

    @Test
    fun `should not apply ignoreAdditionalProperties for schemas explicit additionalProperties`() {
        val schema = obj(
            "type" to "object",
            "properties" to obj("property1" to obj("type" to "string")),
            "additionalProperties" to true,
        )
        val model = assertNotNull(interpretSchema(schema, ignoreAdditionalProperties = true))
        assertEquals(ALL_TYPES, model.additionalPropertiesModel?.typeValue)
    }

    @Test
    fun `should not apply ignoreAdditionalProperties if no other properties defined`() {
        val model = assertNotNull(interpretSchema(obj("type" to "object"), ignoreAdditionalProperties = true))
        assertEquals(ALL_TYPES, model.additionalPropertiesModel?.typeValue)
    }
}
