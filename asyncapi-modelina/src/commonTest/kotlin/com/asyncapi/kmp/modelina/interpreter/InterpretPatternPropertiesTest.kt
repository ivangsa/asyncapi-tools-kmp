package com.asyncapi.kmp.modelina.interpreter

import com.asyncapi.kmp.modelina.metamodel.CommonModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

// jest.mock(CommonModel): `addPatternProperty` calls -> real `patternProperties` of a fresh model.
class InterpretPatternPropertiesTest {
    @Test
    fun `should not do anything if schema does not contain patternProperties`() {
        val model = CommonModel()
        val interpreter = MockInterpreter()
        interpreter.interpretReturn = CommonModel()

        interpretPatternProperties(obj(), model, interpreter)

        assertNull(model.patternProperties)
    }

    @Test
    fun `should not do anything if schema is boolean`() {
        val model = CommonModel()
        val interpreter = MockInterpreter()
        interpreter.interpretReturn = CommonModel()

        interpretPatternProperties(true, model, interpreter)

        assertNull(model.patternProperties)
    }

    @Test
    fun `should ignore model if interpreter cannot interpret patternProperties schema`() {
        val schema = obj("patternProperties" to obj("pattern" to obj("type" to "string")))
        val model = CommonModel()
        model.type = "object"
        val interpreter = MockInterpreter()
        interpreter.interpretReturn = null

        interpretPatternProperties(schema, model, interpreter)

        assertNull(model.patternProperties)
    }

    @Test
    fun `should use as is`() {
        val schema = obj("patternProperties" to obj("pattern" to obj("type" to "string")))
        val model = CommonModel()
        val interpreter = MockInterpreter()
        val mockedReturnModel = CommonModel()
        interpreter.interpretReturn = mockedReturnModel

        interpretPatternProperties(schema, model, interpreter)

        interpreter.interpretMock.assertJsNthCalledWith(1, obj("type" to "string"), Interpreter.defaultInterpreterOptions)
        assertEquals(listOf("pattern"), model.patternProperties?.keys?.toList())
        assertSame(mockedReturnModel, model.patternProperties!!["pattern"])
    }
}
