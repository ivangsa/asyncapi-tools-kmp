package com.asyncapi.kmp.modelina.interpreter

import com.asyncapi.kmp.modelina.metamodel.CommonModel
import kotlin.test.Test
import kotlin.test.assertNull
import kotlin.test.assertSame

// jest.mock(CommonModel): `model.addAdditionalProperty` toHaveBeenNthCalledWith(1, m, schema) -> on a fresh model the
// real method sets `model.additionalProperties = m`; not.toHaveBeenCalled -> stays undefined.
class InterpretAdditionalPropertiesTest {
    @Test
    fun `should try and interpret additionalProperties schema`() {
        val schema = obj("additionalProperties" to obj("type" to "string"))
        val model = CommonModel()
        model.type = "object"
        val interpreter = MockInterpreter()
        val mockedReturnModel = CommonModel()
        interpreter.interpretReturn = mockedReturnModel

        interpretAdditionalProperties(schema, model, interpreter)

        interpreter.interpretMock.assertJsNthCalledWith(1, obj("type" to "string"), Interpreter.defaultInterpreterOptions)
        assertSame(mockedReturnModel, model.additionalProperties)
    }

    @Test
    fun `should ignore model if interpreter cannot interpret additionalProperty schema`() {
        val schema = obj()
        val model = CommonModel()
        model.type = "object"
        val interpreter = MockInterpreter()
        interpreter.interpretReturn = null

        interpretAdditionalProperties(schema, model, interpreter)

        assertNull(model.additionalProperties)
    }

    @Test
    fun `should be able to define additionalProperties as false`() {
        val schema = obj("additionalProperties" to false)
        val model = CommonModel()
        model.type = "object"
        val interpreter = MockInterpreter()
        interpreter.interpretReturn = null

        interpretAdditionalProperties(schema, model, interpreter)

        interpreter.interpretMock.assertJsNthCalledWith(1, false, Interpreter.defaultInterpreterOptions)
        assertNull(model.additionalProperties)
    }

    @Test
    fun `should only work if model is object type`() {
        val schema = obj()
        val model = CommonModel()
        model.type = "string"
        val interpreter = MockInterpreter()
        val mockedReturnModel = CommonModel()
        interpreter.interpretReturn = mockedReturnModel

        interpretAdditionalProperties(schema, model, interpreter)

        interpreter.interpretMock.assertCalledTimes(0)
        assertNull(model.additionalProperties)
    }

    @Test
    fun `should default to true`() {
        val schema = obj()
        val model = CommonModel()
        model.type = "object"
        val interpreter = MockInterpreter()
        val mockedReturnModel = CommonModel()
        interpreter.interpretReturn = mockedReturnModel

        interpretAdditionalProperties(schema, model, interpreter)

        interpreter.interpretMock.assertJsNthCalledWith(1, true, Interpreter.defaultInterpreterOptions)
        assertSame(mockedReturnModel, model.additionalProperties)
    }

    @Test
    fun `should apply ignoreAdditionalProperties for schemas with properties`() {
        val schema = obj("properties" to obj("property1" to obj("type" to "string")))
        val model = CommonModel()
        model.type = "object"
        val interpreter = MockInterpreter()
        val options = InterpreterOptions(ignoreAdditionalProperties = true)
        val mockedReturnModel = CommonModel()
        interpreter.interpretReturn = mockedReturnModel

        interpretAdditionalProperties(schema, model, interpreter, options)

        interpreter.interpretMock.assertJsNthCalledWith(1, false, options)
        assertSame(mockedReturnModel, model.additionalProperties)
    }

    @Test
    fun `should not apply ignoreAdditionalProperties for schemas explicit additionalProperties`() {
        val schema = obj("additionalProperties" to true)
        val model = CommonModel()
        model.type = "object"
        val interpreter = MockInterpreter()
        val options = InterpreterOptions(ignoreAdditionalProperties = true)
        val mockedReturnModel = CommonModel()
        interpreter.interpretReturn = mockedReturnModel

        interpretAdditionalProperties(schema, model, interpreter, options)

        interpreter.interpretMock.assertJsNthCalledWith(1, true, options)
        assertSame(mockedReturnModel, model.additionalProperties)
    }

    @Test
    fun `should not apply ignoreAdditionalProperties if no other properties defined`() {
        val schema = obj()
        val model = CommonModel()
        model.type = "object"
        val interpreter = MockInterpreter()
        val options = InterpreterOptions(ignoreAdditionalProperties = true)
        val mockedReturnModel = CommonModel()
        interpreter.interpretReturn = mockedReturnModel

        interpretAdditionalProperties(schema, model, interpreter, options)

        interpreter.interpretMock.assertJsNthCalledWith(1, true, options)
        assertSame(mockedReturnModel, model.additionalProperties)
    }
}
