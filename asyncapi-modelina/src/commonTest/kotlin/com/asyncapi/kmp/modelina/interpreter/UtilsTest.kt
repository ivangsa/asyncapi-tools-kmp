package com.asyncapi.kmp.modelina.interpreter

import com.asyncapi.kmp.modelina.metamodel.CommonModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class UtilsTest {
    class IsEnum {
        @Test
        fun `should return true if model has enum`() {
            val model = CommonModel()
            model.enum = mutableListOf()
            val isModel = isEnum(model)
            assertEquals(true, isModel)
        }

        @Test
        fun `should return false if model does not have`() {
            val model = CommonModel()
            val isModel = isEnum(model)
            assertEquals(false, isModel)
        }
    }

    class IsModelObject {
        @Test
        fun `should return true if model type is object`() {
            val model = CommonModel()
            model.setType("object")
            val isModel = isModelObject(model)
            assertEquals(true, isModel)
        }

        @Test
        fun `should return true if model type contains object`() {
            val model = CommonModel()
            model.setType(mutableListOf("object", "string"))
            val isModel = isModelObject(model)
            assertEquals(true, isModel)
        }

        @Test
        fun `should return false if contains all types`() {
            val model = CommonModel()
            model.setType(mutableListOf("object", "string", "number", "array", "boolean", "null", "integer"))
            val isModel = isModelObject(model)
            assertEquals(false, isModel)
        }

        @Test
        fun `should return false if type is not defined`() {
            val model = CommonModel()
            val isModel = isModelObject(model)
            assertEquals(false, isModel)
        }
    }

    class InterpretName {
        @Test
        fun `should return undefined if schema is null`() {
            val schema = null
            val interpretedName = interpretName(schema)
            assertNull(interpretedName)
        }

        @Test
        fun `should return undefined if schema is boolean`() {
            val schema = true
            val interpretedName = interpretName(schema)
            assertNull(interpretedName)
        }

        @Test
        fun `should return title as name`() {
            val schema = mapOf("title" to "test")
            val interpretedName = interpretName(schema)
            assertEquals("test", interpretedName)
        }

        @Test
        fun `should return $id as name`() {
            val schema = mapOf("\$id" to "test")
            val interpretedName = interpretName(schema)
            assertEquals("test", interpretedName)
        }

        @Test
        fun `should return x-modelgen-inferred-name as name`() {
            val schema = mapOf("x-modelgen-inferred-name" to "test")
            val interpretedName = interpretName(schema)
            assertEquals("test", interpretedName)
        }
    }

    class InferTypeFromValue {
        @Test
        fun `should infer string`() {
            val value = "string value"
            val inferredType = inferTypeFromValue(value)
            assertEquals("string", inferredType)
        }

        // `should infer integer from bigint value`: not ported, JS BigInt has no map-contract equivalent
        // (JSON numbers are Long/Double = JS number).

        @Test
        fun `should infer null`() {
            val value = null
            val inferredType = inferTypeFromValue(value)
            assertEquals("null", inferredType)
        }

        @Test
        fun `should infer array`() {
            val value = listOf<Any?>()
            val inferredType = inferTypeFromValue(value)
            assertEquals("array", inferredType)
        }
    }
}
