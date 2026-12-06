package com.asyncapi.kmp.modelina.input

import com.asyncapi.kmp.modelina.metamodel.AnyModel
import com.asyncapi.kmp.modelina.metamodel.ArrayModel
import com.asyncapi.kmp.modelina.metamodel.BooleanModel
import com.asyncapi.kmp.modelina.metamodel.DictionaryModel
import com.asyncapi.kmp.modelina.metamodel.EnumModel
import com.asyncapi.kmp.modelina.metamodel.FloatModel
import com.asyncapi.kmp.modelina.metamodel.IntegerModel
import com.asyncapi.kmp.modelina.metamodel.ObjectModel
import com.asyncapi.kmp.modelina.metamodel.StringModel
import com.asyncapi.kmp.modelina.metamodel.UnionModel
import com.asyncapi.kmp.modelina.testing.MockLogger
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertSame
import kotlin.test.assertTrue

// Upstream: test/helpers/AvroToMetaModel.spec.ts (`new AvroSchema()` + fields -> schema maps, D21).
class AvroToMetaModelTest {
    private fun convert(vararg entries: Pair<String, Any?>) = avroToMetaModel(mapOf("name" to "test", *entries))

    // nullable

    @Test
    fun `should apply null and string type`() {
        val model = assertIs<StringModel>(convert("type" to listOf("string", "null")))
        assertTrue(model.options.isNullable)
    }

    @Test
    fun `should not apply null type`() {
        val model = assertIs<StringModel>(convert("type" to listOf("string")))
        assertFalse(model.options.isNullable)
    }

    @Test
    fun `should default to any model`() {
        val logger = MockLogger()
        assertIs<AnyModel>(avroToMetaModel(mapOf("name" to "test"), logger))
        logger.warnMock.assertCalledWith("Failed to convert to MetaModel, defaulting to AnyModel.")
    }

    @Test
    fun `should convert to any model`() {
        val type = listOf("string", "float", "int", "double", "enum", "long", "boolean", "record", "array", "null")
        assertIs<AnyModel>(convert("type" to type))
    }

    @Test
    fun `should convert to any model with missing null`() {
        val type = listOf("string", "float", "int", "double", "enum", "long", "boolean", "record", "array")
        assertIs<AnyModel>(convert("type" to type))
    }

    @Test
    fun `should convert to boolean model`() {
        assertIs<BooleanModel>(convert("type" to "boolean"))
    }

    @Test
    fun `should convert to string model`() {
        assertIs<StringModel>(convert("type" to "string"))
    }

    @Test
    fun `should convert type float to float model`() {
        assertIs<FloatModel>(convert("type" to "float"))
    }

    @Test
    fun `should convert type double to float model`() {
        assertIs<FloatModel>(convert("type" to "double"))
    }

    @Test
    fun `should convert type long to integer model`() {
        assertIs<IntegerModel>(convert("type" to "long"))
    }

    @Test
    fun `should convert type int to integer model`() {
        assertIs<IntegerModel>(convert("type" to "int"))
    }

    @Test
    fun `should convert to object model`() {
        assertIs<ObjectModel>(convert("type" to "record"))
    }

    @Test
    fun `should convert to enum model`() {
        val model = assertIs<EnumModel>(convert("type" to "enum", "symbols" to listOf("hello", "2")))
        assertEquals(listOf("hello", "2"), model.values.map { it.key })
    }

    @Test
    fun `should convert to array model`() {
        val model = assertIs<ArrayModel>(convert("type" to "array", "items" to "string"))
        assertEquals("test_string", assertIs<StringModel>(model.valueModel).name)
    }

    @Test
    fun `should handle AvroSchema value of type fixed`() {
        assertIs<StringModel>(convert("type" to mapOf("name" to "test1", "type" to "fixed")))
    }

    @Test
    fun `should handle AvroSchema value of type bytes`() {
        assertIs<StringModel>(convert("type" to mapOf("name" to "test1", "type" to "bytes")))
    }

    @Test
    fun `should handle AvroSchema value of type`() {
        val model = assertIs<IntegerModel>(convert("type" to mapOf("name" to "test1", "type" to "int")))
        assertEquals("test1", model.name)
    }

    @Test
    fun `should convert to dictionary model`() {
        val model = assertIs<DictionaryModel>(convert("type" to mapOf("type" to "map", "values" to "integer")))
        assertIs<StringModel>(model.key)
    }

    // Port additions: upstream dispatch order, cycles and fixed quirks.

    @Test
    fun `first matching type wins and union only for unmatched type lists`() {
        assertIs<StringModel>(convert("type" to listOf("string", "int")))
        val union = assertIs<UnionModel>(convert("type" to listOf("map")))
        assertTrue(union.union.isEmpty())
        assertIs<DictionaryModel>(convert("type" to listOf("null", "map")))
    }

    @Test
    fun `record fields are required properties`() {
        val model = assertIs<ObjectModel>(
            convert(
                "type" to "record",
                "fields" to listOf(mapOf("name" to "a", "type" to listOf("null", "long"))),
            ),
        )
        val property = model.properties.getValue("a")
        assertTrue(property.required)
        assertTrue(assertIs<IntegerModel>(property.property).options.isNullable)
    }

    @Test
    fun `shared schema converts to the same model`() {
        val address = mapOf("name" to "Address", "type" to "record", "fields" to emptyList<Any>())
        val model = assertIs<ObjectModel>(
            convert(
                "type" to "record",
                "fields" to listOf(mapOf("name" to "home", "type" to address), mapOf("name" to "work", "type" to address)),
            ),
        )
        assertSame(model.properties.getValue("home").property, model.properties.getValue("work").property)
    }

    @Test
    fun `type name is matched exactly`() {
        // QUIRK Q50 (fixed): upstream substring test makes `com.acme.Point` an integer model
        assertIs<AnyModel>(convert("type" to "com.acme.Point"))
    }

    @Test
    fun `anonymous nested types are named after the enclosing schema`() {
        // QUIRK Q51 (fixed): upstream names them `undefined`
        val model = assertIs<ObjectModel>(
            convert(
                "type" to "record",
                "fields" to listOf(mapOf("name" to "tags", "type" to mapOf("type" to "array", "items" to "string"))),
            ),
        )
        val tags = assertIs<ArrayModel>(model.properties.getValue("tags").property)
        assertEquals("tags", tags.name)
        assertEquals("tags_string", tags.valueModel.name)
    }
}
