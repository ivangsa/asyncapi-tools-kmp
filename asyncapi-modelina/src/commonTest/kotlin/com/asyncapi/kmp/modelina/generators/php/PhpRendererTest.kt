package com.asyncapi.kmp.modelina.generators.php

import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModelOptions
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import kotlin.test.Test
import kotlin.test.assertEquals

// Port of test/generators/php/PhpRenderer.spec.ts (`MockPhpRenderer` -> a real renderer).
class PhpRendererTest {
    private val options = PhpOptions()
    private val renderer = PhpClassRenderer(
        options,
        emptyList(),
        ConstrainedObjectModel("", null, ConstrainedMetaModelOptions(), "", LinkedHashMap()),
        InputMetaModel(),
        PhpDependencyManager(options),
    )

    @Test
    fun `renderComments() Should be able to render comments`() =
        assertEquals("* someComment", renderer.renderComments("someComment"))
}
