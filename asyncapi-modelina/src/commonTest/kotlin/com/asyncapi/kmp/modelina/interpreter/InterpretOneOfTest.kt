package com.asyncapi.kmp.modelina.interpreter

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

// Port of test/interpreter/unit/InterpretOneOf.spec.ts as behavior specs (D20).
class InterpretOneOfTest {
    @Test
    fun `should not do anything if schema does not contain oneOf`() {
        val model = assertNotNull(interpretSchema(obj("type" to "string")))
        assertNull(model.unionModels)
    }

    @Test
    fun `should add oneOf items to CommonModel union`() {
        val model = assertNotNull(interpretSchema(obj("oneOf" to arr(obj("type" to "string"), false, obj("type" to "number")))))
        assertEquals(listOf<Any?>("string", "number"), model.unionModels?.map { it.typeValue })
        assertNull(model.discriminatorName)
    }

    // describe('discriminator') (AsyncapiV2Schema): ported with M3.001.
}
