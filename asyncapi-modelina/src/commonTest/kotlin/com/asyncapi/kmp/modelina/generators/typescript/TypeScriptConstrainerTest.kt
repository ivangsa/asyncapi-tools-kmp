package com.asyncapi.kmp.modelina.generators.typescript

import com.asyncapi.kmp.modelina.constrain.TypeContext
import com.asyncapi.kmp.modelina.metamodel.ConstrainedAnyModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedArrayModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedBooleanModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedDictionaryModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedFloatModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedIntegerModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModelOptions
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedReferenceModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedStringModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedTupleModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedTupleValueModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedUnionModel
import com.asyncapi.kmp.modelina.testing.MockLogger
import kotlin.test.Test
import kotlin.test.assertEquals

// Port of test/generators/typescript/TypeScriptConstrainer.spec.ts.
class TypeScriptConstrainerTest {
    private val mapping = TypeScriptDefaultTypeMapping

    private fun <T : ConstrainedMetaModel> ctx(model: T, options: TypeScriptOptions = TypeScriptOptions()) =
        TypeContext(constrainedModel = model, options = options, dependencyManager = TypeScriptDependencyManager(options))

    private fun opts() = ConstrainedMetaModelOptions()
    private fun string(type: String = "String") = ConstrainedStringModel("test", null, opts(), type)

    @Test
    fun `ObjectModel should render the constrained name as type`() {
        val model = ConstrainedObjectModel("test", null, opts(), "", LinkedHashMap())
        assertEquals(model.name, mapping.Object(ctx(model)))
    }

    @Test
    fun `Reference should render the constrained name as type`() {
        val model = ConstrainedReferenceModel("test", null, opts(), "", ConstrainedAnyModel("test", null, opts(), ""))
        assertEquals(model.name, mapping.Reference(ctx(model)))
    }

    @Test
    fun `Any should render type`() = assertEquals("any", mapping.Any(ctx(ConstrainedAnyModel("test", null, opts(), ""))))

    @Test
    fun `Float should render type`() = assertEquals("number", mapping.Float(ctx(ConstrainedFloatModel("test", null, opts(), ""))))

    @Test
    fun `Integer should render type`() = assertEquals("number", mapping.Integer(ctx(ConstrainedIntegerModel("test", null, opts(), ""))))

    @Test
    fun `String should render type`() = assertEquals("string", mapping.String(ctx(string(""))))

    @Test
    fun `Boolean should render type`() = assertEquals("boolean", mapping.Boolean(ctx(ConstrainedBooleanModel("test", null, opts(), ""))))

    @Test
    fun `nullable models render type or null`() {
        val model = ConstrainedStringModel("test", null, ConstrainedMetaModelOptions(isNullable = true), "")
        assertEquals("string | null", mapping.String(ctx(model)))
    }

    @Test
    fun `Tuple should render type`() {
        val model = ConstrainedTupleModel("test", null, opts(), "", mutableListOf(ConstrainedTupleValueModel(0, string())))
        assertEquals("[String]", mapping.Tuple(ctx(model)))
    }

    @Test
    fun `Tuple should render multiple tuple types`() {
        val s = string()
        val model = ConstrainedTupleModel("test", null, opts(), "", mutableListOf(ConstrainedTupleValueModel(0, s), ConstrainedTupleValueModel(1, s)))
        assertEquals("[String, String]", mapping.Tuple(ctx(model)))
    }

    @Test
    fun `Array should render type`() {
        val model = ConstrainedArrayModel("test", null, opts(), "", string())
        assertEquals("String[]", mapping.Array(ctx(model)))
    }

    @Test
    fun `Array should render union types correctly`() {
        val union = ConstrainedUnionModel("test", null, opts(), "String | any", mutableListOf(ConstrainedAnyModel("test", null, opts(), "any"), string()))
        val model = ConstrainedArrayModel("test", null, opts(), "", union)
        assertEquals("(String | any)[]", mapping.Array(ctx(model)))
    }

    @Test
    fun `Enum should render the constrained name as type`() {
        val model = ConstrainedEnumModel("test", null, opts(), "", mutableListOf())
        assertEquals(model.name, mapping.Enum(ctx(model)))
    }

    @Test
    fun `Union should render type`() {
        val model = ConstrainedUnionModel("test", null, opts(), "", mutableListOf(string()))
        assertEquals("String", mapping.Union(ctx(model)))
    }

    @Test
    fun `Union should render multiple types`() {
        val model = ConstrainedUnionModel("test", null, opts(), "", mutableListOf(string(), string()))
        assertEquals("String | String", mapping.Union(ctx(model)))
    }

    private fun dictionary(key: ConstrainedMetaModel = string()) =
        ConstrainedDictionaryModel("test", null, opts(), "", key, string())

    @Test
    fun `Dictionary should render type with default map type`() =
        assertEquals("Map<String, String>", mapping.Dictionary(ctx(dictionary())))

    @Test
    fun `Dictionary should render type with indexed object map type`() = assertEquals(
        "{ [name: String]: String }",
        mapping.Dictionary(ctx(dictionary(), TypeScriptOptions(mapType = TsMapType.INDEXED_OBJECT))),
    )

    @Test
    fun `Dictionary should render type with record map type`() = assertEquals(
        "Record<String, String>",
        mapping.Dictionary(ctx(dictionary(), TypeScriptOptions(mapType = TsMapType.RECORD))),
    )

    @Test
    fun `Dictionary should not be able to render dictionary with union key type`() {
        val logger = MockLogger()
        val key = ConstrainedUnionModel("test", null, opts(), "String", mutableListOf())
        assertEquals("Map<any, String>", mapping.Dictionary(ctx(dictionary(key), TypeScriptOptions(logger = logger))))
        logger.errorMock.assertCalledWith("Key for dictionary is not allowed to be union type, falling back to any model.")
    }
}
