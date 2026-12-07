package com.asyncapi.kmp.modelina.generators.dart

import com.asyncapi.kmp.modelina.constrain.ConstantContext
import com.asyncapi.kmp.modelina.constrain.TypeContext
import com.asyncapi.kmp.modelina.metamodel.ConstrainedAnyModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedArrayModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedBooleanModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedConst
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
import com.asyncapi.kmp.modelina.metamodel.ConstrainedUnionModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// Port of test/generators/dart/DartConstrainer.spec.ts. `Tuple`/`Array` `should render type with custom collection
// type` (`collectionType: 'List'`, the only value) are the default cases: the option is dropped.
class DartConstrainerTest {
    private val mapping = DartDefaultTypeMapping
    private val options = DartOptions()

    private fun <T : ConstrainedMetaModel> ctx(model: T) =
        TypeContext(constrainedModel = model, options = options, dependencyManager = DartDependencyManager(options))

    private fun opts() = ConstrainedMetaModelOptions()
    private fun string(type: String, originalInput: Any? = null) = ConstrainedStringModel("test", originalInput, opts(), type)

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
    fun `Any should render type`() = assertEquals("Object", mapping.Any(ctx(ConstrainedAnyModel("test", null, opts(), ""))))

    @Test
    fun `Float should render type`() = assertEquals("double", mapping.Float(ctx(ConstrainedFloatModel("test", null, opts(), ""))))

    @Test
    fun `Integer should render type`() = assertEquals("int", mapping.Integer(ctx(ConstrainedIntegerModel("test", null, opts(), ""))))

    @Test
    fun `String should render type`() = assertEquals("String", mapping.String(ctx(string(""))))

    @Test
    fun `String should render format types`() {
        for ((format, type) in listOf(
            "date" to "DateTime", "time" to "DateTime", "dateTime" to "DateTime", "date-time" to "DateTime",
            "password" to "String", "byte" to "String", "binary" to "byte[]", "email" to "String",
        )) {
            assertEquals(type, mapping.String(ctx(string("", mapOf("format" to format)))), format)
        }
    }

    @Test
    fun `Boolean should render type`() = assertEquals("bool", mapping.Boolean(ctx(ConstrainedBooleanModel("test", null, opts(), ""))))

    @Test
    fun `Tuple should render default type`() =
        assertEquals("List<Object>", mapping.Tuple(ctx(ConstrainedTupleModel("test", null, opts(), "", mutableListOf()))))

    @Test
    fun `Array should render default type`() =
        assertEquals("List<string>", mapping.Array(ctx(ConstrainedArrayModel("test", null, opts(), "", string("string")))))

    @Test
    fun `Enum should render the constrained name as type`() {
        val model = ConstrainedEnumModel("test", null, opts(), "", mutableListOf())
        assertEquals(model.name, mapping.Enum(ctx(model)))
    }

    @Test
    fun `Union should render type`() =
        assertEquals("Object", mapping.Union(ctx(ConstrainedUnionModel("test", null, opts(), "", mutableListOf()))))

    @Test
    fun `Dictionary should render type`() {
        val model = ConstrainedDictionaryModel("test", null, opts(), "", string("string"), string("string"))
        assertEquals("Map<string, string>", mapping.Dictionary(ctx(model)))
    }

    @Test
    fun `Constant should render no constant`() {
        val model = ConstrainedStringModel(
            "test", null, ConstrainedMetaModelOptions(const = ConstrainedConst(originalInput = "value")), "String",
        )
        assertNull(DartDefaultConstraints.constant(ConstantContext(model, options)))
    }
}
