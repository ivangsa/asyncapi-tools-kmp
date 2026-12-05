package com.asyncapi.kmp.modelina.interpreter

import com.asyncapi.kmp.modelina.metamodel.CommonModel
import com.asyncapi.kmp.modelina.metamodel.Draft7Schema
import com.asyncapi.kmp.modelina.metamodel.assertJsEquals
import com.asyncapi.kmp.modelina.metamodel.assertJsMatchObject
import com.asyncapi.kmp.modelina.metamodel.defaultMergingOptions
import com.asyncapi.kmp.modelina.testing.MockFn
import com.asyncapi.kmp.modelina.util.IdentityMap
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/**
 * `jest.mock` of Utils, InterpretProperties, InterpretConst, InterpretEnum, InterpretAllOf, InterpretItems,
 * InterpretAdditionalProperties, InterpretNot, InterpretDependencies, InterpretAdditionalItems,
 * InterpretThenElse and `CommonModel.mergeCommonModels = jest.fn()`: recording no-ops injected through
 * [InterpreterFunctions] (not mocked upstream: patternProperties, oneOf*, anyOf).
 */
private class Mocks {
    val interpretName = MockFn()
    val interpretProperties = MockFn()
    val interpretConst = MockFn()
    val interpretEnum = MockFn()
    val interpretAllOf = MockFn()
    val interpretItems = MockFn()
    val interpretAdditionalProperties = MockFn()
    val interpretNot = MockFn()
    val interpretDependencies = MockFn()
    val interpretAdditionalItems = MockFn()
    val interpretThenElse = MockFn()
    val mergeCommonModels = MockFn()

    val functions = InterpreterFunctions(
        interpretName = { s -> interpretName.record(s); null },
        interpretProperties = { s, m, i, o -> interpretProperties.record(s, m, i, o) },
        interpretConst = { s, m, o -> interpretConst.record(s, m, o) },
        interpretEnum = { s, m -> interpretEnum.record(s, m) },
        interpretAllOf = { s, m, i, o -> interpretAllOf.record(s, m, i, o) },
        interpretItems = { s, m, i, o -> interpretItems.record(s, m, i, o) },
        interpretAdditionalProperties = { s, m, i, o -> interpretAdditionalProperties.record(s, m, i, o) },
        interpretNot = { s, m, i, o -> interpretNot.record(s, m, i, o) },
        interpretDependencies = { s, m, i, o -> interpretDependencies.record(s, m, i, o) },
        interpretAdditionalItems = { s, m, i, o -> interpretAdditionalItems.record(s, m, i, o) },
        interpretThenElse = { s, m, i, o -> interpretThenElse.record(s, m, i, o) },
        mergeCommonModels = { to, from, input, iterated, options ->
            mergeCommonModels.record(to, from, input, iterated, options)
            to ?: from
        },
    )

    fun interpreter() = Interpreter(functions)
}

/** `toHaveBeenNthCalledWith(1, schema, expect.anything(), interpreter|expect.anything(), options)`. */
private fun MockFn.assertKeywordCall(schema: Any?, interpreter: Interpreter?, options: InterpreterOptions?) {
    assertTrue(calls.isNotEmpty(), "not called")
    val args = calls[0]
    assertSame(schema, args[0])
    assertNotNull(args[1])
    if (interpreter != null) assertSame(interpreter, args[2]) else assertNotNull(args[2])
    if (options != null) assertEquals(options, args[3])
}

/**
 * Some of these test are purely theoretical and have little if any merit
 * on a JSON Schema which actually makes sense but are used to test the principles.
 */
class InterpreterTest {
    private val mocks = Mocks()

    @Test
    fun `should return empty model if false schema`() {
        val schema = false
        val interpreter = mocks.interpreter()
        val model = interpreter.interpret(schema)
        assertNull(model)
    }

    @Test
    fun `should inherit types from schema`() {
        val schema = obj("type" to arr("string", "number"))
        val interpreter = mocks.interpreter()
        val model = interpreter.interpret(schema)
        assertNotNull(model)
        assertJsEquals(listOf("string", "number"), model.type)
    }

    @Test
    fun `should inherit type from schema`() {
        val schema = obj("type" to "string", "format" to "date-time")
        val interpreter = mocks.interpreter()
        val model = interpreter.interpret(schema)
        assertNotNull(model)
        assertEquals("string", model.type)
        assertEquals("date-time", model.format)
    }

    @Test
    fun `should return model with all types if true schema`() {
        val schema = true
        val interpreter = mocks.interpreter()
        val model = interpreter.interpret(schema)
        assertNotNull(model)
        assertJsEquals(listOf("object", "string", "number", "array", "boolean", "null", "integer"), model.type)
    }

    @Test
    fun `should set id of model if enum`() {
        val schema = obj("enum" to arr("value"))
        val interpreter = mocks.interpreter()
        // (isEnum mocked to return true: not called by the Interpreter)
        val model = interpreter.interpret(schema)
        assertNotNull(model)
        mocks.interpretName.assertNthCalledWith(1, schema)
        assertEquals("anonymSchema1", model.`$id`)
    }

    @Test
    fun `should set id of model if object`() {
        val schema = obj("type" to "object")
        val interpreter = mocks.interpreter()
        val model = interpreter.interpret(schema)
        assertNotNull(model)
        mocks.interpretName.assertNthCalledWith(1, schema)
        assertEquals("anonymSchema1", model.`$id`)
    }

    @Test
    fun `should set custom id of model if object`() {
        val schema = obj("\$id" to "test")
        val interpreter = mocks.interpreter()
        val model = interpreter.interpret(schema)
        assertNotNull(model)
        mocks.interpretName.assertNthCalledWith(1, schema)
    }

    @Test
    fun `should set required list of properties`() {
        val schema = obj("required" to arr("test"))
        val interpreter = mocks.interpreter()
        val model = interpreter.interpret(schema)
        assertNotNull(model)
        assertJsEquals(schema["required"], model.required)
    }

    @Test
    fun `should support recursive schemas`() {
        val schema1 = Draft7Schema()
        val schema2 = obj("anyOf" to arr(schema1))
        schema1.anyOf = mutableListOf(schema2)
        val interpreter = mocks.interpreter()
        val model = interpreter.interpret(schema1)
        assertNotNull(model)
        assertJsMatchObject(obj("originalInput" to schema1, "\$id" to "anonymSchema2"), model)
    }

    class combineSchemas {
        private val mocks = Mocks()

        @Test
        fun `should combine single schema with model`() {
            val schema = obj("required" to arr("test"))
            val interpreter = mocks.interpreter()
            val model = CommonModel()
            val expectedSimplifiedModel = CommonModel()
            expectedSimplifiedModel.`$id` = "anonymSchema1"
            expectedSimplifiedModel.required = mutableListOf("test")
            expectedSimplifiedModel.originalInput = schema
            interpreter.interpretAndCombineSchema(schema, model, schema)
            // toHaveBeenNthCalledWith(1, model, expectedSimplifiedModel, schema, new Map(), defaultMergingOptions)
            val args = mocks.mergeCommonModels.calls[0]
            assertSame(model, args[0])
            assertJsEquals(expectedSimplifiedModel, args[1])
            assertSame(schema, args[2])
            assertTrue((args[3] as IdentityMap<*, *>).isEmpty())
            assertEquals(defaultMergingOptions, args[4])
        }
    }

    @Test
    fun `should always try to interpret properties`() {
        val schema = obj()
        val interpreter = mocks.interpreter()
        interpreter.interpret(schema)
        mocks.interpretProperties.assertKeywordCall(schema, interpreter, Interpreter.defaultInterpreterOptions)
    }

    @Test
    fun `should always try to interpret const`() {
        val schema = obj()
        val interpreter = mocks.interpreter()
        interpreter.interpret(schema)
        val args = mocks.interpretConst.calls[0]
        assertSame(schema, args[0])
        assertNotNull(args[1])
        assertNotNull(args[2])
    }

    @Test
    fun `should always try to interpret enum`() {
        val schema = obj()
        val interpreter = mocks.interpreter()
        interpreter.interpret(schema)
        val args = mocks.interpretEnum.calls[0]
        assertSame(schema, args[0])
        assertNotNull(args[1])
    }

    @Test
    fun `should always try to interpret allOf`() {
        val schema = obj()
        val interpreter = mocks.interpreter()
        interpreter.interpret(schema)
        mocks.interpretAllOf.assertKeywordCall(schema, null, Interpreter.defaultInterpreterOptions)
    }

    @Test
    fun `should always try to interpret items`() {
        val schema = obj()
        val interpreter = mocks.interpreter()
        interpreter.interpret(schema)
        mocks.interpretItems.assertKeywordCall(schema, interpreter, Interpreter.defaultInterpreterOptions)
    }

    @Test
    fun `should always try to interpret additionalProperties`() {
        val schema = obj()
        val interpreter = mocks.interpreter()
        interpreter.interpret(schema)
        mocks.interpretAdditionalProperties.assertKeywordCall(schema, interpreter, Interpreter.defaultInterpreterOptions)
    }

    @Test
    fun `should always try to interpret not`() {
        val schema = obj()
        val interpreter = mocks.interpreter()
        interpreter.interpret(schema)
        mocks.interpretNot.assertKeywordCall(schema, interpreter, Interpreter.defaultInterpreterOptions)
    }

    @Test
    fun `should always try to interpret dependencies`() {
        val schema = obj()
        val interpreter = mocks.interpreter()
        interpreter.interpret(schema)
        mocks.interpretDependencies.assertKeywordCall(schema, null, Interpreter.defaultInterpreterOptions)
    }

    @Test
    fun `should always try to interpret if then else`() {
        val schema = obj()
        val interpreter = mocks.interpreter()
        interpreter.interpret(schema)
        mocks.interpretThenElse.assertKeywordCall(schema, null, Interpreter.defaultInterpreterOptions)
    }

    @Test
    fun `should always try to interpret additionalItems`() {
        val schema = obj()
        val interpreter = mocks.interpreter()
        interpreter.interpret(schema)
        mocks.interpretAdditionalItems.assertKeywordCall(schema, null, Interpreter.defaultInterpreterOptions)
    }

    @Test
    fun `should support primitive roots`() {
        val schema = obj("type" to "string")
        val interpreter = mocks.interpreter()
        val actualModel = interpreter.interpret(schema)
        assertNotNull(actualModel)
        assertJsEquals(
            obj("originalInput" to obj("type" to "string"), "\$id" to "anonymSchema1", "type" to "string"),
            actualModel,
        )
    }

    // describe('discriminatorProperty') (AsyncapiV2Schema, SwaggerV2Schema, OpenapiV3Schema): ported with M3.001-M3.003.

    @Test
    fun `should not use cache if disableCache is set`() {
        val schema = obj("type" to "object")
        val interpreter = mocks.interpreter()
        val model1 = interpreter.interpret(schema, InterpreterOptions(disableCache = false))
        assertNotNull(model1)
        val model2 = interpreter.interpret(schema, InterpreterOptions(disableCache = true))
        assertNotNull(model2)
        assertNotSame(model1, model2)
    }

    // describe('nullable') (OpenapiV3Schema): ported with M3.002.
}
