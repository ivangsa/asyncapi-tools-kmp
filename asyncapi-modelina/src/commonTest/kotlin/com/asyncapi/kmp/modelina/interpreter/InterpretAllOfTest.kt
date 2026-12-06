package com.asyncapi.kmp.modelina.interpreter

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/**
 * Port of test/interpreter/unit/InterpretAllOf.spec.ts as behavior specs (D20).
 *
 * Some of these test are purely theoretical and have little if any merit
 * on a JSON Schema which actually makes sense but are used to test the principles.
 */
class InterpretAllOfTest {
    @Test
    fun `should not do anything if schema does not contain allOf`() {
        val model = assertNotNull(interpretSchema(obj("type" to "object"), allowInheritance = true))
        assertNull(model.extendModels)
        assertNull(model.propertyNames)
    }

    @Test
    fun `should combine schemas if inheritance is disabled`() {
        val schema = obj(
            "allOf" to arr(
                obj("type" to "object", "\$id" to "a", "properties" to obj("a" to obj("type" to "string"))),
                obj("properties" to obj("b" to obj("type" to "number"))),
            ),
        )
        val model = assertNotNull(interpretSchema(schema))
        assertEquals("object", model.typeValue)
        assertEquals(listOf("a", "b"), model.propertyNames)
        assertNull(model.extendModels)
    }

    @Test
    fun `should ignore model if interpreter cannot interpret schema`() {
        val model = assertNotNull(interpretSchema(obj("allOf" to arr(false)), allowInheritance = true))
        assertNull(model.extendModels)
        assertNull(model.typeValue)
    }

    @Test
    fun `should handle empty allOf array`() {
        val model = assertNotNull(interpretSchema(obj("allOf" to arr()), allowInheritance = true))
        assertNull(model.extendModels)
        assertNull(model.typeValue)
    }

    @Test
    fun `should extend model`() {
        val schema = obj("allOf" to arr(obj("type" to "object", "\$id" to "test", "properties" to obj("a" to obj("type" to "string")))))
        val model = assertNotNull(interpretSchema(schema, allowInheritance = true))
        assertEquals(listOf("test"), model.extendModels?.map { it.id })
        // still merged as well
        assertEquals(listOf("a"), model.propertyNames)
    }

    @Test
    fun `should not extend non-object models`() {
        val schema = obj("allOf" to arr(obj("type" to "string", "\$id" to "test")))
        val model = assertNotNull(interpretSchema(schema, allowInheritance = true))
        assertNull(model.extendModels)
        assertEquals("string", model.typeValue)
    }

    @Test
    fun `should ignore allOf when oneOf is present`() {
        val schema = obj(
            "allOf" to arr(obj("type" to "object", "\$id" to "test")),
            "oneOf" to arr(obj("type" to "object", "\$id" to "one")),
        )
        val model = assertNotNull(interpretSchema(schema, allowInheritance = true))
        assertNull(model.extendModels)
    }

    @Test
    fun `should fail if inheritance is enabled and cache disabled`() {
        val e = assertFailsWith<Exception> {
            interpretSchema(obj("allOf" to arr(obj("type" to "object"))), allowInheritance = true, disableCache = true)
        }
        assertEquals(
            "Inheritance is enabled in combination with allOf but cache is disabled. Inheritance will not work as expected.",
            e.message,
        )
    }

    // AsyncAPI dialect (upstream AsyncapiV2Schema, M3.001)
    @Test
    fun `should set discriminator`() {
        val item1 = obj("type" to "object", "\$id" to "test", "discriminator" to "test")
        val model = assertNotNull(interpretSchema(obj("allOf" to arr(item1)), dialect = SchemaDialect.ASYNCAPI))
        assertEquals("test", model.discriminatorName)
        assertNull(interpretSchema(obj("allOf" to arr(item1)))?.discriminatorName)
    }
}
