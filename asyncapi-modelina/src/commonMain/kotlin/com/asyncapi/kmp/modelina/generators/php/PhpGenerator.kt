package com.asyncapi.kmp.modelina.generators.php

import com.asyncapi.kmp.modelina.constrain.ConstrainContext
import com.asyncapi.kmp.modelina.constrain.constrainMetaModel
import com.asyncapi.kmp.modelina.generators.AbstractGenerator
import com.asyncapi.kmp.modelina.input.InputProcessor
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
 * Generator for PHP: objects become `final class`es, enums `enum`s; other root models are not rendered (warning,
 * empty output).
 *
 * Upstream: src/generators/php/PhpGenerator.ts. `getPhpOptions`/`mergePartialAndDefault` -> data class defaults; the
 * per-call dependency manager is an explicit parameter (D21); `renderClass`/`renderEnum` folded into [render].
 * File output: [generateToFiles] (upstream `PhpFileGenerator`).
 */
public class PhpGenerator @JvmOverloads constructor(
    options: PhpOptions = PhpOptions(),
    inputProcessor: InputProcessor = InputProcessor(),
) : AbstractGenerator<PhpOptions, PhpPreset, PhpDependencyManager, PhpCompleteModelOptions>(
    "PHP",
    options,
    inputProcessor,
) {
    /** [generateCompleteModels] with default complete-model options (namespace `Asyncapi`, strict types). */
    public fun generateCompleteModels(input: Any?): List<OutputModel> =
        generateCompleteModels(input, PhpCompleteModelOptions())

    /** [generateToFiles] with default complete-model options. */
    public fun generateToFiles(input: Any?, outputDirectory: String): List<OutputModel> =
        generateToFiles(input, outputDirectory, PhpCompleteModelOptions())

    /** Upstream: src/generators/php/PhpFileGenerator.ts. */
    override fun outputFileName(modelName: String): String = "$modelName.php"

    override fun defaultDependencyManager(): PhpDependencyManager = PhpDependencyManager(options)

    override fun splitMetaModel(model: MetaModel): List<MetaModel> =
        split(model, SplitOptions(splitEnum = true, splitObject = true))

    override fun constrainToMetaModel(model: MetaModel, dependencyManager: PhpDependencyManager): ConstrainedMetaModel =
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
            // every model kind is safe (upstream `SAFE_MODEL_TYPES` lists all of them): the default
            logger = options.logger,
        )

    /**
     * Render a complete model result where the model code, library and model dependencies are all bundled
     * appropriately: `<?php`, the optional strict types declaration, the namespace and the `use` of every referenced
     * model.
     *
     * @throws IllegalArgumentException if the namespace is a reserved PHP keyword
     */
    override fun renderCompleteModel(
        model: ConstrainedMetaModel,
        inputModel: InputMetaModel,
        completeOptions: PhpCompleteModelOptions,
        dependencyManager: PhpDependencyManager,
    ): RenderOutput {
        val namespace = completeOptions.namespace
        require(!isReservedPhpKeyword(namespace)) {
            "You cannot use reserved PHP keyword ($namespace) as package name, please use another."
        }
        val declares = if (completeOptions.declareStrictTypes) "declare(strict_types=1);" else ""
        val outputModel = render(model, inputModel, dependencyManager)
        val modelDependencies = model.getNearestDependencies().map { "use $namespace\\${it.name};" }
        val outputContent = "<?php\n$declares\n\nnamespace $namespace;\n\n${modelDependencies.joinToString("\n")}\n" +
            "${outputModel.dependencies.joinToString("\n")}\n${outputModel.result}"
        return RenderOutput(outputContent, outputModel.renderedName, outputModel.dependencies)
    }

    /** Render a scattered model, where the source code and library and model dependencies are separated. */
    override fun render(
        model: ConstrainedMetaModel,
        inputModel: InputMetaModel,
        dependencyManager: PhpDependencyManager,
    ): RenderOutput {
        val result = when (model) {
            is ConstrainedObjectModel ->
                PhpClassRenderer(options, presetsFor { it.classPreset }, model, inputModel, dependencyManager).runSelfPreset()
            is ConstrainedEnumModel ->
                PhpEnumRenderer(options, presetsFor { it.enumPreset }, model, inputModel, dependencyManager).runSelfPreset()
            else -> {
                options.logger.warn("PHP generator, cannot generate this type of model, ${model.name}")
                return RenderOutput("", "", emptyList())
            }
        }
        // The dependency list itself, like upstream (a shared dependency manager keeps collecting into it).
        return RenderOutput(result, model.name, dependencyManager.dependencies)
    }
}
