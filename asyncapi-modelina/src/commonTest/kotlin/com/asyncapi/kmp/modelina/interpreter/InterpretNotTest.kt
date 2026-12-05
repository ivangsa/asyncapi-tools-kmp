package com.asyncapi.kmp.modelina.interpreter

import com.asyncapi.kmp.modelina.testing.MockLogger
import com.asyncapi.kmp.modelina.util.Logger
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

// Port of test/interpreter/unit/InterpretNot.spec.ts as behavior specs (D20): the negated schema is part of the
// interpreted schema instead of a pre-filled model.
class InterpretNotTest {
    private val logger = MockLogger()

    @BeforeTest
    fun mockLogger() = Logger.setLogger(logger)

    @AfterTest
    fun restoreLogger() = Logger.setLogger(null)

    @Test
    fun `should not do anything if not is not defined`() {
        val model = assertNotNull(interpretSchema(obj("type" to "string", "enum" to arr("a"))))
        assertEquals("string", model.typeValue)
        assertEquals(listOf<Any?>("a"), model.enumValues)
    }

    @Test
    fun `should ignore model if interpreter cannot interpret not schema`() {
        // `{}` negates nothing: no type, no enum
        val model = assertNotNull(interpretSchema(obj("type" to "string", "not" to obj())))
        assertEquals("string", model.typeValue)
    }

    @Test
    fun `should warn about true schemas`() {
        val model = assertNotNull(interpretSchema(obj("type" to "string", "not" to true)))
        assertEquals("string", model.typeValue)
        assertTrue(logger.warnMock.calls.isNotEmpty())
    }

    // describe('double negate')
    @Test
    fun `double negate should double negate enum`() {
        val schema = obj("enum" to arr("value"), "not" to obj("enum" to arr("value"), "not" to obj("enum" to arr("value"))))
        val model = assertNotNull(interpretSchema(schema))
        assertEquals(listOf<Any?>("value"), model.enumValues)
    }

    @Test
    fun `double negate should double negate types`() {
        val schema = obj("type" to "string", "not" to obj("type" to "string", "not" to obj("type" to "string")))
        val model = assertNotNull(interpretSchema(schema))
        assertEquals("string", model.typeValue)
    }

    // describe('enums')
    private fun negateEnum(notEnum: List<Any?>, modelEnum: List<Any?>): List<Any?>? =
        interpretSchema(obj("enum" to modelEnum, "not" to obj("enum" to notEnum)))?.enumValues

    @Test
    fun `enums should remove already existing inferred enums`() {
        assertNull(negateEnum(arr("value"), arr("value")))
    }

    @Test
    fun `enums should handle negating only existing enum`() {
        assertEquals(listOf<Any?>("value2"), negateEnum(arr("value"), arr("value", "value2")))
    }

    @Test
    fun `enums should not negating non existing enum`() {
        assertEquals(listOf<Any?>("value2"), negateEnum(arr("value"), arr("value2")))
    }

    @Test
    fun `enums should handle multiple negated enums`() {
        assertEquals(listOf<Any?>("value3"), negateEnum(arr("value", "value2"), arr("value", "value2", "value3")))
    }

    // describe('types')
    private fun negateType(notType: Any, modelType: Any): Any? =
        interpretSchema(obj("type" to modelType, "not" to obj("type" to notType)))?.typeValue

    @Test
    fun `types should handle negating only existing type`() {
        assertNull(negateType("string", "string"))
    }

    @Test
    fun `types should remove already existing inferred type`() {
        assertEquals("number", negateType("string", arr("string", "number")))
    }

    @Test
    fun `types should not negating non existing type`() {
        assertEquals("number", negateType("string", "number"))
    }

    @Test
    fun `types should handle multiple negated types`() {
        assertEquals("integer", negateType(arr("string", "number"), arr("number", "string", "integer")))
    }
}
