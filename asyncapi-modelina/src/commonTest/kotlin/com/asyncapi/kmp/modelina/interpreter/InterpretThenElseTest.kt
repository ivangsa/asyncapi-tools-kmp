package com.asyncapi.kmp.modelina.interpreter

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

// Port of test/interpreter/unit/InterpretThenElse.spec.ts as behavior specs (D20).
class InterpretThenElseTest {
    @Test
    fun `should not do anything if schema does not contain then or else`() {
        val schema = obj("type" to "object", "if" to obj("properties" to obj("a" to obj("type" to "string"))))
        val model = assertNotNull(interpretSchema(schema))
        assertNull(model.propertyNames)
        assertNull(model.unionModels)
    }

    private fun eventSchema() = obj(
        "type" to "object",
        "properties" to obj("event_time" to obj("type" to "string", "format" to "date-time")),
        "required" to arr("event_time"),
    )

    @Test
    fun `should handle required properties`() {
        val model1 = assertNotNull(interpretSchema(obj("then" to eventSchema())))
        assertNotNull(model1.property("event_time"))
        assertNull(model1.requiredNames)

        val model2 = assertNotNull(interpretSchema(obj("else" to obj("allOf" to arr(eventSchema())))))
        assertNotNull(model2.property("event_time"))
        assertNull(model2.requiredNames)
    }

    @Test
    fun `should keep own required properties`() {
        val model = assertNotNull(interpretSchema(obj("required" to arr("a"), "then" to eventSchema())))
        assertEquals(listOf("a"), model.requiredNames)
    }

    @Test
    fun `should handle recursive schemas`() {
        val schema = obj(
            "\$schema" to "http://json-schema.org/draft-07/schema#",
            "properties" to obj(
                "condition" to obj("type" to "string"),
                "test" to obj("properties" to obj("test2" to obj("type" to "string"))),
            ),
            "if" to obj("properties" to obj("condition" to obj("const" to "something"))),
            "then" to obj("properties" to obj("test" to obj("required" to arr("test2")))),
        )

        val model = assertNotNull(interpretSchema(schema))

        assertNotNull(model.property("test"))
        assertNull(model.property("test")?.requiredNames)
    }
}
