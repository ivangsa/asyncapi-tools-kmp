package com.asyncapi.kmp.modelina.generators.kotlin

import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModelOptions
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import kotlin.test.Test
import kotlin.test.assertEquals

// Port of test/generators/kotlin/KotlinRenderer.spec.ts and KotlinDependencyManager.spec.ts
// (`MockKotlinRenderer` -> a real renderer).
class KotlinRendererTest {
    private val options = KotlinOptions()
    private val renderer = KotlinClassRenderer(
        options,
        emptyList(),
        ConstrainedObjectModel("", null, ConstrainedMetaModelOptions(), "", LinkedHashMap()),
        InputMetaModel(),
        KotlinDependencyManager(options),
    )

    @Test
    fun `renderComments() Should be able to render comments`() =
        assertEquals("/**\n * someComment\n */", renderer.renderComments("someComment"))

    @Test
    fun `renderAnnotation() Should render`() = assertEquals("@SomeComment", renderer.renderAnnotation("someComment"))

    @Test
    fun `renderAnnotation() Should be able to render multiple values`() = assertEquals(
        "@SomeComment(test=1, cool=\"story\")",
        renderer.renderAnnotation("someComment", linkedMapOf("test" to 1L, "cool" to "\"story\"")),
    )

    @Test
    fun `renderAnnotation() Should be able to render one value`() =
        assertEquals("@SomeComment(test=\"test2\")", renderer.renderAnnotation("someComment", mapOf("test" to "\"test2\"")))

    @Test
    fun `renderAnnotation() Should be able to use different prefixes`() {
        assertEquals("@get:SomeComment", renderer.renderAnnotation("someComment", null, KotlinAnnotationTarget.GET))
        assertEquals("@field:SomeComment", renderer.renderAnnotation("someComment", null, KotlinAnnotationTarget.FIELD))
        assertEquals("@param:SomeComment", renderer.renderAnnotation("someComment", null, KotlinAnnotationTarget.PARAM))
    }

    @Test
    fun `renderAnnotation() renders a scalar as positional argument`() =
        assertEquals("@get:Min(1.5)", renderer.renderAnnotation("min", 1.5, KotlinAnnotationTarget.GET))

    @Test
    fun `addDependency() Should be able to render dependency`() {
        val dependencyManager = KotlinDependencyManager(KotlinOptions(), mutableListOf())
        dependencyManager.addDependency("javax.validation.*")
        assertEquals(listOf("import javax.validation.*"), dependencyManager.dependencies)
    }
}
