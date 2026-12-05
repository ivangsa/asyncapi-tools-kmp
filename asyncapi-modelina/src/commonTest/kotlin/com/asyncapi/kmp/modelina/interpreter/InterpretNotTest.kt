package com.asyncapi.kmp.modelina.interpreter

import com.asyncapi.kmp.modelina.metamodel.CommonModel
import com.asyncapi.kmp.modelina.metamodel.assertJsEquals
import com.asyncapi.kmp.modelina.testing.MockLogger
import com.asyncapi.kmp.modelina.util.Logger
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

private val interpreterOptions = Interpreter.defaultInterpreterOptions
private val expectedInterpreterOptions = interpreterOptions.copy(allowInheritance = false)

class InterpretNotTest {
    private val logger = MockLogger()

    @BeforeTest
    fun mockLogger() = Logger.setLogger(logger)

    @AfterTest
    fun restoreLogger() = Logger.setLogger(null)

    @Test
    fun `should not do anything if not is not defined`() {
        val schema = obj()
        val model = CommonModel()
        val interpreter = MockInterpreter()
        interpretNot(schema, model, interpreter, interpreterOptions)
        interpreter.interpretMock.assertCalledTimes(0)
        assertTrue(model.props.isEmpty())
    }

    @Test
    fun `should ignore model if interpreter cannot interpret not schema`() {
        val schema = obj("not" to obj())
        val model = CommonModel()
        val interpreter = MockInterpreter()
        interpreter.interpretReturn = CommonModel()

        interpretNot(schema, model, interpreter, interpreterOptions)

        assertTrue(model.props.isEmpty())
    }

    @Test
    fun `should warn about true schemas`() {
        val schema = obj("not" to true)
        val model = CommonModel()
        val interpreter = MockInterpreter()
        interpreter.interpretReturn = CommonModel()

        interpretNot(schema, model, interpreter, interpreterOptions)

        interpreter.interpretMock.assertCalledTimes(0)
        assertTrue(model.props.isEmpty())
        assertTrue(logger.warnMock.calls.isNotEmpty())
    }

    class `double negate` {
        @Test
        fun `should double negate enum`() {
            val schema = obj("not" to obj("enum" to arr("value"), "not" to obj("enum" to arr("value"))))
            val model = CommonModel()
            model.enum = mutableListOf("value")
            val interpreter = MockInterpreter()
            interpreter.interpretReturn = CommonModel()

            interpretNot(schema, model, interpreter, interpreterOptions)

            interpreter.interpretMock.assertJsNthCalledWith(1, schema["not"], expectedInterpreterOptions)
            assertJsEquals(listOf("value"), model.enum)
        }

        @Test
        fun `should double negate types`() {
            val schema = obj("not" to obj("type" to "string", "not" to obj("type" to "string")))
            val model = CommonModel()
            model.type = "string"
            val interpreter = MockInterpreter()
            interpreter.interpretReturn = CommonModel()

            interpretNot(schema, model, interpreter, interpreterOptions)

            interpreter.interpretMock.assertJsNthCalledWith(1, schema["not"], expectedInterpreterOptions)
            assertEquals("string", model.type)
        }
    }

    class enums {
        private fun run(notEnum: List<Any?>, modelEnum: List<Any?>): CommonModel {
            val schema = obj("not" to obj("enum" to notEnum))
            val model = CommonModel()
            model.enum = modelEnum.toMutableList()
            val interpreter = MockInterpreter()
            val mockedReturnModel = CommonModel()
            @Suppress("UNCHECKED_CAST")
            mockedReturnModel.enum = (schema["not"] as Map<String, Any?>)["enum"] as MutableList<Any?>
            interpreter.interpretReturn = mockedReturnModel

            interpretNot(schema, model, interpreter, interpreterOptions)

            interpreter.interpretMock.assertJsNthCalledWith(1, schema["not"], expectedInterpreterOptions)
            return model
        }

        @Test
        fun `should remove already existing inferred enums`() {
            assertNull(run(arr("value"), arr("value")).enum)
        }

        @Test
        fun `should handle negating only existing enum`() {
            assertJsEquals(listOf("value2"), run(arr("value"), arr("value", "value2")).enum)
        }

        @Test
        fun `should not negating non existing enum`() {
            assertJsEquals(listOf("value2"), run(arr("value"), arr("value2")).enum)
        }

        @Test
        fun `should handle multiple negated enums`() {
            assertJsEquals(listOf("value3"), run(arr("value", "value2"), arr("value", "value2", "value3")).enum)
        }
    }

    class types {
        private fun run(notType: Any, modelType: Any): CommonModel {
            val schema = obj("not" to obj("type" to notType))
            val model = CommonModel()
            model.type = modelType
            val interpreter = MockInterpreter()
            val mockedReturnModel = CommonModel()
            @Suppress("UNCHECKED_CAST")
            mockedReturnModel.type = (schema["not"] as Map<String, Any?>)["type"]
            interpreter.interpretReturn = mockedReturnModel

            interpretNot(schema, model, interpreter, interpreterOptions)

            interpreter.interpretMock.assertJsNthCalledWith(1, schema["not"], expectedInterpreterOptions)
            return model
        }

        @Test
        fun `should handle negating only existing type`() {
            assertNull(run("string", "string").type)
        }

        @Test
        fun `should remove already existing inferred type`() {
            assertEquals("number", run("string", arr("string", "number")).type)
        }

        @Test
        fun `should not negating non existing type`() {
            assertEquals("number", run("string", "number").type)
        }

        @Test
        fun `should handle multiple negated types`() {
            assertEquals("integer", run(arr("string", "number"), arr("number", "string", "integer")).type)
        }
    }
}
