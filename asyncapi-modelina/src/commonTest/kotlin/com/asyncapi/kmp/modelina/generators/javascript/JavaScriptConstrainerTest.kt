package com.asyncapi.kmp.modelina.generators.javascript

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
import com.asyncapi.kmp.modelina.metamodel.ConstrainedUnionModel
import kotlin.test.Test
import kotlin.test.assertEquals

// Port of test/generators/javascript/JavaScriptConstrainer.spec.ts.
class JavaScriptConstrainerTest {
    private val mapping = JavaScriptDefaultTypeMapping
    private val options = JavaScriptOptions()

    private fun <T : ConstrainedMetaModel> ctx(model: T) =
        TypeContext(partOfProperty = null, constrainedModel = model, options = options, dependencyManager = JavaScriptDependencyManager(options))

    private fun opts() = ConstrainedMetaModelOptions()

    @Test
    fun `ObjectModel should have no type`() =
        assertEquals("", mapping.Object(ctx(ConstrainedObjectModel("test", null, opts(), "", LinkedHashMap()))))

    @Test
    fun `Reference should have no type`() {
        val model = ConstrainedReferenceModel("test", null, opts(), "", ConstrainedAnyModel("test", null, opts(), ""))
        assertEquals("", mapping.Reference(ctx(model)))
    }

    @Test
    fun `Any should have no type`() = assertEquals("", mapping.Any(ctx(ConstrainedAnyModel("test", null, opts(), ""))))

    @Test
    fun `Float should have no type`() = assertEquals("", mapping.Float(ctx(ConstrainedFloatModel("test", null, opts(), ""))))

    @Test
    fun `Integer should have no type`() = assertEquals("", mapping.Integer(ctx(ConstrainedIntegerModel("test", null, opts(), ""))))

    @Test
    fun `String should have no type`() = assertEquals("", mapping.String(ctx(ConstrainedStringModel("test", null, opts(), ""))))

    @Test
    fun `Boolean should have no type`() = assertEquals("", mapping.Boolean(ctx(ConstrainedBooleanModel("test", null, opts(), ""))))

    @Test
    fun `Tuple should have no type`() =
        assertEquals("", mapping.Tuple(ctx(ConstrainedTupleModel("test", null, opts(), "", mutableListOf()))))

    @Test
    fun `Array should have no type`() {
        val model = ConstrainedArrayModel("test", null, opts(), "", ConstrainedStringModel("test", null, opts(), "String"))
        assertEquals("", mapping.Array(ctx(model)))
    }

    @Test
    fun `Enum should have no type`() =
        assertEquals("", mapping.Enum(ctx(ConstrainedEnumModel("test", null, opts(), "", mutableListOf()))))

    @Test
    fun `Union should have no type`() =
        assertEquals("", mapping.Union(ctx(ConstrainedUnionModel("test", null, opts(), "", mutableListOf()))))

    @Test
    fun `Dictionary should have no type`() {
        val model = ConstrainedDictionaryModel(
            "test", null, opts(), "",
            ConstrainedStringModel("test", null, opts(), "String"),
            ConstrainedStringModel("test", null, opts(), "String"),
        )
        assertEquals("", mapping.Dictionary(ctx(model)))
    }
}
