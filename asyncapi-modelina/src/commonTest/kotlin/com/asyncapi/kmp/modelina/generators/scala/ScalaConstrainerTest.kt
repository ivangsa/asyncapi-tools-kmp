package com.asyncapi.kmp.modelina.generators.scala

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
import com.asyncapi.kmp.modelina.metamodel.ConstrainedReferenceModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedStringModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedTupleModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedTupleValueModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedUnionModel
import kotlin.test.Test
import kotlin.test.assertEquals

// Port of test/generators/scala/ScalaConstrainer.spec.ts.
class ScalaConstrainerTest {
    private val mapping = ScalaDefaultTypeMapping

    private fun <T : ConstrainedMetaModel> ctx(model: T, options: ScalaOptions = ScalaOptions()) =
        TypeContext(constrainedModel = model, options = options, dependencyManager = ScalaDependencyManager(options))

    private fun opts(format: String? = null) = ConstrainedMetaModelOptions(format = format)
    private fun string(type: String = "String", format: String? = null) = ConstrainedStringModel("test", null, opts(format), type)
    private fun enumOf(vararg values: Any?, format: String? = null) = ConstrainedEnumModel(
        "test", null, opts(format), "", values.map { ConstrainedEnumValueModel("test", it, null) }.toMutableList(),
    )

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
    fun `Reference to an enum renders its Value type`() {
        val model = ConstrainedReferenceModel("Color", null, opts(), "", enumOf("red"))
        assertEquals("Color.Value", mapping.Reference(ctx(model)))
    }

    @Test
    fun `Any should render type`() = assertEquals("Any", mapping.Any(ctx(ConstrainedAnyModel("test", null, opts(), ""))))

    @Test
    fun `Float should render type`() = assertEquals("Double", mapping.Float(ctx(ConstrainedFloatModel("test", null, opts(), ""))))

    @Test
    fun `Float should render Float when format has number format`() =
        assertEquals("Float", mapping.Float(ctx(ConstrainedFloatModel("test", null, opts("float"), ""))))

    @Test
    fun `Integer should render type`() = assertEquals("Int", mapping.Integer(ctx(ConstrainedIntegerModel("test", null, opts(), ""))))

    @Test
    fun `Integer should render Int when format has integer format`() =
        assertEquals("Int", mapping.Integer(ctx(ConstrainedIntegerModel("test", null, opts("int32"), ""))))

    @Test
    fun `Integer should render Long when format has long format`() =
        assertEquals("Long", mapping.Integer(ctx(ConstrainedIntegerModel("test", null, opts("long"), ""))))

    @Test
    fun `Integer should render Long when format has int64 format`() =
        assertEquals("Long", mapping.Integer(ctx(ConstrainedIntegerModel("test", null, opts("int64"), ""))))

    @Test
    fun `String should render type`() = assertEquals("String", mapping.String(ctx(string(""))))

    @Test
    fun `String should render LocalDate when format has date format`() =
        assertEquals("java.time.LocalDate", mapping.String(ctx(string("", "date"))))

    @Test
    fun `String should render OffsetTime when format has time format`() =
        assertEquals("java.time.OffsetTime", mapping.String(ctx(string("", "time"))))

    @Test
    fun `String should render OffsetDateTime when format has dateTime format`() =
        assertEquals("java.time.OffsetDateTime", mapping.String(ctx(string("", "dateTime"))))

    @Test
    fun `String should render OffsetDateTime when format has date-time format`() =
        assertEquals("java.time.OffsetDateTime", mapping.String(ctx(string("", "date-time"))))

    @Test
    fun `String should render byte when format has binary format`() =
        assertEquals("Array[Byte]", mapping.String(ctx(string("", "binary"))))

    @Test
    fun `Boolean should render type`() = assertEquals("Boolean", mapping.Boolean(ctx(ConstrainedBooleanModel("test", null, opts(), ""))))

    @Test
    fun `Tuple should render type`() {
        val model = ConstrainedTupleModel("test", null, opts(), "", mutableListOf(ConstrainedTupleValueModel(0, string())))
        assertEquals("List[Any]", mapping.Tuple(ctx(model)))
    }

    @Test
    fun `Tuple should render multiple tuple types`() {
        val model = ConstrainedTupleModel(
            "test", null, opts(), "",
            mutableListOf(ConstrainedTupleValueModel(0, string()), ConstrainedTupleValueModel(1, string())),
        )
        assertEquals("List[Any]", mapping.Tuple(ctx(model)))
    }

    @Test
    fun `Tuple renders Array when configured`() {
        val model = ConstrainedTupleModel("test", null, opts(), "", mutableListOf(ConstrainedTupleValueModel(0, string())))
        assertEquals("Array[Any]", mapping.Tuple(ctx(model, ScalaOptions(collectionType = ScalaCollectionType.ARRAY))))
    }

    @Test
    fun `Array should render type`() {
        val model = ConstrainedArrayModel("test", null, opts(), "", string())
        assertEquals("Array[String]", mapping.Array(ctx(model, ScalaOptions(collectionType = ScalaCollectionType.ARRAY))))
    }

    @Test
    fun `Array should render array as a list`() {
        val model = ConstrainedArrayModel("test", null, opts(), "", string())
        assertEquals("List[String]", mapping.Array(ctx(model, ScalaOptions(collectionType = ScalaCollectionType.LIST))))
    }

    @Test
    fun `Enum should render string enum values as String type`() = assertEquals("String", mapping.Enum(ctx(enumOf("string type"))))

    @Test
    fun `Enum should render boolean enum values as boolean type`() = assertEquals("Boolean", mapping.Enum(ctx(enumOf(true))))

    @Test
    fun `Enum should render generic number enum value with format`() = assertEquals("Int", mapping.Enum(ctx(enumOf(123L))))

    @Test
    fun `Enum should render generic number enum value with float format as float type`() =
        assertEquals("Float", mapping.Enum(ctx(enumOf(12.0, format = "float"))))

    @Test
    fun `Enum should render generic number enum value with double format as double type`() =
        assertEquals("Double", mapping.Enum(ctx(enumOf(12.0, format = "double"))))

    @Test
    fun `Enum should render object enum value as generic Object`() =
        assertEquals("Any", mapping.Enum(ctx(enumOf(linkedMapOf<String, Any?>()))))

    @Test
    fun `Enum should render multiple value types as generic Object`() =
        assertEquals("Any", mapping.Enum(ctx(enumOf("string type", true))))

    @Test
    fun `Enum should render double and integer as double type`() =
        assertEquals("Double", mapping.Enum(ctx(enumOf(123.12, 123L))))

    @Test
    fun `Enum should render int and long as long type`() =
        assertEquals("Long", mapping.Enum(ctx(enumOf(123L, 123L, format = "long"))))

    @Test
    fun `Enum renders an integral double as Int`() = assertEquals("Int", mapping.Enum(ctx(enumOf(12.0))))

    @Test
    fun `Union should render type`() {
        val model = ConstrainedUnionModel("test", null, opts(), "", mutableListOf(string("str")))
        assertEquals("Any", mapping.Union(ctx(model)))
    }

    @Test
    fun `Dictionary should render type`() {
        val model = ConstrainedDictionaryModel("test", null, opts(), "", string(), string())
        assertEquals("Map[String, String]", mapping.Dictionary(ctx(model)))
    }
}
