package com.asyncapi.kmp.modelina.interpreter

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

// Port of test/interpreter/unit/interpretOneOfWithProperties.spec.ts as behavior specs (D20).
class InterpretOneOfWithPropertiesTest {
    @Test
    fun `should not do anything if schema does not contain oneOf and properties`() {
        assertNull(interpretSchema(obj("properties" to obj("a" to obj("type" to "string"))))?.unionModels)
        assertNull(interpretSchema(obj("type" to "object"))?.unionModels)
    }

    @Test
    fun `should add oneOf items to CommonModel union`() {
        val schema = obj(
            "title" to "Animal", "type" to "object", "discriminator" to "animalType",
            "properties" to animalProperties(), "oneOf" to animalOneOf(),
        )
        val model = assertNotNull(interpretSchema(schema, dialect = SchemaDialect.ASYNCAPI))

        assertNull(model.typeValue)
        assertEquals(2, model.unionModels?.size)
        assertEquals("animalType", model.discriminatorName)

        val cat = assertNotNull(model.unionModels?.find { it.id == "Cat" })
        assertEquals("Animal Type", cat.property("animalType")?.id)
        assertEquals(listOf<Any?>("Cat"), cat.property("animalType")?.enumValues)
        assertTrue(cat.propertyNames!!.containsAll(listOf("age", "huntingSkill")))
        assertFalse("breed" in cat.propertyNames!!)
    }

    @Test
    fun `should add oneOf items to CommonModel union (JSON Schema, no discriminator)`() {
        val schema = obj("title" to "Animal", "type" to "object", "properties" to animalProperties(), "oneOf" to animalOneOf())
        val model = assertNotNull(interpretSchema(schema))

        assertNull(model.typeValue)
        assertNull(model.propertyNames)
        assertEquals(2, model.unionModels?.size)
        assertNull(model.discriminatorName)

        val cat = assertNotNull(model.unionModels?.find { it.id == "Cat" })
        assertEquals("Animal Type", cat.property("animalType")?.id)
        assertEquals("Cat", cat.property("animalType")?.constValue)
        assertTrue(cat.propertyNames!!.containsAll(listOf("age", "huntingSkill")))
        assertFalse("breed" in cat.propertyNames!!)

        val dog = assertNotNull(model.unionModels?.find { it.id == "Dog" })
        assertEquals("Dog", dog.property("animalType")?.constValue)
        assertTrue(dog.propertyNames!!.containsAll(listOf("age", "breed")))
        assertFalse("huntingSkill" in dog.propertyNames!!)
    }
}
