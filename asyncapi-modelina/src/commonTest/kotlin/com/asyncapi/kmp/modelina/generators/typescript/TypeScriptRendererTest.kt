package com.asyncapi.kmp.modelina.generators.typescript

import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModelOptions
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import kotlin.test.Test
import kotlin.test.assertEquals

// Port of test/generators/typescript/TypeScriptRenderer.spec.ts (`MockTypeScriptRenderer` -> a real renderer).
class TypeScriptRendererTest {
    private val options = TypeScriptOptions()
    private val renderer = TsClassRenderer(
        options,
        emptyList(),
        ConstrainedObjectModel("", null, ConstrainedMetaModelOptions(), "", LinkedHashMap()),
        InputMetaModel(),
        TypeScriptDependencyManager(options),
    )

    @Test
    fun `renderComments() Should be able to render comments`() =
        assertEquals("/**\n * someComment\n */", renderer.renderComments("someComment"))

    @Test
    fun `renderComments() breaks lines`() =
        assertEquals("/**\n * a\n * b\n * c\n */", renderer.renderComments(listOf("a\nb", "c")))
}
