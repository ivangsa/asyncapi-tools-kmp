package com.asyncapi.kmp.modelina.interpreter

import com.asyncapi.kmp.modelina.metamodel.CommonModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

// jest.mock(CommonModel): `JSON.stringify(model) === JSON.stringify(new CommonModel())` -> no own props;
// mocked `addItemUnion` call count -> size of the real `union`.
class InterpretOneOfTest {
    @Test
    fun `should not do anything if schema does not contain oneOf`() {
        val model = CommonModel()
        val interpreter = MockInterpreter()
        interpreter.interpretReturn = CommonModel()

        interpretOneOf(obj(), model, interpreter)

        interpreter.interpretMock.assertCalledTimes(0)
        assertNull(model.union)
        assertTrue(model.props.isEmpty())
    }

    @Test
    fun `should add oneOf items to CommonModel union`() {
        val model = CommonModel()
        val schema = obj("oneOf" to arr(obj(), obj()))
        val interpreter = MockInterpreter()
        interpreter.interpretReturn = CommonModel()

        interpretOneOf(schema, model, interpreter, InterpreterOptions(allowInheritance = false))

        val oneOf = schema["oneOf"] as List<*>
        interpreter.interpretMock.assertJsNthCalledWith(1, oneOf[0], InterpreterOptions(allowInheritance = false))
        interpreter.interpretMock.assertJsNthCalledWith(2, oneOf[1], InterpreterOptions(allowInheritance = false))
        assertEquals(2, model.union?.size)
        // (upstream also asserts an empty JSON model: `addItemUnion` is a jest.fn there)
        assertEquals(listOf("union"), model.props.keys.toList())
    }

    // describe('discriminator') (AsyncapiV2Schema): ported with M3.001.
}
