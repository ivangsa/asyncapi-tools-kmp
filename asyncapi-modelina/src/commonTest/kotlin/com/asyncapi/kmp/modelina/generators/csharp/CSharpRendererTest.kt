package com.asyncapi.kmp.modelina.generators.csharp

import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModelOptions
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import com.asyncapi.kmp.modelina.testing.SnapFile
import com.asyncapi.kmp.modelina.testing.assertMatchesSnapshot
import kotlin.test.Test

// Port of test/generators/csharp/CSharpRenderer.spec.ts (`MockCSharpRenderer` -> a real renderer).
class CSharpRendererTest {
    private val snap = SnapFile.upstream("generators/csharp/__snapshots__/CSharpRenderer.spec.ts.snap")
    private val options = CSharpOptions()
    private val renderer = CSharpClassRenderer(
        options,
        emptyList(),
        ConstrainedObjectModel("", null, ConstrainedMetaModelOptions(), "", LinkedHashMap()),
        InputMetaModel(),
        CSharpDependencyManager(options),
    )

    private fun key(name: String) = "CSharpRenderer renderComments() $name 1"

    @Test
    fun `renderComments() should render single lines correctly`() =
        assertMatchesSnapshot(snap, key("should render single lines correctly"), renderer.renderComments("test"))

    @Test
    fun `renderComments() should render multiple lines correctly`() =
        assertMatchesSnapshot(snap, key("should render multiple lines correctly"), renderer.renderComments(listOf("test", "test2")))

    @Test
    fun `renderComments() should render no lines`() =
        assertMatchesSnapshot(snap, key("should render no lines"), renderer.renderComments(emptyList()))
}
