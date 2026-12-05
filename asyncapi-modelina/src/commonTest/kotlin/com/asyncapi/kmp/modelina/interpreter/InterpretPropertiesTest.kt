package com.asyncapi.kmp.modelina.interpreter

import com.asyncapi.kmp.modelina.metamodel.CommonModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/**
 * Some of these test are purely theoretical and have little if any merit
 * on a JSON Schema which actually makes sense but are used to test the principles.
 *
 * jest.mock(CommonModel): `addTypes`/`addProperty` calls -> real `type`/`properties` of a fresh model.
 */
class InterpretPropertiesTest {
    @Test
    fun `should not do anything if schema does not contain properties`() {
        val schema = obj()
        val model = CommonModel()
        val interpreter = MockInterpreter()
        interpreter.interpretReturn = CommonModel()

        interpretProperties(schema, model, interpreter)

        assertTrue(model.props.isEmpty())
    }

    @Test
    fun `should ignore model if interpreter cannot interpret property schema`() {
        val schema = obj("properties" to obj("property1" to obj("type" to "string")))
        val model = CommonModel()
        val interpreter = MockInterpreter()
        interpreter.interpretReturn = null

        interpretProperties(schema, model, interpreter)

        assertNull(model.properties)
    }

    @Test
    fun `should infer type of model`() {
        val schema = obj("properties" to obj("property1" to obj("type" to "string")))
        val model = CommonModel()
        val interpreter = MockInterpreter()
        interpreter.interpretReturn = CommonModel()

        interpretProperties(schema, model, interpreter)

        assertEquals("object", model.type)
    }

    @Test
    fun `should go trough properties and add it to model`() {
        val schema = obj("properties" to obj("property1" to obj("type" to "string")))
        val model = CommonModel()
        val interpreter = MockInterpreter()
        val mockedReturnModel = CommonModel()
        interpreter.interpretReturn = mockedReturnModel

        interpretProperties(schema, model, interpreter)

        interpreter.interpretMock.assertJsNthCalledWith(1, obj("type" to "string"), Interpreter.defaultInterpreterOptions)
        assertEquals(listOf("property1"), model.properties?.keys?.toList())
        assertSame(mockedReturnModel, model.properties!!["property1"])
    }

    // `should set discriminator when discriminator is set in interpreterOptions` (AsyncapiV2Schema): ported with M3.001.
}
