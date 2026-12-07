package com.asyncapi.kmp.modelina.generators.dart

import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModelOptions
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import kotlin.test.Test
import kotlin.test.assertEquals

// Port of test/generators/dart/DartRenderer.spec.ts (`MockDartRenderer` -> a real renderer).
class DartRendererTest {
    private val options = DartOptions()
    private val renderer = DartClassRenderer(
        options,
        emptyList(),
        ConstrainedObjectModel("", null, ConstrainedMetaModelOptions(), "", LinkedHashMap()),
        InputMetaModel(),
        DartDependencyManager(options),
    )

    @Test
    fun `renderComments() Should be able to render comments`() =
        assertEquals("/**\n * someComment\n */", renderer.renderComments("someComment"))

    @Test
    fun `renderAnnotation() Should be able to render multiple annotations`() =
        assertEquals("@SomeComment(test=test2)", renderer.renderAnnotation("someComment", mapOf("test" to "test2")))

    @Test
    fun `renderAnnotation() renders no arguments, positional and unnamed values`() {
        assertEquals("@SomeComment", renderer.renderAnnotation("someComment"))
        assertEquals("@SomeComment(1)", renderer.renderAnnotation("someComment", 1L))
        assertEquals("@SomeComment(a=1, 2)", renderer.renderAnnotation("someComment", linkedMapOf("a" to 1L, "" to 2L)))
        assertEquals("@SomeComment()", renderer.renderAnnotation("someComment", emptyMap<String, Any>()))
    }

    @Test
    fun `DartDependencyManager renderImport() imports the model file of the package`() {
        val model = ConstrainedObjectModel("OtherModel", null, ConstrainedMetaModelOptions(), "", LinkedHashMap())
        assertEquals("import 'package:pkg/other_model.dart';", DartDependencyManager(options).renderImport(model, "pkg"))
    }
}
