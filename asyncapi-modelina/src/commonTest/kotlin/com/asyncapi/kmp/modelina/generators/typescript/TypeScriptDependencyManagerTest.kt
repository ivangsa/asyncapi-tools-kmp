package com.asyncapi.kmp.modelina.generators.typescript

import com.asyncapi.kmp.modelina.metamodel.ConstrainedAnyModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModelOptions
import kotlin.test.Test
import kotlin.test.assertEquals

// Port of test/generators/typescript/TypeScriptDependencyManager.spec.ts (+ CJS, exports).
class TypeScriptDependencyManagerTest {
    private val model = ConstrainedAnyModel("Model", null, ConstrainedMetaModelOptions(), "")
    private val cjs = TypeScriptDependencyManager(TypeScriptOptions(moduleSystem = TsModuleSystem.CJS))
    private val esm = TypeScriptDependencyManager(TypeScriptOptions())

    @Test
    fun `renderDependency() Should be able to render dependency`() =
        assertEquals("import someComment from 'someComment2';", esm.renderDependency("someComment", "someComment2"))

    @Test
    fun `renderDependency() renders CJS require`() =
        assertEquals("const someComment = require('someComment2');", cjs.renderDependency("someComment", "someComment2"))

    @Test
    fun `addTypeScriptDependency() adds unique dependencies`() {
        val manager = TypeScriptDependencyManager(TypeScriptOptions())
        manager.addTypeScriptDependency("a", "b")
        manager.addTypeScriptDependency("a", "b")
        assertEquals(listOf("import a from 'b';"), manager.dependencies)
    }

    @Test
    fun `renderCompleteModelDependencies() named and default`() {
        assertEquals("import {Model} from './Model';", esm.renderCompleteModelDependencies(model, TsExportType.NAMED))
        assertEquals("const Model = require('./Model');", cjs.renderCompleteModelDependencies(model, TsExportType.DEFAULT))
    }

    @Test
    fun `renderExport() per module system and export type`() {
        assertEquals("export default Model;\n", esm.renderExport(model, TsExportType.DEFAULT))
        assertEquals("export { Model };", esm.renderExport(model, TsExportType.NAMED))
        assertEquals("module.exports = Model;", cjs.renderExport(model, TsExportType.DEFAULT))
        assertEquals("exports.Model = Model;", cjs.renderExport(model, TsExportType.NAMED))
    }
}
