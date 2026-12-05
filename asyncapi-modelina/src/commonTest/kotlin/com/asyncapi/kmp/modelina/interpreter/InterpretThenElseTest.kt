package com.asyncapi.kmp.modelina.interpreter

import com.asyncapi.kmp.modelina.metamodel.CommonModel
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class InterpretThenElseTest {
    @Test
    fun `should not do anything if schema does not contain then or else`() {
        val model = CommonModel()
        val interpreter = MockInterpreter()

        InterpretThenElse(obj(), model, interpreter)

        interpreter.interpretMock.assertCalledTimes(0)
        assertNull(model.union) // addItemUnion not.toHaveBeenCalled
        assertTrue(model.props.isEmpty())
    }

    @Test
    fun `should handle required properties`() {
        val model1 = CommonModel()
        val model2 = CommonModel()

        fun eventSchema() = obj(
            "type" to "object",
            "properties" to obj("event_time" to obj("type" to "string", "format" to "date-time")),
            "required" to arr("event_time"),
        )

        InterpretThenElse(obj("then" to eventSchema()), model1, Interpreter(), InterpreterOptions())

        assertNotNull(model1.properties?.get("event_time"))
        assertNull(model1.required)

        InterpretThenElse(
            obj("else" to obj("allOf" to arr(eventSchema()))),
            model2,
            Interpreter(),
            InterpreterOptions(),
        )

        assertNotNull(model2.properties?.get("event_time"))
        assertNull(model2.required)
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

        val model = Interpreter().interpret(schema)

        assertNotNull(model?.properties?.get("test"))
        assertNull(model?.properties?.get("test")?.required)
    }
}
