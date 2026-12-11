package com.asyncapi.kmp.modelina.generators.cplusplus

import com.asyncapi.kmp.modelina.constrain.ConstrainContext
import com.asyncapi.kmp.modelina.constrain.constrainMetaModel
import com.asyncapi.kmp.modelina.generators.AbstractGenerator
import com.asyncapi.kmp.modelina.input.AbstractInputProcessor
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

/** All the constrained models that do not depend on others to determine the type (all but tuple, array, union, dictionary). */
private fun isSafeModelType(model: ConstrainedMetaModel): Boolean =
    model !is ConstrainedTupleModel && model !is ConstrainedArrayModel &&
        model !is ConstrainedUnionModel && model !is ConstrainedDictionaryModel

/**
 * Generator for C++: objects become `struct`s, enums `enum class`es; other root models are not rendered (warning,
 * empty output). Complete models are wrapped in [CplusplusOptions.namespace] and `#include` their dependencies.
 *
 * Upstream: src/generators/cplusplus/CplusplusGenerator.ts. `getOptions`/`mergePartialAndDefault` -> data class
 * defaults; the per-call dependency manager is an explicit parameter (D21); the empty
 * `CplusplusRenderCompleteModelOptions` -> `Unit`. `renderClass`/`renderEnum` folded into [render].
 * File output: [generateToFiles] (upstream `CplusplusFileGenerator`).
 */
public class CplusplusGenerator @JvmOverloads constructor(
    options: CplusplusOptions = CplusplusOptions(),
    inputProcessor: InputProcessor = InputProcessor(),
) : AbstractGenerator<CplusplusOptions, CplusplusPreset, CplusplusDependencyManager, Unit>("Cplusplus", options, inputProcessor) {
    /** [generateCompleteModels] (C++ has no complete-model options). */
    public fun generateCompleteModels(input: Any?): List<OutputModel> = generateCompleteModels(input, Unit)

    /** [generateCompleteModelsResolvingRefs] (C++ has no complete-model options). */
    public suspend fun generateCompleteModelsResolvingRefs(input: Any?, baseUri: String = AbstractInputProcessor.DEFAULT_BASE_URI): List<OutputModel> =
        generateCompleteModelsResolvingRefs(input, Unit, baseUri)

    /** [generateToFiles] (C++ has no complete-model options). */
    public fun generateToFiles(input: Any?, outputDirectory: String): List<OutputModel> =
        generateToFiles(input, outputDirectory, Unit)

    /** [generateToFilesResolvingRefs] (C++ has no complete-model options). */
    public suspend fun generateToFilesResolvingRefs(
        input: Any?,
        outputDirectory: String,
        baseUri: String = AbstractInputProcessor.DEFAULT_BASE_URI,
    ): List<OutputModel> = generateToFilesResolvingRefs(input, outputDirectory, Unit, baseUri)

    /** Upstream: src/generators/cplusplus/CplusplusFileGenerator.ts. */
    override fun outputFileName(modelName: String): String = "$modelName.hpp"

    override fun defaultDependencyManager(): CplusplusDependencyManager = CplusplusDependencyManager(options)

    override fun splitMetaModel(model: MetaModel): List<MetaModel> =
        split(model, SplitOptions(splitEnum = true, splitObject = true))

    override fun constrainToMetaModel(model: MetaModel, dependencyManager: CplusplusDependencyManager): ConstrainedMetaModel =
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
     * appropriately: the dependencies, an `#include "<model>.hpp"` per model dependency, then the model in the
     * namespace (always indented by 2).
     *
     * @throws IllegalArgumentException if the namespace is a reserved C++ keyword
     */
    override fun renderCompleteModel(
        model: ConstrainedMetaModel,
        inputModel: InputMetaModel,
        completeOptions: Unit,
        dependencyManager: CplusplusDependencyManager,
    ): RenderOutput {
        val outputModel = render(model, inputModel, dependencyManager)
        val imports = model.getNearestDependencies().joinToString("\n") { "#include \"${it.name}.hpp\"" }
        val formattedOutputResult = FormatHelpers.indent(outputModel.result, 2, options.indentation.type)
        val outputContent = "${outputModel.dependencies.joinToString("\n")}\n$imports\nnamespace ${options.namespace}{\n$formattedOutputResult\n}"
        return RenderOutput(outputContent, outputModel.renderedName, outputModel.dependencies)
    }

    /**
     * Render a scattered model, where the source code and library and model dependencies are separated.
     *
     * @throws IllegalArgumentException if the namespace is a reserved C++ keyword
     */
    override fun render(
        model: ConstrainedMetaModel,
        inputModel: InputMetaModel,
        dependencyManager: CplusplusDependencyManager,
    ): RenderOutput {
        require(!isReservedCplusplusKeyword(options.namespace)) {
            "You cannot use reserved C++ keyword (${options.namespace}) as namespace, please use another."
        }
        val result = when (model) {
            is ConstrainedObjectModel ->
                CplusplusClassRenderer(options, presetsFor { it.classPreset }, model, inputModel, dependencyManager).runSelfPreset()
            is ConstrainedEnumModel ->
                CplusplusEnumRenderer(options, presetsFor { it.enumPreset }, model, inputModel, dependencyManager).runSelfPreset()
            else -> {
                options.logger.warn("C++ generator, cannot generate this type of model, ${model.name}")
                return RenderOutput("", "", emptyList())
            }
        }
        // The dependency list itself, like upstream (a shared dependency manager keeps collecting into it).
        return RenderOutput(result, model.name, dependencyManager.dependencies)
    }
}
