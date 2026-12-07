package com.asyncapi.kmp.modelina.generators.java

import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModelOptions
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import kotlin.test.Test
import kotlin.test.assertEquals

// Port of test/generators/java/JavaRenderer.spec.ts (`MockJavaRenderer` -> a real renderer).
class JavaRendererTest {
    private val options = JavaOptions()
    private val renderer = JavaClassRenderer(
        options,
        emptyList(),
        ConstrainedObjectModel("", null, ConstrainedMetaModelOptions(), "", LinkedHashMap()),
        InputMetaModel(),
        JavaDependencyManager(options),
    )

    @Test
    fun `renderComments() Should be able to render comments`() =
        assertEquals("/**\n * someComment\n */", renderer.renderComments("someComment"))

    @Test
    fun `renderAnnotation() Should be able to render multiple annotations`() =
        assertEquals("@SomeComment(test=test2)", renderer.renderAnnotation("someComment", mapOf("test" to "test2")))

    @Test
    fun `renderStringLiteral() Should be able to render string literal with special characters`() = assertEquals(
        "\"this is a \\\"literal\\\" string with 'special' characters: \\\\a\\n\\t\\\\b\"",
        renderer.renderStringLiteral("this is a \"literal\" string with 'special' characters: \\a\n\t\\b"),
    )
}
