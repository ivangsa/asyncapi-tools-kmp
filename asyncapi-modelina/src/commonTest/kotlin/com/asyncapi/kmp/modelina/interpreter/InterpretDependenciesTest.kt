package com.asyncapi.kmp.modelina.interpreter

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/**
 * Port of test/interpreter/unit/InterpretDependencies.spec.ts as behavior specs (D20).
 *
 * Some of these test are purely theoretical and have little if any merit
 * on a JSON Schema which actually makes sense but are used to test the principles.
 */
class InterpretDependenciesTest {
    @Test
    fun `should not do anything if schema does not contain dependencies`() {
        val model = assertNotNull(interpretSchema(obj("type" to "string")))
        assertNull(model.propertyNames)
        assertEquals("string", model.typeValue)
    }

    @Test
    fun `should not do anything with property dependencies`() {
        val model = assertNotNull(interpretSchema(obj("dependencies" to obj("dep1" to arr("dep2")))))
        assertNull(model.typeValue)
        assertNull(model.propertyNames)
    }

    @Test
    fun `should interpret and combine schema dependencies`() {
        val schema = obj(
            "type" to "object",
            "properties" to obj("a" to obj("type" to "string")),
            "dependencies" to obj("a" to obj("properties" to obj("b" to obj("type" to "number")))),
        )
        val model = assertNotNull(interpretSchema(schema))
        assertEquals(listOf("a", "b"), model.propertyNames)
        assertEquals("number", model.property("b")?.typeValue)
    }
}
