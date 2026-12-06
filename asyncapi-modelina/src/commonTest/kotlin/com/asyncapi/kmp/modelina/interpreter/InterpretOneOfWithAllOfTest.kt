package com.asyncapi.kmp.modelina.interpreter

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

// Port of test/interpreter/unit/InterpretOneOfWithAllOf.spec.ts as behavior specs (D20).
class InterpretOneOfWithAllOfTest {
    @Test
    fun `should not do anything if schema does not contain oneOf and allOf`() {
        assertNull(interpretSchema(obj("allOf" to arr(obj("type" to "object"))))?.unionModels)
        assertNull(interpretSchema(obj("type" to "object"))?.unionModels)
    }

    @Test
    fun `should not do anything if inheritance is enabled`() {
        assertNull(interpretSchema(animalSchemaWithAllOf(), allowInheritance = true)?.unionModels)
    }

    @Test
    fun `should add oneOf items to CommonModel union`() {
        val schema = obj(
            "allOf" to arr(obj("title" to "Animal", "type" to "object", "discriminator" to "animalType", "properties" to animalProperties())),
            "oneOf" to animalOneOf(),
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

        val dog = assertNotNull(model.unionModels?.find { it.id == "Dog" })
        assertEquals("Animal Type", dog.property("animalType")?.id)
        // shared allOf property model: enum values accumulate (as upstream)
        assertEquals(listOf<Any?>("Cat", "Dog"), dog.property("animalType")?.enumValues)
        assertTrue(dog.propertyNames!!.containsAll(listOf("age", "breed")))
        assertFalse("huntingSkill" in dog.propertyNames!!)
    }

    @Test
    fun `should add oneOf items to CommonModel union (JSON Schema, no discriminator)`() {
        val model = assertNotNull(interpretSchema(animalSchemaWithAllOf()))

        assertNull(model.typeValue)
        assertEquals(2, model.unionModels?.size)
        assertNull(model.discriminatorName)

        val cat = assertNotNull(model.unionModels?.find { it.id == "Cat" })
        assertEquals("Animal Type", cat.property("animalType")?.id)
        assertEquals("Cat", cat.property("animalType")?.constValue)
        assertTrue(cat.propertyNames!!.containsAll(listOf("age", "huntingSkill")))
        assertFalse("breed" in cat.propertyNames!!)

        val dog = assertNotNull(model.unionModels?.find { it.id == "Dog" })
        assertEquals("Animal Type", dog.property("animalType")?.id)
        assertEquals("Dog", dog.property("animalType")?.constValue)
        assertTrue(dog.propertyNames!!.containsAll(listOf("age", "breed")))
        assertFalse("huntingSkill" in dog.propertyNames!!)
    }
}

internal fun animalProperties() = obj(
    "animalType" to obj("title" to "Animal Type", "type" to "string"),
    "age" to obj("type" to "integer", "min" to 0L),
)

internal fun animalOneOf() = arr(
    obj(
        "title" to "Cat",
        "type" to "object",
        "properties" to obj(
            "animalType" to obj("const" to "Cat"),
            "huntingSkill" to obj("title" to "Hunting Skill", "type" to "string", "enum" to arr("clueless", "lazy")),
        ),
    ),
    obj(
        "title" to "Dog",
        "type" to "object",
        "additionalProperties" to false,
        "properties" to obj(
            "animalType" to obj("const" to "Dog"),
            "breed" to obj("title" to "Dog Breed", "type" to "string", "enum" to arr("bulldog", "bichons frise")),
        ),
    ),
)

private fun animalSchemaWithAllOf() = obj(
    "allOf" to arr(obj("title" to "Animal", "type" to "object", "properties" to animalProperties())),
    "oneOf" to animalOneOf(),
)
