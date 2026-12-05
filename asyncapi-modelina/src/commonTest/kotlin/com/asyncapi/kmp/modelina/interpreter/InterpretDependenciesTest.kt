package com.asyncapi.kmp.modelina.interpreter

import com.asyncapi.kmp.modelina.metamodel.CommonModel
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Some of these test are purely theoretical and have little if any merit
 * on a JSON Schema which actually makes sense but are used to test the principles.
 */
class InterpretDependenciesTest {
    @Test
    fun `should not do anything if schema does not contain dependencies`() {
        val model = CommonModel()
        val interpreter = MockInterpreter()

        interpretDependencies(obj(), model, interpreter)

        interpreter.interpretAndCombineSchemaMock.assertCalledTimes(0)
        assertTrue(model.props.isEmpty())
    }

    @Test
    fun `should not do anything with property dependencies`() {
        val model = CommonModel()
        val interpreter = MockInterpreter()
        val schema = obj("dependencies" to obj("dep1" to arr("dep2")))

        interpretDependencies(schema, model, interpreter)

        interpreter.interpretAndCombineSchemaMock.assertCalledTimes(0)
        assertTrue(model.props.isEmpty())
    }

    @Test
    fun `should interpret and combine schema dependencies`() {
        val model = CommonModel()
        val schema = obj("dependencies" to obj("dep1" to obj()))
        val interpreter = MockInterpreter()

        interpretDependencies(schema, model, interpreter)

        interpreter.interpretAndCombineSchemaMock.assertJsNthCalledWith(
            1,
            (schema["dependencies"] as Map<*, *>)["dep1"],
            model,
            schema,
            Interpreter.defaultInterpreterOptions,
        )
    }
}
