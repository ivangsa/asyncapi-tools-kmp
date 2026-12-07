package com.asyncapi.kmp.modelina.generators.csharp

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
import com.asyncapi.kmp.modelina.metamodel.ConstrainedUnionModel
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import com.asyncapi.kmp.modelina.metamodel.MetaModel
import com.asyncapi.kmp.modelina.metamodel.OutputModel
import com.asyncapi.kmp.modelina.metamodel.RenderOutput
import com.asyncapi.kmp.modelina.split.SplitOptions
import com.asyncapi.kmp.modelina.split.split
import com.asyncapi.kmp.modelina.util.FormatHelpers
import kotlin.jvm.JvmOverloads

/**
 * All the constrained models that do not depend on others to determine the type.
 */
private fun isSafeModelType(model: ConstrainedMetaModel): Boolean =
    model is ConstrainedObjectModel || model is ConstrainedReferenceModel || model is ConstrainedAnyModel ||
        model is ConstrainedFloatModel || model is ConstrainedIntegerModel || model is ConstrainedStringModel ||
        model is ConstrainedBooleanModel || model is ConstrainedEnumModel || model is ConstrainedUnionModel

/**
 * Generator for C#.
 *
 * Upstream: src/generators/csharp/CSharpGenerator.ts. `getCSharpOptions`/`mergePartialAndDefault` -> data class
 * defaults; the per-call dependency manager is an explicit parameter (D21). File output: [generateToFiles] (upstream `CSharpFileGenerator`).
 */
public class CSharpGenerator @JvmOverloads constructor(
    options: CSharpOptions = CSharpOptions(),
    inputProcessor: InputProcessor = InputProcessor(),
) : AbstractGenerator<CSharpOptions, CSharpPreset, CSharpDependencyManager, CSharpCompleteModelOptions>(
    "CSharp",
    options,
    inputProcessor,
) {
    /** [generateCompleteModels] with default complete-model options (namespace `Asyncapi.Models`). */
    public fun generateCompleteModels(input: Any?): List<OutputModel> =
        generateCompleteModels(input, CSharpCompleteModelOptions())

    /** [generateToFiles] with default complete-model options. */
    public fun generateToFiles(input: Any?, outputDirectory: String): List<OutputModel> =
        generateToFiles(input, outputDirectory, CSharpCompleteModelOptions())

    /** Upstream: src/generators/csharp/CSharpFileGenerator.ts. */
    override fun outputFileName(modelName: String): String = "$modelName.cs"

    override fun defaultDependencyManager(): CSharpDependencyManager = CSharpDependencyManager(options)

    override fun splitMetaModel(model: MetaModel): List<MetaModel> =
        //These are the models that we have separate renderers for
        split(model, SplitOptions(splitEnum = true, splitObject = true))

    override fun constrainToMetaModel(model: MetaModel, dependencyManager: CSharpDependencyManager): ConstrainedMetaModel =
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
     * appropriately. For C# the model is placed in [CSharpCompleteModelOptions.namespace].
     *
     * @throws IllegalArgumentException if the namespace is a reserved C# keyword
     */
    override fun renderCompleteModel(
        model: ConstrainedMetaModel,
        inputModel: InputMetaModel,
        completeOptions: CSharpCompleteModelOptions,
        dependencyManager: CSharpDependencyManager,
    ): RenderOutput {
        val namespace = completeOptions.namespace
        require(!isReservedCSharpKeyword(namespace)) {
            "You cannot use reserved CSharp keyword ($namespace) as namespace, please use another."
        }
        val outputModel = render(model, inputModel, dependencyManager)
        val outputDependencies = if (outputModel.dependencies.isEmpty()) "" else "${outputModel.dependencies.joinToString("\n")}\n\n"
        val indentedResult = FormatHelpers.indent(outputModel.result, options.indentation.size, options.indentation.type)
        val outputContent = "$outputDependencies\nnamespace $namespace\n{\n$indentedResult\n}"
        return RenderOutput(outputContent, outputModel.renderedName, outputModel.dependencies)
    }

    /** Render a constrained object (class or record) or enum model; other models render nothing (warning). */
    override fun render(
        model: ConstrainedMetaModel,
        inputModel: InputMetaModel,
        dependencyManager: CSharpDependencyManager,
    ): RenderOutput {
        val result = when (model) {
            is ConstrainedObjectModel -> if (options.modelType == CSharpModelType.RECORD) {
                CSharpRecordRenderer(options, presetsFor { it.recordPreset }, model, inputModel, dependencyManager).runSelfPreset()
            } else {
                CSharpClassRenderer(options, presetsFor { it.classPreset }, model, inputModel, dependencyManager).runSelfPreset()
            }
            is ConstrainedEnumModel ->
                CSharpEnumRenderer(options, presetsFor { it.enumPreset }, model, inputModel, dependencyManager).runSelfPreset()
            else -> {
                options.logger.warn("C# generator, cannot generate this type of model, ${model.name}")
                return RenderOutput("", "", emptyList())
            }
        }
        // The dependency list itself, like upstream (a shared dependency manager keeps collecting into it).
        return RenderOutput(result, model.name, dependencyManager.dependencies)
    }
}
