package com.asyncapi.kmp.modelina.generators.dart

import com.asyncapi.kmp.modelina.constrain.ConstrainContext
import com.asyncapi.kmp.modelina.constrain.constrainMetaModel
import com.asyncapi.kmp.modelina.generators.AbstractGenerator
import com.asyncapi.kmp.modelina.input.InputProcessor
import com.asyncapi.kmp.modelina.metamodel.ConstrainedArrayModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedDictionaryModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumModel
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
 * All the constrained models that do not depend on others to determine the type (every kind but array and
 * dictionary).
 */
private fun isSafeModelType(model: ConstrainedMetaModel): Boolean =
    model !is ConstrainedArrayModel && model !is ConstrainedDictionaryModel

/**
 * Generator for Dart: objects become classes, enums `enum`s; other root models are not rendered (warning, empty
 * output).
 *
 * Upstream: src/generators/dart/DartGenerator.ts. `getDartOptions`/`mergePartialAndDefault` -> data class
 * defaults; the per-call dependency manager is an explicit parameter (D21); `renderClass`/`renderEnum` folded into
 * [render]. File output: [generateToFiles] (upstream `DartFileGenerator`).
 */
public class DartGenerator @JvmOverloads constructor(
    options: DartOptions = DartOptions(),
    inputProcessor: InputProcessor = InputProcessor(),
) : AbstractGenerator<DartOptions, DartPreset, DartDependencyManager, DartCompleteModelOptions>(
    "Dart",
    options,
    inputProcessor,
) {
    /** [generateCompleteModels] with default complete-model options (package `AsyncapiModels`). */
    public fun generateCompleteModels(input: Any?): List<OutputModel> =
        generateCompleteModels(input, DartCompleteModelOptions())

    /** [generateToFiles] with default complete-model options. */
    public fun generateToFiles(input: Any?, outputDirectory: String): List<OutputModel> =
        generateToFiles(input, outputDirectory, DartCompleteModelOptions())

    /** Upstream: src/generators/dart/DartFileGenerator.ts. */
    override fun outputFileName(modelName: String): String = "$modelName.dart"

    override fun defaultDependencyManager(): DartDependencyManager = DartDependencyManager(options)

    override fun splitMetaModel(model: MetaModel): List<MetaModel> =
        split(model, SplitOptions(splitEnum = true, splitObject = true))

    override fun constrainToMetaModel(model: MetaModel, dependencyManager: DartDependencyManager): ConstrainedMetaModel =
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
     * appropriately: the imports of the referenced models from [DartCompleteModelOptions.packageName], then the
     * dependencies, then the model.
     *
     * @throws IllegalArgumentException if the package name is a reserved Dart keyword
     */
    override fun renderCompleteModel(
        model: ConstrainedMetaModel,
        inputModel: InputMetaModel,
        completeOptions: DartCompleteModelOptions,
        dependencyManager: DartDependencyManager,
    ): RenderOutput {
        val packageName = completeOptions.packageName
        require(!isReservedDartKeyword(packageName)) {
            "You cannot use reserved Dart keyword ($packageName) as package name, please use another."
        }
        val outputModel = render(model, inputModel, dependencyManager)
        val modelDependencies = dependencyManager.renderAllModelDependencies(model, packageName)
        // upstream template literal indentation kept (generated output, D20)
        val outputContent =
            "$modelDependencies\n      ${outputModel.dependencies.joinToString("\n")}\n      ${outputModel.result}"
        return RenderOutput(outputContent, outputModel.renderedName, outputModel.dependencies)
    }

    /** Render a scattered model, where the source code and library and model dependencies are separated. */
    override fun render(
        model: ConstrainedMetaModel,
        inputModel: InputMetaModel,
        dependencyManager: DartDependencyManager,
    ): RenderOutput {
        val result = when (model) {
            is ConstrainedObjectModel ->
                DartClassRenderer(options, presetsFor { it.classPreset }, model, inputModel, dependencyManager).runSelfPreset()
            is ConstrainedEnumModel ->
                DartEnumRenderer(options, presetsFor { it.enumPreset }, model, inputModel, dependencyManager).runSelfPreset()
            else -> {
                options.logger.warn("Dart generator, cannot generate this type of model, ${model.name}")
                return RenderOutput("", "", emptyList())
            }
        }
        return RenderOutput(result, model.name, dependencyManager.dependencies)
    }
}
