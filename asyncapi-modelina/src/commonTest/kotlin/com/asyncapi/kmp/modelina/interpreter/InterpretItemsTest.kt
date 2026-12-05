package com.asyncapi.kmp.modelina.interpreter

import com.asyncapi.kmp.modelina.metamodel.CommonModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

// jest.mock(CommonModel): `addItem`/`addItemTuple` calls -> real `items` of a fresh model; `addTypes('array')`
// call -> real `type`.
class InterpretItemsTest {
    @Test
    fun `should not do anything if schema does not contain items`() {
        val schema = obj()
        val model = CommonModel()
        val interpreter = MockInterpreter()
        interpreter.interpretReturn = CommonModel()

        interpretItems(schema, model, interpreter)

        assertNull(model.type)
        assertNull(model.items)
    }

    @Test
    fun `should ignore model if interpreter cannot interpret item schema`() {
        val schema = obj("items" to obj("type" to "string"))
        val model = CommonModel()
        val interpreter = MockInterpreter()
        interpreter.interpretReturn = null

        interpretItems(schema, model, interpreter)

        // upstream `type` toBeUndefined only because `addTypes` is mocked; real addTypes('array') ran
        assertEquals("array", model.type)
        assertNull(model.items)
    }

    class `single item schemas` {
        @Test
        fun `should set items`() {
            val schema = obj("items" to obj("type" to "string"))
            val model = CommonModel()
            val interpreter = MockInterpreter()
            val mockedReturnModel = CommonModel()
            interpreter.interpretReturn = mockedReturnModel

            interpretItems(schema, model, interpreter)

            interpreter.interpretMock.assertJsNthCalledWith(1, obj("type" to "string"), Interpreter.defaultInterpreterOptions)
            assertSame(mockedReturnModel, model.items)
        }

        @Test
        fun `should infer type of model`() {
            val schema = obj("items" to obj("type" to "string"))
            val model = CommonModel()
            val interpreter = MockInterpreter()
            interpreter.interpretReturn = CommonModel()

            interpretItems(schema, model, interpreter)

            assertEquals("array", model.type)
        }
    }

    class `multiple item schemas` {
        @Test
        fun `should set items`() {
            val schema = obj("items" to arr(obj("type" to "string"), obj("type" to "number")))
            val model = CommonModel()
            val interpreter = MockInterpreter()
            val mockedReturnModel = CommonModel()
            interpreter.interpretReturn = mockedReturnModel

            interpretItems(schema, model, interpreter)

            interpreter.interpretMock.assertJsNthCalledWith(1, obj("type" to "string"), Interpreter.defaultInterpreterOptions)
            interpreter.interpretMock.assertJsNthCalledWith(2, obj("type" to "number"), Interpreter.defaultInterpreterOptions)
            // addItemTuple(m, schema, 0), addItemTuple(m, schema, 1)
            val items = model.items as List<*>
            assertEquals(2, items.size)
            assertSame(mockedReturnModel, items[0])
            assertSame(mockedReturnModel, items[1])
        }

        @Test
        fun `should infer type of model`() {
            val schema = obj("items" to arr(obj("type" to "string"), obj("type" to "number")))
            val model = CommonModel()
            val interpreter = MockInterpreter()
            interpreter.interpretReturn = CommonModel()

            interpretItems(schema, model, interpreter)

            assertEquals("array", model.type)
        }
    }
}
