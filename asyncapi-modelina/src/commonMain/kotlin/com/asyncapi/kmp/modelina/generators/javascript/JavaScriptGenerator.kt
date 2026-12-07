package com.asyncapi.kmp.modelina.generators.javascript

import com.asyncapi.kmp.modelina.constrain.ConstrainContext
import com.asyncapi.kmp.modelina.constrain.constrainMetaModel
import com.asyncapi.kmp.modelina.generators.AbstractGenerator
import com.asyncapi.kmp.modelina.input.InputProcessor
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import com.asyncapi.kmp.modelina.metamodel.MetaModel
import com.asyncapi.kmp.modelina.metamodel.OutputModel
import com.asyncapi.kmp.modelina.metamodel.RenderOutput
import com.asyncapi.kmp.modelina.split.SplitOptions
import com.asyncapi.kmp.modelina.split.split
import kotlin.jvm.JvmOverloads

/**
 * Generator for JavaScript: objects become `class`es; other root models are not rendered (warning, empty output).
 *
 * Upstream: src/generators/javascript/JavaScriptGenerator.ts. `getJavaScriptOptions`/`mergePartialAndDefault` ->
 * data class defaults; the per-call dependency manager is an explicit parameter (D21). All constrained model types
 * are safe (upstream `SAFE_MODEL_TYPES`: types are `""`). File output: [generateToFiles] (upstream `JavaScriptFileGenerator`).
 */
public class JavaScriptGenerator @JvmOverloads constructor(
    options: JavaScriptOptions = JavaScriptOptions(),
    inputProcessor: InputProcessor = InputProcessor(),
) : AbstractGenerator<JavaScriptOptions, JavaScriptPreset, JavaScriptDependencyManager, JavaScriptCompleteModelOptions>(
    "JavaScript",
    options,
    inputProcessor,
) {
    /** [generateCompleteModels] with default complete-model options. */
    public fun generateCompleteModels(input: Any?): List<OutputModel> =
        generateCompleteModels(input, JavaScriptCompleteModelOptions())

    /** [generateToFiles] with default complete-model options. */
    public fun generateToFiles(input: Any?, outputDirectory: String): List<OutputModel> =
        generateToFiles(input, outputDirectory, JavaScriptCompleteModelOptions())

    /** Upstream: src/generators/javascript/JavaScriptFileGenerator.ts. */
    override fun outputFileName(modelName: String): String = "$modelName.js"

    override fun defaultDependencyManager(): JavaScriptDependencyManager = JavaScriptDependencyManager(options)

    override fun splitMetaModel(model: MetaModel): List<MetaModel> =
        //These are the models that we have separate renderers for
        split(model, SplitOptions(splitObject = true))

    override fun constrainToMetaModel(model: MetaModel, dependencyManager: JavaScriptDependencyManager): ConstrainedMetaModel =
        constrainMetaModel(
            options.typeMapping,
            options.constraints,
            ConstrainContext(
                metaModel = model,
                //This is just a placeholder, it will be constrained within the function
                constrainedName = "",
                options = options,
                dependencyManager = dependencyManager,
            ),
            { true },
            options.logger,
        )

    /**
     * Render a complete model result where the model code, library and model dependencies are all bundled
     * appropriately: imports, a blank line, the model and its default export.
     */
    override fun renderCompleteModel(
        model: ConstrainedMetaModel,
        inputModel: InputMetaModel,
        completeOptions: JavaScriptCompleteModelOptions,
        dependencyManager: JavaScriptDependencyManager,
    ): RenderOutput {
        val outputModel = render(model, inputModel, dependencyManager)
        //Ensure model dependencies have their rendered name
        val modelDependencyImports = model.getNearestDependencies().map {
            dependencyManager.renderDependency(it.name, "./${it.name}")
        }
        val modelCode = when (options.moduleSystem) {
            JsModuleSystem.CJS -> "${outputModel.result}\nmodule.exports = ${outputModel.renderedName};"
            JsModuleSystem.ESM -> "${outputModel.result}\nexport default ${outputModel.renderedName};\n"
        }
        val outputContent = "${(modelDependencyImports + outputModel.dependencies).joinToString("\n")}\n\n$modelCode"
        return RenderOutput(outputContent, outputModel.renderedName, outputModel.dependencies)
    }

    /** Render a scattered model, where the source code and library and model dependencies are separated. */
    override fun render(
        model: ConstrainedMetaModel,
        inputModel: InputMetaModel,
        dependencyManager: JavaScriptDependencyManager,
    ): RenderOutput {
        if (model !is ConstrainedObjectModel) {
            options.logger.warn("JS generator, cannot generate model for '${model.name}'")
            return RenderOutput("", "", emptyList())
        }
        val result = JsClassRenderer(options, presetsFor { it.classPreset }, model, inputModel, dependencyManager).runSelfPreset()
        // The dependency list itself, like upstream (a shared dependency manager keeps collecting into it).
        return RenderOutput(result, model.name, dependencyManager.dependencies)
    }
}
