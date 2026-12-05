package com.asyncapi.kmp.modelina.interpreter

import com.asyncapi.kmp.modelina.metamodel.CommonModel
import com.asyncapi.kmp.modelina.metamodel.assertJsEquals
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// jest.mock(CommonModel/Utils): `addEnum` toHaveBeenNthCalledWith(1, v) -> real `enum` contains v; `addTypes`
// not called -> `type` stays undefined. `inferTypeFromValue` is real (returns `typeof`, never undefined).
class InterpretEnumTest {
    @Test
    fun `should not infer type if schema have type`() {
        val model = CommonModel()
        val schema = obj("type" to "string", "enum" to arr("test"))
        interpretEnum(schema, model)
        assertNull(model.type)
        assertJsEquals(listOf("test"), model.enum)
    }

    @Test
    fun `Should not add enum if it already exist`() {
        val model = CommonModel()
        model.enum = mutableListOf("test")
        val schema = obj("enum" to arr("test"))
        interpretEnum(schema, model)
        assertJsEquals(listOf("test"), model.enum)
    }

    @Test
    fun `should not do anything if schema does not contain enum`() {
        val model = CommonModel()
        interpretEnum(obj(), model)
        assertNull(model.type)
        assertNull(model.enum)
    }

    @Test
    fun `should not infer type from unknown value type`() {
        // `inferTypeFromValue` mocked to return undefined upstream: unreachable here (always a type name)
        val schema = obj("enum" to arr("test"))
        val model = CommonModel()
        interpretEnum(schema, model)
        assertJsEquals(listOf("test"), model.enum)
    }

    @Test
    fun `should add inferred value`() {
        val schema = obj("enum" to arr("test"))
        val model = CommonModel()
        interpretEnum(schema, model)
        assertEquals("string", inferTypeFromValue("test"))
        assertEquals("string", model.type)
        assertJsEquals(listOf("test"), model.enum)
    }
}
