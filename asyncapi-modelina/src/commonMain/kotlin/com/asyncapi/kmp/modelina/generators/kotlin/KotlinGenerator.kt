package com.asyncapi.kmp.modelina.generators.kotlin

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
 * Generator for Kotlin: objects become `data class`es, enums `enum class`es; other root models are not rendered
 * (warning, empty output).
 *
 * Upstream: src/generators/kotlin/KotlinGenerator.ts. `getKotlinOptions`/`mergePartialAndDefault` -> data class
 * defaults; the per-call dependency manager is an explicit parameter (D21). File output: [generateToFiles] (upstream `KotlinFileGenerator`).
 */
public class KotlinGenerator @JvmOverloads constructor(
    options: KotlinOptions = KotlinOptions(),
    inputProcessor: InputProcessor = InputProcessor(),
) : AbstractGenerator<KotlinOptions, KotlinPreset, KotlinDependencyManager, KotlinCompleteModelOptions>(
    "Kotlin",
    options,
    inputProcessor,
) {
    /** [generateCompleteModels] with default complete-model options (package `Asyncapi.Models`). */
    public fun generateCompleteModels(input: Any?): List<OutputModel> =
        generateCompleteModels(input, KotlinCompleteModelOptions())

    /** [generateToFiles] with default complete-model options. */
    public fun generateToFiles(input: Any?, outputDirectory: String): List<OutputModel> =
        generateToFiles(input, outputDirectory, KotlinCompleteModelOptions())

    /** Upstream: src/generators/kotlin/KotlinFileGenerator.ts. */
    override fun outputFileName(modelName: String): String = "$modelName.kt"

    override fun defaultDependencyManager(): KotlinDependencyManager = KotlinDependencyManager(options)

    override fun splitMetaModel(model: MetaModel): List<MetaModel> =
        split(model, SplitOptions(splitEnum = true, splitObject = true))

    override fun constrainToMetaModel(model: MetaModel, dependencyManager: KotlinDependencyManager): ConstrainedMetaModel =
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
     * appropriately: the package declaration, then the imports.
     */
    override fun renderCompleteModel(
        model: ConstrainedMetaModel,
        inputModel: InputMetaModel,
        completeOptions: KotlinCompleteModelOptions,
        dependencyManager: KotlinDependencyManager,
    ): RenderOutput {
        val outputModel = render(model, inputModel, dependencyManager)
        val packageName = sanitizePackageName(completeOptions.packageName)
        val outputContent = "package $packageName\n${outputModel.dependencies.joinToString("\n")}\n\n${outputModel.result}"
        return RenderOutput(outputContent, outputModel.renderedName, outputModel.dependencies)
    }

    private fun sanitizePackageName(packageName: String): String =
        packageName.split(".").joinToString(".") { if (isReservedKotlinKeyword(it)) "`$it`" else it }

    /** Render a scattered model, where the source code and library and model dependencies are separated. */
    override fun render(
        model: ConstrainedMetaModel,
        inputModel: InputMetaModel,
        dependencyManager: KotlinDependencyManager,
    ): RenderOutput {
        val result = when (model) {
            is ConstrainedObjectModel ->
                KotlinClassRenderer(options, presetsFor { it.classPreset }, model, inputModel, dependencyManager).runSelfPreset()
            is ConstrainedEnumModel ->
                KotlinEnumRenderer(options, presetsFor { it.enumPreset }, model, inputModel, dependencyManager).runSelfPreset()
            else -> {
                options.logger.warn("Kotlin generator, cannot generate this type of model, ${model.name}")
                return RenderOutput("", "", emptyList())
            }
        }
        // The dependency list itself, like upstream (a shared dependency manager keeps collecting into it).
        return RenderOutput(result, model.name, dependencyManager.dependencies)
    }
}
