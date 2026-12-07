package com.asyncapi.kmp.modelina.generators.go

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
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectPropertyModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedReferenceModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedStringModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedTupleModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedUnionModel
import kotlin.test.Test
import kotlin.test.assertEquals

// Port of test/generators/go/GoConstrainer.spec.ts.
class GoConstrainerTest {
    private val mapping = GoDefaultTypeMapping
    private val options = GoOptions()

    private fun <T : ConstrainedMetaModel> ctx(model: T, partOfProperty: ConstrainedObjectPropertyModel? = null) =
        TypeContext(partOfProperty = partOfProperty, constrainedModel = model, options = options, dependencyManager = GoDependencyManager(options))

    private fun opts(isNullable: Boolean = false) = ConstrainedMetaModelOptions(isNullable = isNullable)
    private fun required(model: ConstrainedMetaModel) = ConstrainedObjectPropertyModel("object", "", true, model)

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
    fun `Any should render type`() = assertEquals("interface{}", mapping.Any(ctx(ConstrainedAnyModel("test", null, opts(), ""))))

    @Test
    fun `Float should render type`() = assertEquals("float64", mapping.Float(ctx(ConstrainedFloatModel("test", null, opts(), ""))))

    @Test
    fun `Float nullable`() = assertEquals("*float64", mapping.Float(ctx(ConstrainedFloatModel("test", null, opts(true), ""))))

    @Test
    fun `Float requried`() {
        val model = ConstrainedFloatModel("test", null, opts(true), "")
        assertEquals("float64", mapping.Float(ctx(model, required(model))))
    }

    @Test
    fun `Integer should render type`() = assertEquals("int", mapping.Integer(ctx(ConstrainedIntegerModel("test", null, opts(), ""))))

    @Test
    fun `Integer nullable`() = assertEquals("*int", mapping.Integer(ctx(ConstrainedIntegerModel("test", null, opts(true), ""))))

    @Test
    fun `Integer requried`() {
        val model = ConstrainedIntegerModel("test", null, opts(true), "")
        assertEquals("int", mapping.Integer(ctx(model, required(model))))
    }

    @Test
    fun `String should render type`() = assertEquals("string", mapping.String(ctx(ConstrainedStringModel("test", null, opts(), ""))))

    @Test
    fun `String nullable`() = assertEquals("*string", mapping.String(ctx(ConstrainedStringModel("test", null, opts(true), ""))))

    @Test
    fun `String requried`() {
        val model = ConstrainedStringModel("test", null, opts(true), "")
        assertEquals("string", mapping.String(ctx(model, required(model))))
    }

    @Test
    fun `Boolean should render type`() = assertEquals("bool", mapping.Boolean(ctx(ConstrainedBooleanModel("test", null, opts(), ""))))

    @Test
    fun `Boolean nullable`() = assertEquals("*bool", mapping.Boolean(ctx(ConstrainedBooleanModel("test", null, opts(true), ""))))

    @Test
    fun `Boolean requried`() {
        val model = ConstrainedBooleanModel("test", null, opts(true), "")
        assertEquals("bool", mapping.Boolean(ctx(model, required(model))))
    }

    @Test
    fun `Tuple should render type`() =
        assertEquals("[]interface{}", mapping.Tuple(ctx(ConstrainedTupleModel("test", null, opts(), "", mutableListOf()))))

    @Test
    fun `Array should render type`() {
        val model = ConstrainedArrayModel("test", null, opts(), "", ConstrainedStringModel("test", null, opts(), "string"))
        assertEquals("[]string", mapping.Array(ctx(model)))
    }

    @Test
    fun `Enum should render the constrained name as type`() {
        val model = ConstrainedEnumModel("test", null, opts(), "", mutableListOf())
        assertEquals(model.name, mapping.Enum(ctx(model)))
    }

    @Test
    fun `Union should render type`() =
        assertEquals("test", mapping.Union(ctx(ConstrainedUnionModel("test", null, opts(), "", mutableListOf()))))

    @Test
    fun `Dictionary should render type`() {
        val model = ConstrainedDictionaryModel(
            "test", null, opts(), "",
            ConstrainedStringModel("test", null, opts(), "string"),
            ConstrainedStringModel("test", null, opts(), "string"),
        )
        assertEquals("map[string]string", mapping.Dictionary(ctx(model)))
    }
}
