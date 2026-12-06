package com.asyncapi.kmp.modelina.input

import com.asyncapi.kmp.modelina.metamodel.AnyModel
import com.asyncapi.kmp.modelina.metamodel.ArrayModel
import com.asyncapi.kmp.modelina.metamodel.EnumModel
import com.asyncapi.kmp.modelina.metamodel.FloatModel
import com.asyncapi.kmp.modelina.metamodel.IntegerModel
import com.asyncapi.kmp.modelina.metamodel.ObjectModel
import com.asyncapi.kmp.modelina.metamodel.ProcessorOptions
import com.asyncapi.kmp.modelina.metamodel.StringModel
import com.asyncapi.kmp.modelina.testing.MockLogger
import com.asyncapi.kmp.modelina.testing.TestPaths
import com.asyncapi.kmp.modelina.testing.readJsonFile
import com.asyncapi.kmp.modelina.testing.toPlain
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertSame
import kotlin.test.assertTrue

// Upstream: test/processors/AvroSchemaInputProcessor.spec.ts
// `should process Avro Schema`: internal-structure snapshot (D20) -> assertions on the models it shows.
class AvroSchemaInputProcessorTest {
    private val processor = AvroSchemaInputProcessor()
    private val avro = ProcessorOptions(avro = true)
    private fun basicDoc(): Any? = readJsonFile("${TestPaths.UPSTREAM_TEST}/processors/AvroSchemaInputProcessor/basic.json").toPlain()

    // shouldProcess()

    @Test
    fun `should fail correctly for empty string input`() {
        assertFalse(processor.shouldProcess(""))
    }

    @Test
    fun `should fail correctly for empty object input`() {
        assertFalse(processor.shouldProcess(emptyMap<String, Any?>()))
    }

    @Test
    fun `should fail correctly for empty array input`() {
        assertFalse(processor.shouldProcess(emptyList<Any?>()))
    }

    @Test
    fun `should fail if input has no name property`() {
        assertFalse(processor.shouldProcess(mapOf("prop" to "hello", "type" to "string")))
    }

    @Test
    fun `should fail if input has no type property`() {
        assertFalse(processor.shouldProcess(mapOf("name" to "hello", "someKey" to "someValue")))
    }

    @Test
    fun `should return true for valid input`() {
        assertTrue(processor.shouldProcess(mapOf("name" to "hello", "type" to "string")))
    }

    @Test
    fun `should fail for invalid type`() {
        assertFalse(processor.shouldProcess(mapOf("name" to "hello", "type" to "someValue")))
    }

    // process()

    @Test
    fun `should throw error when trying to process wrong schema`() {
        val e = assertFailsWith<IllegalArgumentException> { processor.process(mapOf("someKey" to "someValue"), avro) }
        assertEquals("Input is not an Avro Schema, so it cannot be processed.", e.message)
    }

    @Test
    fun `should process Avro Schema`() {
        val input = basicDoc()
        val logger = MockLogger()
        val result = processor.process(input, avro.copy(logger = logger))
        assertSame(input, result.originalInput)
        assertEquals(listOf("Person"), result.models.keys.toList())
        val person = assertIs<ObjectModel>(result.models["Person"])
        assertEquals(
            listOf(
                "name", "serialNo", "email", "age", "favoriteProgrammingLanguage", "certifications", "address", "weight",
                "height", "someid",
            ),
            person.properties.keys.toList(),
        )
        assertTrue(person.properties.values.all { it.required && it.propertyName.isNotEmpty() })
        fun property(name: String) = person.properties.getValue(name).property
        assertTrue(assertIs<StringModel>(property("email")).options.isNullable)
        assertTrue(assertIs<IntegerModel>(property("age")).options.isNullable)
        assertFalse(assertIs<StringModel>(property("name")).options.isNullable)
        val language = assertIs<EnumModel>(property("favoriteProgrammingLanguage"))
        assertEquals("ProgrammingLanguage", language.name)
        assertEquals(listOf("JS", "Java", "Go", "Rust", "C"), language.values.map { it.value })
        assertIs<StringModel>(assertIs<ArrayModel>(property("certifications")).valueModel)
        val address = assertIs<ObjectModel>(property("address"))
        assertEquals("Address", address.name)
        assertIs<IntegerModel>(address.properties.getValue("zipcode").property)
        assertTrue(assertIs<StringModel>(address.properties.getValue("country").property).options.isNullable)
        assertIs<FloatModel>(property("weight"))
        assertIs<FloatModel>(property("height"))
        assertIs<StringModel>(property("someid"))
        logger.debugMock.assertCalledTimes(2)
    }

    // Port additions: Avro opt-in (D3, D22).

    @Test
    fun `Avro input is rejected without the opt-in`() {
        val e = assertFailsWith<IllegalArgumentException> { processor.process(basicDoc()) }
        assertEquals("Avro input is not processed unless enabled with ProcessorOptions(avro = true).", e.message)
    }

    @Test
    fun `InputProcessor routes Avro input to the Avro processor`() {
        assertIs<ObjectModel>(InputProcessor().process(basicDoc(), avro).models["Person"])
        assertFailsWith<IllegalArgumentException> { InputProcessor().process(basicDoc()) }
    }

    @Test
    fun `nullable union of a nested schema is any model`() {
        // upstream limitation kept: `["null", {record}]` matches no type
        val model = processor.process(
            mapOf("name" to "R", "type" to "record", "fields" to listOf(mapOf("name" to "x", "type" to listOf("null", mapOf("name" to "N", "type" to "record"))))),
            avro,
        ).models.getValue("R")
        assertIs<AnyModel>(assertIs<ObjectModel>(model).properties.getValue("x").property)
    }

    @Test
    fun `Avro schema formats`() {
        assertTrue(isAvroSchemaFormat("application/vnd.apache.avro;version=1.9.0"))
        assertTrue(isAvroSchemaFormat("application/vnd.apache.avro+yaml;version=1.8.2"))
        assertFalse(isAvroSchemaFormat("application/schema+json;version=draft-07"))
        assertFalse(isAvroSchemaFormat(null))
    }
}
