package com.asyncapi.kmp.modelina.interpreter

import com.asyncapi.kmp.modelina.metamodel.CommonModel
import kotlin.test.Test
import kotlin.test.assertNull
import kotlin.test.assertSame

// jest.mock(CommonModel): `model.addAdditionalItems` toHaveBeenNthCalledWith(1, m, schema) -> on a fresh model the
// real method sets `model.additionalItems = m`; not.toHaveBeenCalled -> `additionalItems` stays undefined.
class InterpretAdditionalItemsTest {
    @Test
    fun `should try and interpret additionalItems schema`() {
        val schema = obj("additionalItems" to obj("type" to "string"))
        val model = CommonModel()
        model.type = "array"
        val interpreter = MockInterpreter()
        val mockedReturnModel = CommonModel()
        interpreter.interpretReturn = mockedReturnModel

        interpretAdditionalItems(schema, model, interpreter)

        interpreter.interpretMock.assertJsNthCalledWith(1, obj("type" to "string"), Interpreter.defaultInterpreterOptions)
        assertSame(mockedReturnModel, model.additionalItems)
    }

    @Test
    fun `should ignore model if interpreter cannot interpret additionalItems schema`() {
        val schema = obj()
        val model = CommonModel()
        model.type = "array"
        val interpreter = MockInterpreter()
        interpreter.interpretReturn = null

        interpretAdditionalItems(schema, model, interpreter)

        assertNull(model.additionalItems)
    }

    @Test
    fun `should be able to define additionalItems as false`() {
        val schema = obj("additionalItems" to false)
        val model = CommonModel()
        model.type = "array"
        val interpreter = MockInterpreter()
        interpreter.interpretReturn = null

        interpretAdditionalItems(schema, model, interpreter)

        interpreter.interpretMock.assertJsNthCalledWith(1, false, Interpreter.defaultInterpreterOptions)
        assertNull(model.additionalItems)
    }

    @Test
    fun `should only work if model is array type`() {
        val schema = obj()
        val model = CommonModel()
        model.type = "string"
        val interpreter = MockInterpreter()
        val mockedReturnModel = CommonModel()
        interpreter.interpretReturn = mockedReturnModel

        interpretAdditionalItems(schema, model, interpreter)

        interpreter.interpretMock.assertCalledTimes(0)
        assertNull(model.additionalItems)
    }

    @Test
    fun `should default to true`() {
        val schema = obj()
        val model = CommonModel()
        model.type = "array"
        val interpreter = MockInterpreter()
        val mockedReturnModel = CommonModel()
        interpreter.interpretReturn = mockedReturnModel

        interpretAdditionalItems(schema, model, interpreter)

        interpreter.interpretMock.assertJsNthCalledWith(1, true, Interpreter.defaultInterpreterOptions)
        assertSame(mockedReturnModel, model.additionalItems)
    }

    @Test
    fun `should apply ignoreAdditionalItems for schemas with items`() {
        val schema = obj("items" to obj("type" to "string"))
        val model = CommonModel()
        model.type = "array"
        val interpreter = MockInterpreter()
        val mockedReturnModel = CommonModel()
        val options = InterpreterOptions(ignoreAdditionalItems = true)
        interpreter.interpretReturn = mockedReturnModel

        interpretAdditionalItems(schema, model, interpreter, options)

        interpreter.interpretMock.assertJsNthCalledWith(1, false, options)
        assertSame(mockedReturnModel, model.additionalItems)
    }

    @Test
    fun `should not apply ignoreAdditionalItems for schemas without items`() {
        val schema = obj()
        val model = CommonModel()
        model.type = "array"
        val interpreter = MockInterpreter()
        val mockedReturnModel = CommonModel()
        val options = InterpreterOptions(ignoreAdditionalItems = true)
        interpreter.interpretReturn = mockedReturnModel

        interpretAdditionalItems(schema, model, interpreter, options)

        interpreter.interpretMock.assertJsNthCalledWith(1, true, options)
        assertSame(mockedReturnModel, model.additionalItems)
    }

    @Test
    fun `should not apply ignoreAdditionalItems for schemas with explicit additionalItems`() {
        val schema = obj("additionalItems" to true)
        val model = CommonModel()
        model.type = "array"
        val interpreter = MockInterpreter()
        val mockedReturnModel = CommonModel()
        val options = InterpreterOptions(ignoreAdditionalItems = true)
        interpreter.interpretReturn = mockedReturnModel

        interpretAdditionalItems(schema, model, interpreter, options)

        interpreter.interpretMock.assertJsNthCalledWith(1, true, options)
        assertSame(mockedReturnModel, model.additionalItems)
    }
}
