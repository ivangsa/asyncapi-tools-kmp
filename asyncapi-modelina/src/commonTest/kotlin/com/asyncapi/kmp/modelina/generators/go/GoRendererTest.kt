package com.asyncapi.kmp.modelina.generators.go

import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModelOptions
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import com.asyncapi.kmp.modelina.testing.SnapFile
import com.asyncapi.kmp.modelina.testing.assertMatchesSnapshot
import kotlin.test.Test

// Port of test/generators/go/GoRenderer.spec.ts (`MockGoRenderer` -> a real renderer).
class GoRendererTest {
    private val snap = SnapFile.upstream("generators/go/__snapshots__/GoRenderer.spec.ts.snap")
    private val options = GoOptions()
    private val renderer = GoStructRenderer(
        options,
        emptyList(),
        ConstrainedObjectModel("", null, ConstrainedMetaModelOptions(), "", LinkedHashMap()),
        InputMetaModel(),
        GoDependencyManager(options),
    )

    private fun key(name: String) = "GoRenderer renderComments() $name 1"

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
