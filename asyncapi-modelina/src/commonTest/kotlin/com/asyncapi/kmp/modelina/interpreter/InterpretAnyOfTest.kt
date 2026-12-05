package com.asyncapi.kmp.modelina.interpreter

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

// Port of test/interpreter/unit/InterpretAnyOf.spec.ts as behavior specs (D20).
class InterpretAnyOfTest {
    @Test
    fun `should not do anything if schema does not contain anyOf`() {
        val model = assertNotNull(interpretSchema(obj("type" to "string")))
        assertNull(model.unionModels)
    }

    @Test
    fun `should add anyOf items to CommonModel union`() {
        val model = assertNotNull(interpretSchema(obj("anyOf" to arr(obj("type" to "string"), false, obj("type" to "number")))))
        assertEquals(listOf<Any?>("string", "number"), model.unionModels?.map { it.typeValue })
        assertNull(model.typeValue)
    }
}
