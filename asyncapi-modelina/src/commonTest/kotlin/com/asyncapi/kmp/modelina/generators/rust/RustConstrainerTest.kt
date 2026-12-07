package com.asyncapi.kmp.modelina.generators.rust

import com.asyncapi.kmp.modelina.constrain.TypeContext
import com.asyncapi.kmp.modelina.metamodel.ConstrainedAnyModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedArrayModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedBooleanModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedDictionaryModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumValueModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedFloatModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedIntegerModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModelOptions
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectPropertyModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedReferenceModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedStringModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedTupleModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedTupleValueModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedUnionModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Model factories shared by the Rust constrainer and renderer tests (upstream builds them inline). */
internal object RustModels {
    fun opts(format: String? = null) = ConstrainedMetaModelOptions(format = format)
    val i32Model = ConstrainedIntegerModel("test", null, opts(), "")

    // upstream passes the format as `originalInput`: a plain integer/float model
    val i64Model = ConstrainedIntegerModel("test", mapOf("format" to "int64"), opts(), "")
    val f64Model = ConstrainedFloatModel("test", null, opts(), "")
    val f32Model = ConstrainedFloatModel("test", mapOf("format" to "float32"), opts(), "")
    val boolModel = ConstrainedBooleanModel("test", null, opts(), "")
    val stringModel = ConstrainedStringModel("test", null, opts(), "String")
    val anyModel = ConstrainedAnyModel("test", null, opts(), "")

    fun dict(key: ConstrainedMetaModel, value: ConstrainedMetaModel) = ConstrainedDictionaryModel("test", null, opts(), "", key, value)
    fun tuple(vararg values: ConstrainedMetaModel) = ConstrainedTupleModel(
        "test", null, opts(), "", values.mapIndexed { index, value -> ConstrainedTupleValueModel(index, value) }.toMutableList(),
    )
    fun array(value: ConstrainedMetaModel) = ConstrainedArrayModel("test", null, opts(), "", value)
    fun enumOf(vararg values: Any?) = ConstrainedEnumModel(
        "test", null, opts(), "",
        values.mapIndexed { index, value -> ConstrainedEnumValueModel(listOf("one", "two")[index], value, null) }.toMutableList(),
    )
    fun union(vararg models: ConstrainedMetaModel) = ConstrainedUnionModel("test", null, opts(), "", models.toMutableList())
    fun reference(ref: ConstrainedMetaModel) = ConstrainedReferenceModel("test", null, opts(), "", ref)
    fun objectOf(vararg properties: Pair<String, ConstrainedMetaModel>) = ConstrainedObjectModel(
        "test", null, opts(), "",
        properties.associateTo(LinkedHashMap()) { (key, model) -> key to ConstrainedObjectPropertyModel("test", "test", true, model) },
    )
}

// Port of test/generators/rust/RustConstrainer.spec.ts.
class RustConstrainerTest {
    private val mapping = RustDefaultTypeMapping
    private val options = RustOptions()

    private fun <T : ConstrainedMetaModel> ctx(model: T) =
        TypeContext(constrainedModel = model, options = options, dependencyManager = RustDependencyManager(options))

    private fun integer(format: String) = mapping.Integer(ctx(ConstrainedIntegerModel("test", null, RustModels.opts(format), "")))

    @Test
    fun `ObjectModel should render the constrained name as type`() {
        val model = ConstrainedObjectModel("test", null, RustModels.opts(), "", LinkedHashMap())
        assertEquals(model.name, mapping.Object(ctx(model)))
    }

    @Test
    fun `Reference should render the constrained name as type`() {
        val model = RustModels.reference(RustModels.anyModel)
        assertEquals(model.name, mapping.Reference(ctx(model)))
    }

    @Test
    fun `Any should render type`() = assertEquals("serde_json::Value", mapping.Any(ctx(RustModels.anyModel)))

    @Test
    fun `Float should render type`() = assertEquals("f64", mapping.Float(ctx(RustModels.f64Model)))

    @Test
    fun `Float should render f32 when format has number format`() =
        assertEquals("f32", mapping.Float(ctx(ConstrainedFloatModel("test", null, RustModels.opts("float32"), ""))))

    @Test
    fun `Integer should render type`() = assertEquals("i32", mapping.Integer(ctx(RustModels.i32Model)))

    @Test
    fun `Integer should render int when format has integer format`() = assertEquals("i32", integer("integer"))

    @Test
    fun `Integer should render int when format has int32 format`() = assertEquals("i32", integer("int32"))

    @Test
    fun `Integer should render long when format has long format`() = assertEquals("i64", integer("long"))

    @Test
    fun `Integer should render long when format has int64 format`() = assertEquals("i64", integer("int64"))

    @Test
    fun `Integer should render u8 when format is u8`() = assertEquals("u8", integer("u8"))

    @Test
    fun `Integer should render u16 when format is u16`() = assertEquals("u16", integer("u16"))

    @Test
    fun `Integer should render u32 when format is u32`() = assertEquals("u32", integer("u32"))

    @Test
    fun `Integer should render u64 when format is u64`() = assertEquals("u64", integer("u64"))

    @Test
    fun `Integer should render u128 when format is u128`() = assertEquals("u128", integer("u128"))

    @Test
    fun `Integer should render uint32 format as u32`() = assertEquals("u32", integer("uint32"))

    @Test
    fun `Integer should render uint64 format as u64`() = assertEquals("u64", integer("uint64"))

    @Test
    fun `Integer should render i8 when format is int8`() = assertEquals("i8", integer("int8"))

    @Test
    fun `Integer should render i16 when format is int16`() = assertEquals("i16", integer("int16"))

    @Test
    fun `Integer should render i128 when format is int128`() = assertEquals("i128", integer("int128"))

    @Test
    fun `Integer should render u8 when format is uint8`() = assertEquals("u8", integer("uint8"))

    @Test
    fun `Integer should render u16 when format is uint16`() = assertEquals("u16", integer("uint16"))

    @Test
    fun `Integer should render u128 when format is uint128`() = assertEquals("u128", integer("uint128"))

    @Test
    fun `Integer should render default i32 when format is unknown`() = assertEquals("i32", integer("unknown"))

    @Test
    fun `String should render type`() = assertEquals("String", mapping.String(ctx(RustModels.stringModel)))

    @Test
    fun `String should render Vec of u8 when format has binary format`() =
        assertEquals("Vec<u8>", mapping.String(ctx(ConstrainedStringModel("test", null, RustModels.opts("binary"), ""))))

    @Test
    fun `Boolean should render type`() = assertEquals("bool", mapping.Boolean(ctx(RustModels.boolModel)))

    @Test
    fun `Tuple should render type`() =
        assertEquals("Test", mapping.Tuple(ctx(ConstrainedTupleModel("Test", null, RustModels.opts(), "", mutableListOf()))))

    @Test
    fun `Array should render type`() = assertEquals("Vec<String>", mapping.Array(ctx(RustModels.array(RustModels.stringModel))))

    @Test
    fun `Enum should render the constrained name as type`() {
        val model = ConstrainedEnumModel("Test", null, RustModels.opts(), "", mutableListOf())
        assertEquals(model.name, mapping.Enum(ctx(model)))
    }

    @Test
    fun `Union should render type`() =
        assertEquals("Test", mapping.Union(ctx(ConstrainedUnionModel("Test", null, RustModels.opts(), "", mutableListOf()))))

    @Test
    fun `Dictionary should render type`() = assertEquals(
        "std::collections::HashMap<String, String>",
        mapping.Dictionary(ctx(RustModels.dict(RustModels.stringModel, RustModels.stringModel))),
    )

    @Test
    fun `derive deriveCopy should return false for types that do not implement Copy trait`() = with(RustModels) {
        val refModel = reference(stringModel)
        val dictModel = dict(f32Model, f64Model)
        val tupleModel = tuple(stringModel, anyModel)
        val unionModel = union(stringModel, refModel, dictModel, anyModel, tupleModel)
        val enumModel = enumOf(stringModel, stringModel)
        val objectModel = objectOf(
            "stringProp" to stringModel, "refProp" to refModel, "dictProp" to dictModel, "anyProp" to anyModel,
            "tupleModel" to tupleModel, "unionModel" to unionModel, "enumModel" to enumModel,
        )
        for (model in listOf(stringModel, refModel, unionModel, dictModel, anyModel, tupleModel, enumModel, objectModel, array(refModel))) {
            assertFalse(deriveCopy(model))
        }
    }

    @Test
    fun `derive deriveCopy should return true for types that implement Copy trait`() = with(RustModels) {
        val tupleModel = tuple(boolModel, boolModel)
        val arrayModel = array(i32Model)
        val enumModel = enumOf(i32Model, i32Model)
        val unionModel = union(i32Model, i64Model, f64Model, f32Model, boolModel, tupleModel, arrayModel, enumModel)
        val objectModel = objectOf(
            "i32Model" to i32Model, "i64Model" to i64Model, "f32Model" to f32Model, "f64Mode" to f64Model,
            "tupleModel" to tupleModel, "unionModel" to unionModel, "enumModel" to enumModel,
        )
        for (model in listOf(i32Model, i64Model, f64Model, f32Model, boolModel, tupleModel, arrayModel, enumModel, unionModel, objectModel)) {
            assertTrue(deriveCopy(model))
        }
    }

    @Test
    fun `derive deriveHash should return false for types that do not implement Hash trait`() = with(RustModels) {
        for (model in listOf(f64Model, f32Model, dict(f32Model, f64Model), anyModel)) assertFalse(deriveHash(model))
    }

    private fun hashableModels(): List<ConstrainedMetaModel> = with(RustModels) {
        val tupleModel = tuple(boolModel, boolModel)
        val arrayModel = array(i32Model)
        val enumModel = enumOf(i32Model, i32Model)
        val unionModel = union(i32Model, i64Model, boolModel, tupleModel, arrayModel, enumModel)
        val objectModel = objectOf(
            "stringProp" to stringModel, "i32Model" to i32Model, "i64Model" to i64Model, "boolProp" to boolModel,
            "tupleModel" to tupleModel, "unionModel" to unionModel, "enumModel" to enumModel,
        )
        listOf(stringModel, i32Model, i64Model, boolModel, tupleModel, arrayModel, enumModel, unionModel, objectModel)
    }

    @Test
    fun `derive deriveHash should return true for types that implement Hash trait`() {
        for (model in hashableModels()) assertTrue(deriveHash(model))
    }

    @Test
    fun `derive deriveEq should return false for types that do not implement Eq trait`() = with(RustModels) {
        // upstream asserts `deriveHash` here; both hold
        for (model in listOf(f64Model, f32Model, anyModel)) {
            assertFalse(deriveHash(model))
            assertFalse(deriveEq(model))
        }
    }

    @Test
    fun `derive deriveEq should return true for types that implement Eq trait`() {
        for (model in hashableModels()) assertTrue(deriveEq(model))
    }

    @Test
    fun `JSON enum values derive every trait`() {
        val enumModel = RustModels.enumOf("text", mapOf("a" to 1.5))
        assertTrue(deriveCopy(enumModel) && deriveHash(enumModel) && deriveEq(enumModel) && deriveOrd(enumModel))
    }
}
