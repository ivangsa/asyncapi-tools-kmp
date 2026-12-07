package com.asyncapi.kmp.modelina.generators.python

import com.asyncapi.kmp.modelina.constrain.ConstrainContext
import com.asyncapi.kmp.modelina.constrain.constrainMetaModel
import com.asyncapi.kmp.modelina.generators.AbstractGenerator
import com.asyncapi.kmp.modelina.input.InputProcessor
import com.asyncapi.kmp.modelina.metamodel.ConstrainedArrayModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedDictionaryModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedTupleModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedUnionModel
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import com.asyncapi.kmp.modelina.metamodel.MetaModel
import com.asyncapi.kmp.modelina.metamodel.OutputModel
import com.asyncapi.kmp.modelina.metamodel.RenderOutput
import com.asyncapi.kmp.modelina.split.SplitOptions
import com.asyncapi.kmp.modelina.split.split
import com.asyncapi.kmp.modelina.util.FormatHelpers
import kotlin.jvm.JvmOverloads

/** All the constrained models that do not depend on others to determine the type. */
private fun isSafeModelType(model: ConstrainedMetaModel): Boolean =
    model !is ConstrainedArrayModel && model !is ConstrainedTupleModel &&
        model !is ConstrainedUnionModel && model !is ConstrainedDictionaryModel

/**
 * Generator for Python: objects become classes, enums `Enum` classes; other root models are not rendered (warning,
 * empty output).
 *
 * Upstream: src/generators/python/PythonGenerator.ts. `getPythonOptions`/`mergePartialAndDefault` -> data class
 * defaults; the per-call dependency manager is an explicit parameter (D21); `renderClass`/`renderEnum` folded into
 * [render]. File output: [generateToFiles] (upstream `PythonFileGenerator`).
 */
public class PythonGenerator @JvmOverloads constructor(
    options: PythonOptions = PythonOptions(),
    inputProcessor: InputProcessor = InputProcessor(),
) : AbstractGenerator<PythonOptions, PythonPreset, PythonDependencyManager, PythonCompleteModelOptions>(
    "Python",
    options,
    inputProcessor,
) {
    /** [generateCompleteModels] with default complete-model options (package `asyncapimodels`). */
    public fun generateCompleteModels(input: Any?): List<OutputModel> =
        generateCompleteModels(input, PythonCompleteModelOptions())

    /** [generateToFiles] with default complete-model options. */
    public fun generateToFiles(input: Any?, outputDirectory: String): List<OutputModel> =
        generateToFiles(input, outputDirectory, PythonCompleteModelOptions())

    /** Upstream: src/generators/python/PythonFileGenerator.ts. */
    override fun outputFileName(modelName: String): String = "${FormatHelpers.snakeCase(modelName)}.py"

    override fun defaultDependencyManager(): PythonDependencyManager = PythonDependencyManager(options)

    override fun splitMetaModel(model: MetaModel): List<MetaModel> =
        split(model, SplitOptions(splitEnum = true, splitObject = true))

    override fun constrainToMetaModel(model: MetaModel, dependencyManager: PythonDependencyManager): ConstrainedMetaModel =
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
            ::isSafeModelType,
            options.logger,
        )

    /**
     * Render a complete model result where the model code, library and model dependencies are all bundled
     * appropriately: the imports, then the imports of the referenced models from [PythonCompleteModelOptions.packageName].
     */
    override fun renderCompleteModel(
        model: ConstrainedMetaModel,
        inputModel: InputMetaModel,
        completeOptions: PythonCompleteModelOptions,
        dependencyManager: PythonDependencyManager,
    ): RenderOutput {
        val outputModel = render(model, inputModel, dependencyManager)
        val modelDependencies = model.getNearestDependencies()
            .map { dependencyManager.renderDependency(it, completeOptions.packageName) }
        val outputContent =
            "${outputModel.dependencies.joinToString("\n")}\n${modelDependencies.joinToString("\n")}\n${outputModel.result}"
        return RenderOutput(outputContent, outputModel.renderedName, outputModel.dependencies)
    }

    /** Render a scattered model, where the source code and library and model dependencies are separated. */
    override fun render(
        model: ConstrainedMetaModel,
        inputModel: InputMetaModel,
        dependencyManager: PythonDependencyManager,
    ): RenderOutput {
        val result = when (model) {
            is ConstrainedObjectModel ->
                PythonClassRenderer(options, presetsFor { it.classPreset }, model, inputModel, dependencyManager).runSelfPreset()
            is ConstrainedEnumModel ->
                PythonEnumRenderer(options, presetsFor { it.enumPreset }, model, inputModel, dependencyManager).runSelfPreset()
            else -> {
                options.logger.warn("Python generator, cannot generate this type of model, ${model.name}")
                return RenderOutput("", "", emptyList())
            }
        }
        return RenderOutput(result, model.name, dependencyManager.renderDependencies())
    }
}
