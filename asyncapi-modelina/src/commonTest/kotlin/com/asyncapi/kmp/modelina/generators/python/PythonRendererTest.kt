package com.asyncapi.kmp.modelina.generators.python

import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModelOptions
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import kotlin.test.Test
import kotlin.test.assertEquals

// Port of test/generators/python/PythonRenderer.spec.ts and PythonDependencyManager.spec.ts
// (`MockPythonRenderer` -> a real renderer).
class PythonRendererTest {
    private val options = PythonOptions()
    private val renderer = PythonClassRenderer(
        options,
        emptyList(),
        ConstrainedObjectModel("", null, ConstrainedMetaModelOptions(), "", LinkedHashMap()),
        InputMetaModel(),
        PythonDependencyManager(options),
    )

    @Test
    fun `renderComments() Should be able to render comments`() =
        assertEquals("\"\"\"\nsomeComment\n\"\"\"", renderer.renderComments("someComment"))

    @Test
    fun `renderComments() Should be able to render multiple comments`() =
        assertEquals("\"\"\"\nsomeComment\nsomeComment\n\"\"\"", renderer.renderComments(listOf("someComment", "someComment")))

    private fun dependencies(vararg dependencies: String) =
        PythonDependencyManager(options, dependencies.toMutableList()).renderDependencies()

    @Test
    fun `PythonDependencyManager renderDependencies() should render simple dependency`() =
        assertEquals(listOf("import json"), dependencies("import json"))

    @Test
    fun `PythonDependencyManager renderDependencies() should render unique dependency`() =
        assertEquals(listOf("from x import y, y2, y_2"), dependencies("from x import y", "from x import y2", "from x import y_2"))

    @Test
    fun `PythonDependencyManager renderDependencies() should render __future__ dependency first`() = assertEquals(
        listOf("from __future__ import y", "from x import y"),
        dependencies("from x import y", "from __future__ import y"),
    )

    @Test
    fun `PythonDependencyManager renderDependency() imports the model module of the package`() {
        val model = ConstrainedObjectModel("ObjProperty", null, ConstrainedMetaModelOptions(), "", LinkedHashMap())
        assertEquals("from pkg.obj_property import ObjProperty", PythonDependencyManager(options).renderDependency(model, "pkg"))
    }
}
