package com.asyncapi.kmp.modelina.interpreter

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame

/**
 * Port of test/interpreter/unit/InterpretProperties.spec.ts as behavior specs (D20).
 *
 * Some of these test are purely theoretical and have little if any merit
 * on a JSON Schema which actually makes sense but are used to test the principles.
 */
class InterpretPropertiesTest {
    @Test
    fun `should not do anything if schema does not contain properties`() {
        val model = assertNotNull(interpretSchema(obj("type" to "string")))
        assertNull(model.propertyNames)
        assertEquals("string", model.typeValue)
    }

    @Test
    fun `should ignore model if interpreter cannot interpret property schema`() {
        val model = assertNotNull(interpretSchema(obj("properties" to obj("property1" to false))))
        assertNull(model.property("property1"))
        assertEquals("object", model.typeValue)
    }

    @Test
    fun `should infer type of model`() {
        val model = assertNotNull(interpretSchema(obj("properties" to obj("property1" to obj("type" to "string")))))
        assertEquals("object", model.typeValue)
    }

    @Test
    fun `should go trough properties and add it to model`() {
        val property1 = obj("type" to "string")
        val model = assertNotNull(interpretSchema(obj("properties" to obj("property1" to property1, "property2" to true))))
        assertEquals(listOf("property1", "property2"), model.propertyNames)
        assertEquals("string", model.property("property1")?.typeValue)
        assertSame(property1, model.property("property1")?.input)
        assertEquals(ALL_TYPES, model.property("property2")?.typeValue)
    }

    @Test
    fun `should share models of the same property schema`() {
        val shared = obj("type" to "string")
        val model = assertNotNull(interpretSchema(obj("properties" to obj("a" to shared, "b" to shared))))
        assertSame(model.property("a"), model.property("b"))
    }

    // AsyncAPI dialect (upstream AsyncapiV2Schema, M3.001)
    @Test
    fun `should set discriminator when discriminator is set in interpreterOptions`() {
        val schema = obj("type" to "object", "properties" to obj("discriminatorProperty" to obj("type" to "string", "const" to "a")))
        val model = assertNotNull(
            Interpreter(SchemaDialect.ASYNCAPI).interpret(schema, InterpretContext(discriminator = "discriminatorProperty")),
        )
        assertEquals("discriminatorProperty", model.discriminatorName)
        // the property is interpreted with the discriminator: its const becomes an enum
        assertEquals(listOf<Any?>("a"), model.property("discriminatorProperty")?.enumValues)
    }
}
