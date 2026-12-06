package com.asyncapi.kmp.modelina.generators.csharp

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

// Port of test/generators/csharp/CSharpConstrainer.spec.ts (+ nullable suffix of optional properties).
// `Integer should render long` builds a string model upstream (JS typing); here an integer model.
class CSharpConstrainerTest {
    private val mapping = CSharpDefaultTypeMapping

    private fun <T : ConstrainedMetaModel> ctx(
        model: T,
        options: CSharpOptions = CSharpOptions(),
        partOfProperty: ConstrainedObjectPropertyModel? = null,
    ) = TypeContext(partOfProperty = partOfProperty, constrainedModel = model, options = options, dependencyManager = CSharpDependencyManager(options))

    private fun opts(format: String? = null) = ConstrainedMetaModelOptions(format = format)
    private fun string(format: String? = null) = ConstrainedStringModel("test", null, opts(format), "")
    private fun enumOf(vararg values: Any?) = ConstrainedEnumModel(
        "test", null, opts(), "", values.mapTo(mutableListOf()) { ConstrainedEnumValueModel("test", it, null) },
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
    fun `Any should render type`() = assertEquals("dynamic", mapping.Any(ctx(ConstrainedAnyModel("test", null, opts(), ""))))

    @Test
    fun `Float should render type`() = assertEquals("double", mapping.Float(ctx(ConstrainedFloatModel("test", null, opts(), ""))))

    @Test
    fun `Integer should render int`() = assertEquals("int", mapping.Integer(ctx(ConstrainedIntegerModel("test", null, opts(), ""))))

    @Test
    fun `Integer should render long`() =
        assertEquals("long", mapping.Integer(ctx(ConstrainedIntegerModel("test", null, opts("int64"), ""))))

    @Test
    fun `String should render type`() = assertEquals("string", mapping.String(ctx(string())))

    @Test
    fun `String should render System_DateTime`() = assertEquals("System.DateTime", mapping.String(ctx(string("date"))))

    @Test
    fun `String should render System_DateTimeOffset`() {
        assertEquals("System.DateTimeOffset", mapping.String(ctx(string("date-time"))))
        assertEquals("System.DateTimeOffset", mapping.String(ctx(string("dateTime"))))
    }

    @Test
    fun `String should render TimeSpan`() = assertEquals("System.TimeSpan", mapping.String(ctx(string("time"))))

    @Test
    fun `String should render Guid`() = assertEquals("System.Guid", mapping.String(ctx(string("uuid"))))

    @Test
    fun `Boolean should render type`() = assertEquals("bool", mapping.Boolean(ctx(ConstrainedBooleanModel("test", null, opts(), ""))))

    private fun tupleOf(count: Int): ConstrainedTupleModel {
        val tupleModel = ConstrainedBooleanModel("test", null, opts(), "string")
        return ConstrainedTupleModel("test", null, opts(), "", MutableList(count) { ConstrainedTupleValueModel(it, tupleModel) })
    }

    @Test
    fun `Tuple should render type`() = assertEquals("(string)", mapping.Tuple(ctx(tupleOf(1))))

    @Test
    fun `Tuple should render multiple types`() = assertEquals("(string, string)", mapping.Tuple(ctx(tupleOf(2))))

    private fun arrayModel() = ConstrainedArrayModel("test", null, opts(), "", ConstrainedStringModel("test", null, opts(), "String"))

    @Test
    fun `Array should render type`() =
        assertEquals("String[]", mapping.Array(ctx(arrayModel(), CSharpOptions(collectionType = CSharpCollectionType.ARRAY))))

    @Test
    fun `Array should render array as a list`() =
        assertEquals("IEnumerable<String>", mapping.Array(ctx(arrayModel(), CSharpOptions(collectionType = CSharpCollectionType.LIST))))

    @Test
    fun `Enum should render string enum values as String type`() = assertEquals("string", mapping.Enum(ctx(enumOf("string type"))))

    @Test
    fun `Enum should render boolean enum values as boolean type`() = assertEquals("bool", mapping.Enum(ctx(enumOf(true))))

    @Test
    fun `Enum should render generic number enum value with format`() = assertEquals("int", mapping.Enum(ctx(enumOf(123L))))

    @Test
    fun `Enum should render object enum value as generic Object`() =
        assertEquals("dynamic", mapping.Enum(ctx(enumOf(LinkedHashMap<String, Any?>()))))

    @Test
    fun `Enum should render multiple value types as generic Object`() =
        assertEquals("dynamic", mapping.Enum(ctx(enumOf("string type", true))))

    @Test
    fun `Enum should render double and integer as dynamic type`() = assertEquals("dynamic", mapping.Enum(ctx(enumOf(123.12, 123L))))

    @Test
    fun `Enum without values renders dynamic`() = assertEquals("dynamic", mapping.Enum(ctx(enumOf()))) // QUIRK Q61 (fixed)

    @Test
    fun `Union should render type`() =
        assertEquals("dynamic", mapping.Union(ctx(ConstrainedUnionModel("test", null, opts(), "", mutableListOf()))))

    @Test
    fun `Dictionary should render type`() {
        val model = ConstrainedDictionaryModel(
            "test", null, opts(), "",
            ConstrainedStringModel("test", null, opts(), "String"),
            ConstrainedStringModel("test", null, opts(), "String"),
        )
        assertEquals("Dictionary<String, String>", mapping.Dictionary(ctx(model)))
    }

    @Test
    fun `optional properties get the nullable suffix`() {
        val model = string()
        val optional = ConstrainedObjectPropertyModel("p", "p", false, model)
        val required = ConstrainedObjectPropertyModel("p", "p", true, model)
        assertEquals("string?", mapping.String(ctx(model, partOfProperty = optional)))
        assertEquals("string", mapping.String(ctx(model, partOfProperty = required)))
    }
}
