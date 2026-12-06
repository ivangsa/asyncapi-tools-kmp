package com.asyncapi.kmp.modelina.input

import com.asyncapi.kmp.modelina.metamodel.AnyModel
import com.asyncapi.kmp.modelina.metamodel.ArrayModel
import com.asyncapi.kmp.modelina.metamodel.BooleanModel
import com.asyncapi.kmp.modelina.metamodel.CommonModel
import com.asyncapi.kmp.modelina.metamodel.ConstValue
import com.asyncapi.kmp.modelina.metamodel.DictionaryModel
import com.asyncapi.kmp.modelina.metamodel.EnumModel
import com.asyncapi.kmp.modelina.metamodel.FloatModel
import com.asyncapi.kmp.modelina.metamodel.IntegerModel
import com.asyncapi.kmp.modelina.metamodel.Items
import com.asyncapi.kmp.modelina.metamodel.JsonSchemaOptions
import com.asyncapi.kmp.modelina.metamodel.ObjectModel
import com.asyncapi.kmp.modelina.metamodel.StringModel
import com.asyncapi.kmp.modelina.metamodel.TupleModel
import com.asyncapi.kmp.modelina.metamodel.UnionModel
import com.asyncapi.kmp.modelina.testing.MockLogger
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

// Upstream: test/helpers/CommonModelToMetaModel.spec.ts
class CommonModelToMetaModelTest {
    private fun cm(id: String? = null, vararg types: String): CommonModel = CommonModel().apply {
        this.id = id
        if (types.isNotEmpty()) setType(types.toMutableList())
    }

    // nullable

    @Test
    fun `should apply null type`() {
        val model = convertToMetaModel(cm("test", "string", "null"))
        assertIs<StringModel>(model)
        assertEquals(true, model.options.isNullable)
    }

    @Test
    fun `should not apply null type`() {
        val model = convertToMetaModel(cm("test", "string"))
        assertIs<StringModel>(model)
        assertEquals(false, model.options.isNullable)
    }

    @Test
    fun `should apply null for unions`() {
        val model = convertToMetaModel(cm("test").apply { union = mutableListOf(cm(null, "null"), cm(null, "string")) })
        assertIs<UnionModel>(model)
        assertEquals(true, model.options.isNullable)
        assertEquals(1, model.union.size)
        assertEquals(false, model.union[0].options.isNullable)
    }

    @Test
    fun `should not apply null for unions`() {
        val model = convertToMetaModel(
            cm("test").apply { union = mutableListOf(cm(null, "string", "null"), cm(null, "string")) },
        )
        assertIs<UnionModel>(model)
        assertEquals(2, model.union.size)
        assertEquals(true, model.union[0].options.isNullable)
        assertEquals(false, model.union[1].options.isNullable)
    }

    @Test
    fun `should default to any model`() {
        val logger = MockLogger()
        val model = convertToMetaModel(cm("test"), logger = logger)
        assertIs<AnyModel>(model)
        logger.warnMock.assertCalledWith("Failed to convert test to MetaModel, defaulting to AnyModel")
    }

    @Test
    fun `should convert to any model`() {
        val model = convertToMetaModel(cm("test", "string", "number", "integer", "boolean", "object", "array", "null"))
        assertIs<AnyModel>(model)
    }

    @Test
    fun `should convert to any model with missing null`() {
        val model = convertToMetaModel(cm("test", "string", "number", "integer", "boolean", "object", "array"))
        assertIs<AnyModel>(model)
    }

    @Test
    fun `should convert to enum model when string enums`() {
        val model = convertToMetaModel(cm("test", "string").apply { enum = mutableListOf("test", "test2") })
        assertIs<EnumModel>(model)
        assertEquals(listOf("test", "test2"), model.values.map { it.key })
    }

    @Test
    fun `should convert to enum model when different types of values`() {
        val obj = linkedMapOf<String, Any?>("test" to 1L)
        val model = convertToMetaModel(
            cm("test", "string", "object", "number", "boolean").apply { enum = mutableListOf(obj, 123L, "test", true) },
        )
        assertIs<EnumModel>(model)
        assertEquals(listOf(obj, 123L, "test", true), model.values.map { it.value })
        assertEquals(listOf("{\"test\":1}", "123", "test", "true"), model.values.map { it.key })
    }

    @Test
    fun `should convert to string model`() {
        assertIs<StringModel>(convertToMetaModel(cm("test", "string")))
    }

    @Test
    fun `should convert to float model`() {
        assertIs<FloatModel>(convertToMetaModel(cm("test", "number")))
    }

    @Test
    fun `should convert to integer model`() {
        assertIs<IntegerModel>(convertToMetaModel(cm("test", "integer")))
    }

    @Test
    fun `should convert to boolean model`() {
        assertIs<BooleanModel>(convertToMetaModel(cm("test", "boolean")))
    }

    @Test
    fun `should convert to model`() {
        assertIs<ObjectModel>(convertToMetaModel(cm("test", "object")))
    }

    @Test
    fun `should convert to array model`() {
        val model = convertToMetaModel(cm("test", "array"))
        assertIs<ArrayModel>(model)
        assertIs<AnyModel>(model.valueModel)
    }

    @Test
    fun `should convert to object model`() {
        val model = convertToMetaModel(cm("test", "object").apply { properties = linkedMapOf("test" to cm(null, "string")) })
        assertIs<ObjectModel>(model)
        assertIs<StringModel>(model.properties["test"]?.property)
    }

    @Test
    fun `should convert to object model with additional properties`() {
        val spm = cm(null, "string")
        val model = convertToMetaModel(
            cm("test", "object").apply {
                properties = linkedMapOf("test" to spm)
                additionalProperties = spm
            },
        )
        assertIs<ObjectModel>(model)
        assertNotNull(model.properties["additionalProperties"])
    }

    @Test
    fun `should convert to object model with additional properties and already existing property with that name`() {
        val spm = cm(null, "string")
        val model = convertToMetaModel(
            cm("test", "object").apply {
                properties = linkedMapOf("additionalProperties" to spm)
                additionalProperties = spm
            },
        )
        assertIs<ObjectModel>(model)
        assertNotNull(model.properties["additionalProperties"])
        assertNotNull(model.properties["reserved_additionalProperties"])
    }

    @Test
    fun `should use propertyNameForAdditionalProperties option`() {
        val model = convertToMetaModel(
            cm("test", "object").apply {
                properties = linkedMapOf("a" to cm(null, "string"))
                additionalProperties = cm(null, "string")
            },
            JsonSchemaOptions(propertyNameForAdditionalProperties = "extra"),
        )
        assertIs<ObjectModel>(model)
        assertEquals(listOf("a", "extra"), model.properties.keys.toList())
    }

    @Test
    fun `should convert to object model and add extend model`() {
        val model = convertToMetaModel(cm("test", "object").apply { extend = mutableListOf(cm("extend", "object")) })
        assertIs<ObjectModel>(model)
        assertEquals(1, model.options.extend?.size)
        assertIs<ObjectModel>(model.options.extend?.get(0))
    }

    @Test
    fun `should merge both patternProperties and additionalProperties into one property`() {
        val stringCM = cm("stringModel", "string")
        val booleanCM = cm("booleanModel", "boolean")
        val model = convertToMetaModel(
            cm("test", "object").apply {
                properties = linkedMapOf("some_prop" to stringCM)
                patternProperties = linkedMapOf("some_random_pattern" to stringCM)
                additionalProperties = booleanCM
            },
        )
        assertIs<ObjectModel>(model)
        val additionalPropModel = assertIs<DictionaryModel>(model.properties["additionalProperties"]?.property)
        val unionModel = assertIs<UnionModel>(additionalPropModel.value)
        assertEquals(2, unionModel.union.size)
        assertIs<BooleanModel>(unionModel.union[0])
        assertIs<StringModel>(unionModel.union[1])
    }

    @Test
    fun `should merge both patternProperties and additionalProperties into one for a dictionary`() {
        val model = convertToMetaModel(
            cm("test", "object").apply {
                patternProperties = linkedMapOf("some_random_pattern" to cm("stringModel", "string"))
                additionalProperties = cm("booleanModel", "boolean")
            },
        )
        assertIs<DictionaryModel>(model)
        val dictionaryValueModel = assertIs<UnionModel>(model.value)
        assertEquals(2, dictionaryValueModel.union.size)
        assertIs<BooleanModel>(dictionaryValueModel.union[0])
        assertIs<StringModel>(dictionaryValueModel.union[1])
    }

    @Test
    fun `should convert normal array to array model`() {
        val model = convertToMetaModel(cm("test", "array").apply { items = Items.Single(cm(null, "string")) })
        assertIs<ArrayModel>(model)
        assertIs<StringModel>(model.valueModel)
    }

    @Test
    fun `should not convert array with additional items to array model as union type`() {
        val spm = cm(null, "string")
        val model = convertToMetaModel(
            cm("test", "array").apply {
                items = Items.Single(spm)
                additionalItems = spm
            },
        )
        assertIs<ArrayModel>(model)
        assertIs<StringModel>(model.valueModel)
    }

    @Test
    fun `should convert array of types to union model`() {
        val model = convertToMetaModel(cm("test", "string", "number"))
        assertIs<UnionModel>(model)
        assertEquals(listOf("test_string", "test_float"), model.union.map { it.name })
    }

    @Test
    fun `should convert array of models to union model`() {
        val model = convertToMetaModel(cm("Pet").apply { union = mutableListOf(cm("Cat"), cm("Dog")) })
        assertIs<UnionModel>(model)
        assertEquals(2, model.union.size)
    }

    @Test
    fun `should convert tuple to tuple model`() {
        val scm = cm(null, "string")
        val model = convertToMetaModel(cm("test", "array").apply { items = Items.Tuple(mutableListOf(scm, scm)) })
        assertIs<TupleModel>(model)
        assertEquals(2, model.tuple.size)
    }

    @Test
    fun `should handle recursive models`() {
        val cm = cm("test", "object")
        cm.properties = linkedMapOf("test" to cm)
        val model = convertToMetaModel(cm)
        assertIs<ObjectModel>(model)
        assertSame(model, model.properties["test"]?.property)
    }

    @Test
    fun `should handle const and enum`() {
        val model = convertToMetaModel(
            cm("test", "string").apply {
                enum = mutableListOf("testConst", "testConst2")
                const = ConstValue("testConst")
            },
        )
        assertIs<EnumModel>(model)
        assertEquals(listOf("testConst" to "testConst", "testConst2" to "testConst2"), model.values.map { it.key to it.value })
        assertEquals("testConst", model.options.const?.originalInput)
    }

    @Test
    fun `should handle single enums as const with option`() {
        val model = convertToMetaModel(
            cm("test").apply { enum = mutableListOf("testConst") },
            JsonSchemaOptions(interpretSingleEnumAsConst = true),
        )
        assertIs<AnyModel>(model)
        assertEquals("testConst", model.options.const?.originalInput)
    }

    @Test
    fun `should handle const`() {
        val model = convertToMetaModel(cm("test").apply { const = ConstValue("testConst") })
        assertIs<AnyModel>(model)
        assertEquals("testConst", model.options.const?.originalInput)
    }

    @Test
    fun `should keep falsy const`() { // QUIRK Q15 (fixed): upstream drops 0, false, "" and null
        for (value in listOf(0L, false, "", null)) {
            val model = convertToMetaModel(cm("test").apply { const = ConstValue(value) })
            val const = assertNotNull(model.options.const, "const $value")
            assertEquals(value, const.originalInput)
        }
    }

    @Test
    fun `should handle discriminator`() {
        val model = convertToMetaModel(cm("test").apply { discriminator = "testDiscriminator" })
        assertIs<AnyModel>(model)
        assertEquals("testDiscriminator", model.options.discriminator?.discriminator)
    }

    @Test
    fun `should give each converted model its own options`() {
        val model = convertToMetaModel(
            cm("test", "object").apply {
                properties = linkedMapOf("a" to cm(null, "string"))
                additionalProperties = cm(null, "string")
            },
        )
        assertIs<ObjectModel>(model)
        val dictionary = assertIs<DictionaryModel>(model.properties["additionalProperties"]?.property)
        assertTrue(dictionary.options !== model.options && dictionary.key.options !== dictionary.options)
    }
}
