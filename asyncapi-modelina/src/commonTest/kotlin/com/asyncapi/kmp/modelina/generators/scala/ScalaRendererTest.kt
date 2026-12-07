package com.asyncapi.kmp.modelina.generators.scala

import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModelOptions
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import kotlin.test.Test
import kotlin.test.assertEquals

// Port of test/generators/scala/ScalaRenderer.spec.ts (`MockScalaRenderer` -> a real renderer).
class ScalaRendererTest {
    private val options = ScalaOptions()
    private val renderer = ScalaClassRenderer(
        options,
        emptyList(),
        ConstrainedObjectModel("", null, ConstrainedMetaModelOptions(), "", LinkedHashMap()),
        InputMetaModel(),
        ScalaDependencyManager(options),
    )

    @Test
    fun `renderComments() Should be able to render comments`() =
        assertEquals("/**\n * someComment\n */", renderer.renderComments("someComment"))

    @Test
    fun `renderAnnotation() Should render`() = assertEquals("@someComment", renderer.renderAnnotation("someComment"))

    @Test
    fun `renderAnnotation() Should be able to render multiple values`() = assertEquals(
        "@someComment(test=1, cool=\"story\")",
        renderer.renderAnnotation("someComment", linkedMapOf("test" to 1L, "cool" to "\"story\"")),
    )

    @Test
    fun `renderAnnotation() Should be able to render one value`() =
        assertEquals("@someComment(test=\"test2\")", renderer.renderAnnotation("someComment", mapOf("test" to "\"test2\"")))

    @Test
    fun `renderAnnotation() renders scalars positionally, lists by index, empty maps bare`() {
        assertEquals("@min(1.5)", renderer.renderAnnotation("min", 1.5))
        assertEquals("@a(0=x, 1=2)", renderer.renderAnnotation("a", listOf("x", 2L)))
        assertEquals("@a", renderer.renderAnnotation("a", emptyMap<String, Any?>()))
        assertEquals("@a(v)", renderer.renderAnnotation("a", mapOf("" to "v")))
    }

    @Test
    fun `addDependency() prefixes import`() {
        val dependencyManager = ScalaDependencyManager(ScalaOptions(), mutableListOf())
        dependencyManager.addDependency("java.time._")
        assertEquals(listOf("import java.time._"), dependencyManager.dependencies)
    }
}
