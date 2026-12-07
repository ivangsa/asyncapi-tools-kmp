package com.asyncapi.kmp.modelina.generators.python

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

// Port of test/generators/python/PythonConstrainer.spec.ts.
class PythonConstrainerTest {
    private val mapping = PythonDefaultTypeMapping
    private val options = PythonOptions()

    private fun <T : ConstrainedMetaModel> ctx(model: T, dependencyManager: PythonDependencyManager = PythonDependencyManager(options)) =
        TypeContext(constrainedModel = model, options = options, dependencyManager = dependencyManager)

    private fun opts() = ConstrainedMetaModelOptions()
    private fun string(type: String) = ConstrainedStringModel("test", null, opts(), type)

    @Test
    fun `ObjectModel should render the constrained name as type`() {
        val model = ConstrainedObjectModel("test", null, opts(), "", LinkedHashMap())
        assertEquals(model.name, mapping.Object(ctx(model)))
    }

    @Test
    fun `Reference should render the constrained name as type with import`() {
        val model = ConstrainedReferenceModel("test", null, opts(), "", ConstrainedAnyModel("test", null, opts(), ""))
        assertEquals(model.name, mapping.Reference(ctx(model)))
    }

    @Test
    fun `Any should render type`() {
        val dependencyManager = PythonDependencyManager(options)
        assertEquals("Any", mapping.Any(ctx(ConstrainedAnyModel("test", null, opts(), ""), dependencyManager)))
        assertEquals(listOf("from typing import Any"), dependencyManager.dependencies)
    }

    @Test
    fun `Float should render type`() = assertEquals("float", mapping.Float(ctx(ConstrainedFloatModel("test", null, opts(), ""))))

    @Test
    fun `Integer should render type`() = assertEquals("int", mapping.Integer(ctx(ConstrainedIntegerModel("test", null, opts(), ""))))

    @Test
    fun `String should render type`() = assertEquals("str", mapping.String(ctx(string(""))))

    @Test
    fun `Boolean should render type`() = assertEquals("bool", mapping.Boolean(ctx(ConstrainedBooleanModel("test", null, opts(), ""))))

    @Test
    fun `Tuple should render type`() {
        val model = ConstrainedTupleModel("test", null, opts(), "", mutableListOf(ConstrainedTupleValueModel(0, string("str"))))
        assertEquals("tuple[str]", mapping.Tuple(ctx(model)))
    }

    @Test
    fun `Tuple should render multiple tuple types`() {
        val stringModel = string("str")
        val model = ConstrainedTupleModel(
            "test", null, opts(), "",
            mutableListOf(ConstrainedTupleValueModel(0, stringModel), ConstrainedTupleValueModel(1, stringModel)),
        )
        assertEquals("tuple[str, str]", mapping.Tuple(ctx(model)))
    }

    @Test
    fun `Array should render type`() {
        val dependencyManager = PythonDependencyManager(options)
        assertEquals("List[str]", mapping.Array(ctx(ConstrainedArrayModel("test", null, opts(), "", string("str")), dependencyManager)))
        assertEquals(listOf("from typing import List"), dependencyManager.dependencies)
    }

    @Test
    fun `Enum should render the constrained name as type`() {
        val model = ConstrainedEnumModel("Test", null, opts(), "", mutableListOf())
        assertEquals(model.name, mapping.Enum(ctx(model)))
    }

    @Test
    fun `Union should render type`() =
        assertEquals("Union[str]", mapping.Union(ctx(ConstrainedUnionModel("test", null, opts(), "", mutableListOf(string("str"))))))

    @Test
    fun `Union should render multiple types`() = assertEquals(
        "Union[str, str2]",
        mapping.Union(ctx(ConstrainedUnionModel("test", null, opts(), "", mutableListOf(string("str"), string("str2"))))),
    )

    @Test
    fun `Union should render unique types`() = assertEquals(
        "Union[str]",
        mapping.Union(ctx(ConstrainedUnionModel("test", null, opts(), "", mutableListOf(string("str"), string("str"))))),
    )

    @Test
    fun `Dictionary should render type`() {
        val model = ConstrainedDictionaryModel("test", null, opts(), "", string("str"), string("str2"))
        assertEquals("dict[str, str2]", mapping.Dictionary(ctx(model)))
    }
}
