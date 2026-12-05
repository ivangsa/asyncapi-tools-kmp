package com.asyncapi.kmp.modelina.interpreter

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame

// Port of test/interpreter/unit/interpretPatternProperties.spec.ts as behavior specs (D20).
class InterpretPatternPropertiesTest {
    @Test
    fun `should not do anything if schema does not contain patternProperties`() {
        assertNull(interpretSchema(obj("type" to "object"))?.patternNames)
    }

    @Test
    fun `should not do anything if schema is boolean`() {
        assertNull(interpretSchema(true)?.patternNames)
    }

    @Test
    fun `should ignore model if interpreter cannot interpret patternProperties schema`() {
        val model = assertNotNull(interpretSchema(obj("type" to "object", "patternProperties" to obj("pattern" to false))))
        assertNull(model.patternNames)
    }

    @Test
    fun `should use as is`() {
        val patternSchema = obj("type" to "string")
        val model = assertNotNull(interpretSchema(obj("patternProperties" to obj("pattern" to patternSchema))))
        assertEquals(listOf("pattern"), model.patternNames)
        assertEquals("string", model.patternProperty("pattern")?.typeValue)
        assertSame(patternSchema, model.patternProperty("pattern")?.input)
        // patternProperties do not make the model an object
        assertNull(model.typeValue)
    }
}
