package com.asyncapi.kmp.modelina.generators.java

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
import com.asyncapi.kmp.modelina.metamodel.ConstrainedUnionModel
import kotlin.test.Test
import kotlin.test.assertEquals

// Port of test/generators/java/JavaConstrainer.spec.ts.
class JavaConstrainerTest {
    private val mapping = JavaDefaultTypeMapping

    private fun <T : ConstrainedMetaModel> ctx(
        model: T,
        options: JavaOptions = JavaOptions(),
        partOfProperty: ConstrainedObjectPropertyModel? = null,
    ) = TypeContext(partOfProperty, options, model, JavaDependencyManager(options))

    private fun opts(format: String? = null, isNullable: Boolean = false) = ConstrainedMetaModelOptions(format = format, isNullable = isNullable)

    /** The model as a required property (primitive types). */
    private fun required(model: ConstrainedMetaModel) = ConstrainedObjectPropertyModel("test", "test", true, model)

    private fun obj() = ConstrainedObjectModel("test", null, opts(), "", LinkedHashMap())
    private fun string() = ConstrainedStringModel("test", null, opts(), "String")

    @Test
    fun `ObjectModel should render the constrained name as type`() = assertEquals("test", mapping.Object(ctx(obj())))

    @Test
    fun `Reference should render the constrained name as type`() {
        val model = ConstrainedReferenceModel("test", null, opts(), "", ConstrainedAnyModel("test", null, opts(), ""))
        assertEquals("test", mapping.Reference(ctx(model)))
    }

    @Test
    fun `Reference should render the constrained name as type for unions with ConstrainedObjectModel types`() {
        val union = ConstrainedUnionModel("union", null, opts(), "", mutableListOf(obj(), obj()))
        assertEquals("test", mapping.Reference(ctx(ConstrainedReferenceModel("test", null, opts(), "", union))))
    }

    @Test
    fun `should render Object for unions with built-in types`() {
        val union = ConstrainedUnionModel("union", null, opts(), "", mutableListOf(obj(), string()))
        assertEquals("Object", mapping.Reference(ctx(ConstrainedReferenceModel("test", null, opts(), "", union))))
    }

    @Test
    fun `Any should render type`() = assertEquals("Object", mapping.Any(ctx(ConstrainedAnyModel("test", null, opts(), ""))))

    @Test
    fun `Float should render type`() {
        val model = ConstrainedFloatModel("test", null, opts(), "")
        assertEquals("double", mapping.Float(ctx(model, partOfProperty = required(model))))
    }

    @Test
    fun `Float should render optional type`() = assertEquals("Double", mapping.Float(ctx(ConstrainedFloatModel("test", null, opts(), ""))))

    @Test
    fun `Float should render nullable type`() {
        val model = ConstrainedFloatModel("test", null, opts(isNullable = true), "")
        assertEquals("Double", mapping.Float(ctx(model, partOfProperty = required(model))))
    }

    @Test
    fun `Float should render float when format has float format`() {
        val model = ConstrainedFloatModel("test", null, opts(format = "float"), "")
        assertEquals("float", mapping.Float(ctx(model, partOfProperty = required(model))))
    }

    private fun integer(format: String?, isNullable: Boolean = false): String {
        val model = ConstrainedIntegerModel("test", null, opts(format, isNullable), "")
        return mapping.Integer(ctx(model, partOfProperty = required(model)))
    }

    @Test
    fun `Integer should render type`() = assertEquals("int", integer(null))

    @Test
    fun `Integer should render nullable type`() = assertEquals("Integer", integer(null, isNullable = true))

    @Test
    fun `Integer should render int when format has integer or int32 format`() {
        assertEquals("int", integer("integer"))
        assertEquals("int", integer("int32"))
    }

    @Test
    fun `Integer should render long when format has long or int64 format`() {
        assertEquals("long", integer("long"))
        assertEquals("long", integer("int64"))
    }

    private fun stringType(format: String?) = mapping.String(ctx(ConstrainedStringModel("test", null, opts(format), "")))

    @Test
    fun `String should render type per format`() {
        assertEquals("String", stringType(null))
        assertEquals("LocalDate", stringType("date"))
        assertEquals("OffsetTime", stringType("time"))
        assertEquals("java.time.OffsetDateTime", stringType("dateTime"))
        assertEquals("java.time.OffsetDateTime", stringType("date-time"))
        assertEquals("byte[]", stringType("binary"))
        assertEquals("Duration", stringType("duration"))
        assertEquals("UUID", stringType("uuid"))
    }

    @Test
    fun `Boolean should render type`() {
        val model = ConstrainedBooleanModel("test", null, opts(), "")
        assertEquals("boolean", mapping.Boolean(ctx(model, partOfProperty = required(model))))
    }

    @Test
    fun `Boolean should render nullable type`() {
        val model = ConstrainedBooleanModel("test", null, opts(isNullable = true), "")
        assertEquals("Boolean", mapping.Boolean(ctx(model, partOfProperty = required(model))))
    }

    private fun tuple() = ConstrainedTupleModel("test", null, opts(), "", mutableListOf())

    @Test
    fun `Tuple should render type`() = assertEquals("Object[]", mapping.Tuple(ctx(tuple())))

    @Test
    fun `Tuple should render tuple as list`() {
        val context = ctx(tuple(), JavaOptions(collectionType = JavaCollectionType.LIST))
        assertEquals("List<Object>", mapping.Tuple(context))
        assertEquals(listOf("import java.util.List;"), context.dependencyManager.dependencies)
    }

    private fun array(uniqueItems: Boolean = false) =
        ConstrainedArrayModel("test", if (uniqueItems) mapOf("uniqueItems" to true) else null, opts(), "", string())

    @Test
    fun `Array should render type`() = assertEquals("String[]", mapping.Array(ctx(array())))

    @Test
    fun `Array should render array as a list`() =
        assertEquals("List<String>", mapping.Array(ctx(array(), JavaOptions(collectionType = JavaCollectionType.LIST))))

    @Test
    fun `Array should render unique items as a set`() {
        val context = ctx(array(uniqueItems = true))
        assertEquals("Set<String>", mapping.Array(context))
        assertEquals(listOf("import java.util.Set;"), context.dependencyManager.dependencies)
    }

    private fun enumType(format: String?, vararg values: Any?) = mapping.Enum(
        ctx(
            ConstrainedEnumModel(
                "test", null, opts(format), "",
                values.mapTo(mutableListOf()) { ConstrainedEnumValueModel("test", it, it) },
            ),
        ),
    )

    @Test
    fun `Enum should render string enum values as String type`() = assertEquals("String", enumType(null, "\"test\""))

    @Test
    fun `Enum should render boolean enum values as boolean type`() = assertEquals("boolean", enumType(null, true))

    @Test
    fun `Enum should render generic number enum value with format`() = assertEquals("int", enumType(null, 123L))

    @Test
    fun `Enum should render generic number enum value with float format as float type`() =
        assertEquals("float", enumType("float", 12.0))

    @Test
    fun `Enum should render generic number enum value with double format as double type`() =
        assertEquals("double", enumType("double", 12.0))

    @Test
    fun `Enum should render object enum value as generic Object`() = assertEquals("Object", enumType(null, mapOf("test" to "test")))

    @Test
    fun `Enum should render multiple value types as generic Object`() = assertEquals("Object", enumType(null, "\"test\"", 1L))

    @Test
    fun `Enum should render double and integer as double type`() = assertEquals("double", enumType(null, 123.12, 123L))

    @Test
    fun `Enum should render int and long as long type`() = assertEquals("long", enumType("long", 123L, 123L))

    @Test
    fun `Union should render the constrained name for ConstrainedObjectModel type unions`() =
        assertEquals("test", mapping.Union(ctx(ConstrainedUnionModel("test", null, opts(), "", mutableListOf(obj())))))

    @Test
    fun `Union should render the constrained name for referenced ConstrainedObjectModel type unions`() {
        val ref = ConstrainedReferenceModel("ref", null, opts(), "", obj())
        assertEquals("test", mapping.Union(ctx(ConstrainedUnionModel("test", null, opts(), "", mutableListOf(ref)))))
    }

    @Test
    fun `Union should render Object for non ConstrainedObjectModel type unions`() =
        assertEquals("Object", mapping.Union(ctx(ConstrainedUnionModel("test", null, opts(), "", mutableListOf(string())))))

    @Test
    fun `Dictionary should render type`() {
        val model = ConstrainedDictionaryModel("test", null, opts(), "", string(), string())
        assertEquals("Map<String, String>", mapping.Dictionary(ctx(model)))
    }

    @Test
    fun `Dictionary should not render simple integer type`() {
        val model = ConstrainedDictionaryModel("test", null, opts(), "", string(), ConstrainedIntegerModel("test", null, opts(), "int"))
        assertEquals("Map<String, Integer>", mapping.Dictionary(ctx(model)))
    }
}
