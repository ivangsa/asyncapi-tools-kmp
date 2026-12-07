package com.asyncapi.kmp.modelina.generators.php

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
import kotlin.test.Test
import kotlin.test.assertEquals

// Port of test/generators/php/PhpConstrainer.spec.ts.
class PhpConstrainerTest {
    private val mapping = PhpDefaultTypeMapping
    private val options = PhpOptions()

    private fun <T : ConstrainedMetaModel> ctx(model: T) =
        TypeContext(constrainedModel = model, options = options, dependencyManager = PhpDependencyManager(options))

    private fun opts() = ConstrainedMetaModelOptions()
    private fun string(type: String) = ConstrainedStringModel("test", null, opts(), type)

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
    fun `Any should render type`() = assertEquals("mixed", mapping.Any(ctx(ConstrainedAnyModel("test", null, opts(), ""))))

    @Test
    fun `Float should render type`() = assertEquals("float", mapping.Float(ctx(ConstrainedFloatModel("test", null, opts(), ""))))

    @Test
    fun `Integer should render type`() = assertEquals("int", mapping.Integer(ctx(ConstrainedIntegerModel("test", null, opts(), ""))))

    @Test
    fun `String should render type`() = assertEquals("string", mapping.String(ctx(string(""))))

    @Test
    fun `Boolean should render type`() = assertEquals("bool", mapping.Boolean(ctx(ConstrainedBooleanModel("test", null, opts(), ""))))

    @Test
    fun `Tuple should render type`() {
        val model = ConstrainedTupleModel("test", null, opts(), "", mutableListOf(ConstrainedTupleValueModel(0, string("String"))))
        assertEquals("mixed", mapping.Tuple(ctx(model)))
    }

    @Test
    fun `Tuple should render multiple tuple types`() {
        val stringModel = string("String")
        val model = ConstrainedTupleModel(
            "test", null, opts(), "",
            mutableListOf(ConstrainedTupleValueModel(0, stringModel), ConstrainedTupleValueModel(1, stringModel)),
        )
        assertEquals("mixed", mapping.Tuple(ctx(model)))
    }

    @Test
    fun `Array should render type`() =
        assertEquals("array", mapping.Array(ctx(ConstrainedArrayModel("test", null, opts(), "", string("String")))))

    @Test
    fun `Enum should render the constrained name as type`() {
        val model = ConstrainedEnumModel("Test", null, opts(), "", mutableListOf())
        assertEquals(model.name, mapping.Enum(ctx(model)))
    }

    @Test
    fun `Union should render type`() =
        assertEquals("mixed", mapping.Union(ctx(ConstrainedUnionModel("test", null, opts(), "", mutableListOf(string("str"))))))

    @Test
    fun `Union should render multiple types`() = assertEquals(
        "mixed",
        mapping.Union(ctx(ConstrainedUnionModel("test", null, opts(), "", mutableListOf(string("str"), string("str"))))),
    )

    @Test
    fun `Dictionary should render type`() {
        val model = ConstrainedDictionaryModel("test", null, opts(), "", string("str"), string("str"))
        assertEquals("mixed", mapping.Dictionary(ctx(model)))
    }
}
