package com.asyncapi.kmp.modelina.generators.typescript

import com.asyncapi.kmp.modelina.constrain.ConstrainContext
import com.asyncapi.kmp.modelina.constrain.constrainMetaModel
import com.asyncapi.kmp.modelina.generators.AbstractGenerator
import com.asyncapi.kmp.modelina.input.InputProcessor
import com.asyncapi.kmp.modelina.metamodel.ConstrainedAnyModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedBooleanModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedFloatModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedIntegerModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedReferenceModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedStringModel
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import com.asyncapi.kmp.modelina.metamodel.MetaModel
import com.asyncapi.kmp.modelina.metamodel.OutputModel
import com.asyncapi.kmp.modelina.metamodel.RenderOutput
import com.asyncapi.kmp.modelina.split.SplitOptions
import com.asyncapi.kmp.modelina.split.split
import kotlin.jvm.JvmOverloads

/**
 * All the constrained models that do not depend on others to determine the type.
 */
private fun isSafeModelType(model: ConstrainedMetaModel): Boolean =
    model is ConstrainedAnyModel || model is ConstrainedBooleanModel || model is ConstrainedFloatModel ||
        model is ConstrainedIntegerModel || model is ConstrainedStringModel || model is ConstrainedReferenceModel ||
        model is ConstrainedObjectModel || model is ConstrainedEnumModel

/**
 * Generator for TypeScript.
 *
 * Upstream: src/generators/typescript/TypeScriptGenerator.ts. `getOptions`/`mergePartialAndDefault` -> data class
 * defaults; the per-call dependency manager is an explicit parameter (D21).
 */
public class TypeScriptGenerator @JvmOverloads constructor(
    options: TypeScriptOptions = TypeScriptOptions(),
    inputProcessor: InputProcessor = InputProcessor(),
) : AbstractGenerator<TypeScriptOptions, TypeScriptPreset, TypeScriptDependencyManager, TypeScriptCompleteModelOptions>(
    "TypeScript",
    options,
    inputProcessor,
) {
    /** [generateCompleteModels] with default complete-model options (default exports). */
    public fun generateCompleteModels(input: Any?): List<OutputModel> =
        generateCompleteModels(input, TypeScriptCompleteModelOptions())

    /** [generateToFiles] with default complete-model options. */
    public fun generateToFiles(input: Any?, outputDirectory: String): List<OutputModel> =
        generateToFiles(input, outputDirectory, TypeScriptCompleteModelOptions())

    /** Upstream: src/generators/typescript/TypeScriptFileGenerator.ts. */
    override fun outputFileName(modelName: String): String = "$modelName.ts"

    override fun defaultDependencyManager(): TypeScriptDependencyManager = TypeScriptDependencyManager(options)

    override fun splitMetaModel(model: MetaModel): List<MetaModel> =
        //These are the models that we have separate renderers for
        split(model, SplitOptions(splitEnum = true, splitObject = true))

    override fun constrainToMetaModel(model: MetaModel, dependencyManager: TypeScriptDependencyManager): ConstrainedMetaModel =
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
     * appropriately.
     */
    override fun renderCompleteModel(
        model: ConstrainedMetaModel,
        inputModel: InputMetaModel,
        completeOptions: TypeScriptCompleteModelOptions,
        dependencyManager: TypeScriptDependencyManager,
    ): RenderOutput {
        val outputModel = render(model, inputModel, dependencyManager)
        //Create the correct model dependency imports
        val modelDependencyImports = model.getNearestDependencies().map {
            dependencyManager.renderCompleteModelDependencies(it, completeOptions.exportType)
        }
        val modelExport = dependencyManager.renderExport(model, completeOptions.exportType)
        val modelCode = "${outputModel.result}\n$modelExport"
        val outputContent = "${(modelDependencyImports + outputModel.dependencies).joinToString("\n")}\n$modelCode"
        return RenderOutput(outputContent, outputModel.renderedName, outputModel.dependencies)
    }

    /** Render any constrained model to code based on its kind. */
    override fun render(
        model: ConstrainedMetaModel,
        inputModel: InputMetaModel,
        dependencyManager: TypeScriptDependencyManager,
    ): RenderOutput {
        val result = when (model) {
            is ConstrainedObjectModel -> if (options.modelType == TsModelType.INTERFACE) {
                TsInterfaceRenderer(options, presetsFor { it.interfacePreset }, model, inputModel, dependencyManager).runSelfPreset()
            } else {
                TsClassRenderer(options, presetsFor { it.classPreset }, model, inputModel, dependencyManager).runSelfPreset()
            }
            is ConstrainedEnumModel ->
                TsEnumRenderer(options, presetsFor { it.enumPreset }, model, inputModel, dependencyManager).runSelfPreset()
            else -> TsTypeRenderer(options, presetsFor { it.typePreset }, model, inputModel, dependencyManager).runSelfPreset()
        }
        // The dependency list itself, like upstream (a shared dependency manager keeps collecting into it).
        return RenderOutput(result, model.name, dependencyManager.dependencies)
    }
}
