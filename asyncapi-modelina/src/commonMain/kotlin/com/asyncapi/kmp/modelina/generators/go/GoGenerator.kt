package com.asyncapi.kmp.modelina.generators.go

import com.asyncapi.kmp.modelina.constrain.ConstrainContext
import com.asyncapi.kmp.modelina.constrain.constrainMetaModel
import com.asyncapi.kmp.modelina.generators.AbstractGenerator
import com.asyncapi.kmp.modelina.input.InputProcessor
import com.asyncapi.kmp.modelina.metamodel.ConstrainedArrayModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedDictionaryModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedUnionModel
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import com.asyncapi.kmp.modelina.metamodel.MetaModel
import com.asyncapi.kmp.modelina.metamodel.OutputModel
import com.asyncapi.kmp.modelina.metamodel.RenderOutput
import com.asyncapi.kmp.modelina.split.SplitOptions
import com.asyncapi.kmp.modelina.split.split
import com.asyncapi.kmp.modelina.util.FormatHelpers
import kotlin.jvm.JvmOverloads

/** All the constrained models that do not depend on others to determine the type (all but union, array, dictionary). */
private fun isSafeModelType(model: ConstrainedMetaModel): Boolean =
    model !is ConstrainedUnionModel && model !is ConstrainedArrayModel && model !is ConstrainedDictionaryModel

/**
 * Generator for Go: objects become `struct`s, enums `uint` types with constants, unions `struct`s embedding their
 * members (`interface`s for discriminated unions of objects); other root models are not rendered (warning, empty
 * output).
 *
 * Upstream: src/generators/go/GoGenerator.ts. `getGoOptions`/`mergePartialAndDefault` -> data class defaults; the
 * per-call dependency manager is an explicit parameter (D21). File output: [generateToFiles] (upstream `GoFileGenerator`).
 */
public class GoGenerator @JvmOverloads constructor(
    options: GoOptions = GoOptions(),
    inputProcessor: InputProcessor = InputProcessor(),
) : AbstractGenerator<GoOptions, GoPreset, GoDependencyManager, GoCompleteModelOptions>("Go", options, inputProcessor) {
    /** [generateCompleteModels] with default complete-model options (package `AsyncapiModels`). */
    public fun generateCompleteModels(input: Any?): List<OutputModel> =
        generateCompleteModels(input, GoCompleteModelOptions())

    /** [generateToFiles] with default complete-model options. */
    public fun generateToFiles(input: Any?, outputDirectory: String): List<OutputModel> =
        generateToFiles(input, outputDirectory, GoCompleteModelOptions())

    /** Upstream: src/generators/go/GoFileGenerator.ts. */
    override fun outputFileName(modelName: String): String = "${FormatHelpers.toSnakeCase(modelName)}.go"

    override fun defaultDependencyManager(): GoDependencyManager = GoDependencyManager(options)

    override fun splitMetaModel(model: MetaModel): List<MetaModel> =
        split(model, SplitOptions(splitEnum = true, splitObject = true, splitUnion = true))

    override fun constrainToMetaModel(model: MetaModel, dependencyManager: GoDependencyManager): ConstrainedMetaModel =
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
     * appropriately: a leading newline, the package clause, then the `import` block (if any).
     */
    override fun renderCompleteModel(
        model: ConstrainedMetaModel,
        inputModel: InputMetaModel,
        completeOptions: GoCompleteModelOptions,
        dependencyManager: GoDependencyManager,
    ): RenderOutput {
        val outputModel = render(model, inputModel, dependencyManager)
        // upstream layout kept: two spaces after `(`, only the first import indented
        val importCode = if (outputModel.dependencies.isEmpty()) {
            ""
        } else {
            "import (  \n  ${outputModel.dependencies.joinToString("\n") { "\"$it\"" }}\n)"
        }
        val outputContent = "\npackage ${completeOptions.packageName}\n$importCode\n${outputModel.result}"
        return RenderOutput(outputContent, outputModel.renderedName, outputModel.dependencies)
    }

    /** Render a scattered model, where the source code and library and model dependencies are separated. */
    override fun render(
        model: ConstrainedMetaModel,
        inputModel: InputMetaModel,
        dependencyManager: GoDependencyManager,
    ): RenderOutput {
        val result = when (model) {
            is ConstrainedObjectModel ->
                GoStructRenderer(options, presetsFor { it.struct }, model, inputModel, dependencyManager).runSelfPreset()
            is ConstrainedEnumModel ->
                GoEnumRenderer(options, presetsFor { it.enum }, model, inputModel, dependencyManager).runSelfPreset()
            is ConstrainedUnionModel ->
                GoUnionRenderer(options, presetsFor { it.union }, model, inputModel, dependencyManager).runSelfPreset()
            else -> {
                options.logger.warn("Go generator, cannot generate this type of model, ${model.name}")
                return RenderOutput("", "", emptyList())
            }
        }
        // The dependency list itself, like upstream (a shared dependency manager keeps collecting into it).
        return RenderOutput(result, model.name, dependencyManager.dependencies)
    }
}
