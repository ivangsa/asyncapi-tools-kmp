package com.asyncapi.kmp.modelina.interpreter

import com.asyncapi.kmp.modelina.metamodel.CommonModel
import kotlin.test.Test
import kotlin.test.assertNull
import kotlin.test.assertTrue

class InterpretOneOfWithPropertiesTest {
    @Test
    fun `should not do anything if schema does not contain oneOf and properties`() {
        val model = CommonModel()
        val interpreter = MockInterpreter()

        interpretOneOfWithProperties(obj(), model, interpreter)

        interpreter.interpretMock.assertCalledTimes(0)
        assertNull(model.union) // addItemUnion not.toHaveBeenCalled
        assertTrue(model.props.isEmpty())
    }

    // `should add oneOf items to CommonModel union` (AsyncapiV2Schema): ported with M3.001.
}
