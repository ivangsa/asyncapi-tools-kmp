package com.asyncapi.kmp.modelina.generators.rust

import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModelOptions
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import kotlin.test.Test
import kotlin.test.assertEquals

// Port of test/generators/rust/RustRenderer.spec.ts (`MockRustRenderer` -> a real renderer).
class RustRendererTest {
    private val options = RustOptions()
    private val renderer = RustStructRenderer(
        options,
        emptyList(),
        ConstrainedObjectModel("", null, ConstrainedMetaModelOptions(), "", LinkedHashMap()),
        InputMetaModel(),
        RustDependencyManager(options),
    )

    @Test
    fun `renderComments() Should be able to render comments`() = assertEquals("// someComment", renderer.renderComments("someComment"))

    /** Upstream's array, enum and object models over the given contents; each must render [expected]. */
    private fun assertMacros(
        expected: String,
        tupleModel: ConstrainedMetaModel,
        arrayModel: ConstrainedMetaModel,
        enumModel: ConstrainedMetaModel,
        unionHead: List<ConstrainedMetaModel> = emptyList(),
    ) = with(RustModels) {
        val unionModel = union(*(unionHead + listOf(i32Model, i64Model, boolModel, tupleModel, arrayModel, enumModel)).toTypedArray())
        val objectModel = objectOf(
            "i32Model" to i32Model, "i64Model" to i64Model, "boolProp" to boolModel,
            "tupleModel" to tupleModel, "unionModel" to unionModel, "enumModel" to enumModel,
        )
        for (model in listOf(arrayModel, enumModel, objectModel)) assertEquals("#[derive($expected)]", renderer.renderMacro(model))
    }

    @Test
    fun `renderMacro() Should derive all traits`() = with(RustModels) {
        assertMacros(
            "Clone, Copy, Debug, Deserialize, Eq, Hash, Ord, PartialEq, PartialOrd, Serialize",
            tuple(boolModel, boolModel), array(i32Model), enumOf(i32Model, i32Model),
        )
    }

    @Test
    fun `renderMacro() Should not derive Copy trait`() = with(RustModels) {
        // String does not implement Copy
        assertMacros(
            "Clone, Debug, Deserialize, Eq, Hash, Ord, PartialEq, PartialOrd, Serialize",
            tuple(stringModel, stringModel), array(stringModel), enumOf(stringModel, stringModel), listOf(stringModel),
        )
    }

    @Test
    fun `renderMacro() Should not derive Hash, Eq, Ord traits`() = with(RustModels) {
        // float does not implement Hash, Eq, Ord
        assertMacros(
            "Clone, Copy, Debug, Deserialize, PartialEq, PartialOrd, Serialize",
            tuple(f32Model, f64Model), array(f64Model), enumOf(f64Model, f32Model),
        )
    }

    @Test
    fun `renderMacro() Should not derive Hash, Copy, PartialOrd, Ord traits`() = with(RustModels) {
        // dict (HashMap) does not implement Copy, PartialOrd, Ord
        val dictModel = dict(i32Model, i64Model)
        assertMacros(
            "Clone, Debug, Deserialize, Eq, PartialEq, Serialize",
            tuple(boolModel, boolModel), array(dictModel), enumOf(i32Model, dictModel),
        )
    }

    @Test
    fun `renderMacro() Should not derive Hash, Copy, PartialOrd, Ord, PartialEq, traits`() = with(RustModels) {
        // dict (HashMap) + float does not implement Copy, PartialOrd, Ord, Eq
        assertMacros(
            "Clone, Debug, Deserialize, PartialEq, Serialize",
            tuple(boolModel, f32Model), array(dict(f32Model, f64Model)), enumOf(f32Model, dict(i32Model, i64Model)),
        )
    }

    @Test
    fun `renderMacro() Should not derive Hash, Copy, PartialOrd, Ord, PartialEq, Eq`() = with(RustModels) {
        // any prevents those traits
        assertMacros(
            "Clone, Debug, Deserialize, PartialEq, Serialize",
            tuple(boolModel, anyModel), array(anyModel), enumOf(i32Model, anyModel),
        )
    }
}
