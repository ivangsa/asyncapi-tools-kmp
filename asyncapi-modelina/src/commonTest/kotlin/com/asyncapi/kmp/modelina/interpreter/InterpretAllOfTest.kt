package com.asyncapi.kmp.modelina.interpreter

import com.asyncapi.kmp.modelina.metamodel.CommonModel
import kotlin.test.Test
import kotlin.test.assertSame
import kotlin.test.assertTrue

private val interpreterOptionsAllowInheritance = InterpreterOptions(allowInheritance = true)

/**
 * Some of these test are purely theoretical and have little if any merit
 * on a JSON Schema which actually makes sense but are used to test the principles.
 *
 * jest.mock(CommonModel/Utils): `JSON.stringify(model) === JSON.stringify(new CommonModel())` -> no own props;
 * `isModelObject` mocked true -> interpreted model typed `object`.
 */
class InterpretAllOfTest {
    @Test
    fun `should not do anything if schema does not contain allOf`() {
        val model = CommonModel()
        val interpreter = MockInterpreter()
        interpreter.interpretReturn = CommonModel()

        interpretAllOf(obj(), model, interpreter)

        interpreter.interpretAndCombineSchemaMock.assertCalledTimes(0)
        assertTrue(model.props.isEmpty())
    }

    @Test
    fun `should combine schemas if inheritance is disabled`() {
        val model = CommonModel()
        val schema = obj("allOf" to arr(obj()))
        val interpreter = MockInterpreter()
        interpreter.interpretReturn = CommonModel()

        interpretAllOf(schema, model, interpreter, InterpreterOptions(allowInheritance = false))

        interpreter.interpretMock.assertJsNthCalledWith(1, obj(), InterpreterOptions(allowInheritance = false))
        interpreter.interpretAndCombineSchemaMock.assertJsNthCalledWith(
            1,
            (schema["allOf"] as List<*>)[0],
            model,
            schema,
            InterpreterOptions(allowInheritance = false),
        )
        assertTrue(model.props.isEmpty())
    }

    @Test
    fun `should ignore model if interpreter cannot interpret schema`() {
        val model = CommonModel()
        val schema = obj("allOf" to arr(obj()))
        val interpreter = MockInterpreter()
        interpreter.interpretReturn = null

        interpretAllOf(schema, model, interpreter, interpreterOptionsAllowInheritance)

        interpreter.interpretAndCombineSchemaMock.assertCalledTimes(0)
        assertTrue(model.props.isEmpty())
    }

    @Test
    fun `should handle empty allOf array`() {
        val model = CommonModel()
        val schema = obj("allOf" to arr())
        val interpreter = MockInterpreter()
        interpreter.interpretReturn = CommonModel()

        interpretAllOf(schema, model, interpreter, interpreterOptionsAllowInheritance)

        interpreter.interpretAndCombineSchemaMock.assertCalledTimes(0)
        assertTrue(model.props.isEmpty())
    }

    @Test
    fun `should extend model`() {
        val model = CommonModel()
        val schema = obj("allOf" to arr(obj("type" to "object", "\$id" to "test")))
        val interpreter = MockInterpreter()
        val interpretedModel = CommonModel()
        interpretedModel.`$id` = "test"
        interpretedModel.type = "object" // `isModelObject` mocked to return true
        interpreter.interpretReturn = interpretedModel

        interpretAllOf(schema, model, interpreter, interpreterOptionsAllowInheritance)

        // isModelObject toHaveBeenCalled + addExtendedModel toHaveBeenCalledWith(interpretedModel)
        assertSame(interpretedModel, model.extend?.single())
    }

    // `should set discriminator` (AsyncapiV2Schema): ported with M3.001.
}
