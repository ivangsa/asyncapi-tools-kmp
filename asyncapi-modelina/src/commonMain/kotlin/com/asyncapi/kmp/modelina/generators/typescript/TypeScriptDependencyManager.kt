package com.asyncapi.kmp.modelina.generators.typescript

import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.render.AbstractDependencyManager
import com.asyncapi.kmp.modelina.render.renderJavaScriptDependency
import kotlin.jvm.JvmOverloads

/** Upstream: src/generators/typescript/TypeScriptDependencyManager.ts */
public class TypeScriptDependencyManager @JvmOverloads constructor(
    public val options: TypeScriptOptions,
    dependencies: MutableList<String> = mutableListOf(),
) : AbstractDependencyManager(dependencies) {
    /** Simple helper function to add a dependency correct based on the module system that the user defines. */
    public fun addTypeScriptDependency(toImport: String, fromModule: String) {
        addDependency(renderDependency(toImport, fromModule))
    }

    /** Simple helper function to render a dependency based on the module system that the user defines. */
    public fun renderDependency(toImport: String, fromModule: String): String =
        renderJavaScriptDependency(toImport, fromModule, options.moduleSystem.name)

    /** Render the model dependencies based on the option. */
    public fun renderCompleteModelDependencies(model: ConstrainedMetaModel, exportType: TsExportType): String {
        val dependencyObject = if (exportType == TsExportType.NAMED) "{${model.name}}" else model.name
        return renderDependency(dependencyObject, "./${model.name}")
    }

    /** Render the exported statement for the model based on the options. */
    public fun renderExport(model: ConstrainedMetaModel, exportType: TsExportType): String =
        when (options.moduleSystem) {
            TsModuleSystem.CJS ->
                if (exportType == TsExportType.DEFAULT) "module.exports = ${model.name};" else "exports.${model.name} = ${model.name};"
            TsModuleSystem.ESM ->
                if (exportType == TsExportType.DEFAULT) "export default ${model.name};\n" else "export { ${model.name} };"
        }
}
