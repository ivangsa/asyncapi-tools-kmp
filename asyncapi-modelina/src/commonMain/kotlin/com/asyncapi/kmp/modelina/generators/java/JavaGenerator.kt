package com.asyncapi.kmp.modelina.generators.java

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
import com.asyncapi.kmp.modelina.metamodel.ConstrainedTupleModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedUnionModel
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
    model is ConstrainedObjectModel || model is ConstrainedReferenceModel || model is ConstrainedAnyModel ||
        model is ConstrainedFloatModel || model is ConstrainedIntegerModel || model is ConstrainedStringModel ||
        model is ConstrainedBooleanModel || model is ConstrainedTupleModel || model is ConstrainedEnumModel ||
        model is ConstrainedUnionModel

/**
 * Generator for Java.
 *
 * Upstream: src/generators/java/JavaGenerator.ts. `getJavaOptions`/`mergePartialAndDefault` -> data class defaults;
 * the per-call dependency manager is an explicit parameter (D21). File output: [generateToFiles] (upstream `JavaFileGenerator`).
 */
public class JavaGenerator @JvmOverloads constructor(
    options: JavaOptions = JavaOptions(),
    inputProcessor: InputProcessor = InputProcessor(),
) : AbstractGenerator<JavaOptions, JavaPreset, JavaDependencyManager, JavaCompleteModelOptions>("Java", options, inputProcessor) {
    /** [generateCompleteModels] with default complete-model options (package `Asyncapi.Models`). */
    public fun generateCompleteModels(input: Any?): List<OutputModel> = generateCompleteModels(input, JavaCompleteModelOptions())

    /** [generateToFiles] with default complete-model options. */
    public fun generateToFiles(input: Any?, outputDirectory: String): List<OutputModel> =
        generateToFiles(input, outputDirectory, JavaCompleteModelOptions())

    /** Upstream: src/generators/java/JavaFileGenerator.ts. */
    override fun outputFileName(modelName: String): String = "$modelName.java"

    override fun defaultDependencyManager(): JavaDependencyManager = JavaDependencyManager(options)

    override fun splitMetaModel(model: MetaModel): List<MetaModel> =
        //These are the models that we have separate renderers for
        split(model, SplitOptions(splitEnum = true, splitObject = true, splitUnion = true))

    override fun constrainToMetaModel(model: MetaModel, dependencyManager: JavaDependencyManager): ConstrainedMetaModel =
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

    /** Render a scattered model, where the source code and library and model dependencies are separated. */
    override fun render(
        model: ConstrainedMetaModel,
        inputModel: InputMetaModel,
        dependencyManager: JavaDependencyManager,
    ): RenderOutput {
        val result = when {
            model is ConstrainedObjectModel && options.modelType == JavaModelType.RECORD ->
                JavaRecordRenderer(options, presetsFor { it.recordPreset }, model, inputModel, dependencyManager).runSelfPreset()
            model is ConstrainedObjectModel ->
                JavaClassRenderer(options, presetsFor { it.classPreset }, model, inputModel, dependencyManager).runSelfPreset()
            model is ConstrainedEnumModel ->
                JavaEnumRenderer(options, presetsFor { it.enumPreset }, model, inputModel, dependencyManager).runSelfPreset()
            model is ConstrainedUnionModel && !unionIncludesBuiltInTypes(model) ->
                JavaUnionRenderer(options, presetsFor { it.unionPreset }, model, inputModel, dependencyManager).runSelfPreset()
            else -> {
                options.logger.warn("Java generator, cannot generate this type of model, ${model.name}")
                return RenderOutput("", "", emptyList())
            }
        }
        // The dependency list itself, like upstream (a shared dependency manager keeps collecting into it).
        return RenderOutput(result, model.name, dependencyManager.dependencies)
    }

    /**
     * Render a complete model result where the model code, library and model dependencies are all bundled
     * appropriately. For Java you need to specify which package the model is placed under.
     *
     * @throws IllegalArgumentException if the package name contains reserved keywords
     */
    override fun renderCompleteModel(
        model: ConstrainedMetaModel,
        inputModel: InputMetaModel,
        completeOptions: JavaCompleteModelOptions,
        dependencyManager: JavaDependencyManager,
    ): RenderOutput {
        assertPackageIsValid(completeOptions)
        val outputModel = render(model, inputModel, dependencyManager)
        val modelDependencies = dependencyManager.renderAllModelDependencies(model, completeOptions.packageName)
        val outputContent = "package ${completeOptions.packageName};\n$modelDependencies\n" +
            "${outputModel.dependencies.joinToString("\n")}\n${outputModel.result}"
        return RenderOutput(outputContent, outputModel.renderedName, outputModel.dependencies)
    }

    private fun assertPackageIsValid(options: JavaCompleteModelOptions) {
        val reservedWords = options.packageName.split(".").filter { isReservedJavaKeyword(it, true) }
        require(reservedWords.isEmpty()) {
            "You cannot use '${options.packageName}' as a package name, contains reserved keywords: [${reservedWords.joinToString(", ")}]"
        }
    }
}
