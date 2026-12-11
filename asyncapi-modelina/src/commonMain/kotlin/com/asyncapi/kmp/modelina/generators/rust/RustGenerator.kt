package com.asyncapi.kmp.modelina.generators.rust

import com.asyncapi.kmp.modelina.constrain.ConstrainContext
import com.asyncapi.kmp.modelina.constrain.constrainMetaModel
import com.asyncapi.kmp.modelina.generators.AbstractGenerator
import com.asyncapi.kmp.modelina.input.AbstractInputProcessor
import com.asyncapi.kmp.modelina.input.InputProcessor
import com.asyncapi.kmp.modelina.metamodel.ConstrainedAnyModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedArrayModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedDictionaryModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModelOptions
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedTupleModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedUnionModel
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import com.asyncapi.kmp.modelina.metamodel.MetaModel
import com.asyncapi.kmp.modelina.metamodel.OutputModel
import com.asyncapi.kmp.modelina.metamodel.RenderOutput
import com.asyncapi.kmp.modelina.split.SplitOptions
import com.asyncapi.kmp.modelina.split.split
import com.asyncapi.kmp.modelina.util.FileWriter
import com.asyncapi.kmp.modelina.util.FormatHelpers
import kotlin.jvm.JvmOverloads

/**
 * All the constrained models that do not depend on others to determine the type (every kind but array and
 * dictionary).
 */
private fun isSafeModelType(model: ConstrainedMetaModel): Boolean =
    model !is ConstrainedArrayModel && model !is ConstrainedDictionaryModel

/**
 * Generator for Rust: objects become `struct`s, tuples tuple `struct`s, enums and unions `enum`s; other root models
 * are not rendered (warning, empty output). [generateCompleteSupport] renders the crate files `Cargo.toml` and
 * `src/lib.rs`; [generateToPackage] writes a whole crate.
 *
 * Upstream: src/generators/rust/RustGenerator.ts. `getRustOptions`/`mergePartialAndDefault` -> data class defaults;
 * the per-call dependency manager is an explicit parameter (D21). File output: [generateToFiles] (upstream `RustFileGenerator`).
 */
public class RustGenerator @JvmOverloads constructor(
    options: RustOptions = RustOptions(),
    inputProcessor: InputProcessor = InputProcessor(),
) : AbstractGenerator<RustOptions, RustPreset, RustDependencyManager, RustCompleteModelOptions>(
    "Rust",
    options,
    inputProcessor,
) {
    /** [generateCompleteModels] with default complete-model options. */
    public fun generateCompleteModels(input: Any?): List<OutputModel> =
        generateCompleteModels(input, RustCompleteModelOptions())

    /** [generateToFiles] with default complete-model options. */
    public fun generateToFiles(input: Any?, outputDirectory: String): List<OutputModel> =
        generateToFiles(input, outputDirectory, RustCompleteModelOptions())

    /** Upstream: src/generators/rust/RustFileGenerator.ts. */
    override fun outputFileName(modelName: String): String = "${FormatHelpers.snakeCase(modelName)}.rs"

    override fun defaultDependencyManager(): RustDependencyManager = RustDependencyManager(options)

    //These are the models that we have separate renderers for
    override fun splitMetaModel(model: MetaModel): List<MetaModel> =
        split(model, SplitOptions(splitEnum = true, splitObject = true, splitTuple = true, splitUnion = true))

    override fun constrainToMetaModel(model: MetaModel, dependencyManager: RustDependencyManager): ConstrainedMetaModel =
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

    /** Render a complete model: Rust models have no imports, so this is [render]. */
    override fun renderCompleteModel(
        model: ConstrainedMetaModel,
        inputModel: InputMetaModel,
        completeOptions: RustCompleteModelOptions,
        dependencyManager: RustDependencyManager,
    ): RenderOutput {
        options.logger.debug("Generating complete models with options: ", options)
        return render(model, inputModel, dependencyManager)
    }

    /** Render a scattered model, where the source code and library and model dependencies are separated. */
    override fun render(
        model: ConstrainedMetaModel,
        inputModel: InputMetaModel,
        dependencyManager: RustDependencyManager,
    ): RenderOutput {
        val result = when (model) {
            is ConstrainedObjectModel ->
                RustStructRenderer(options, presetsFor { it.structPreset }, model, inputModel, dependencyManager).runSelfPreset()
            is ConstrainedEnumModel ->
                RustEnumRenderer(options, presetsFor { it.enumPreset }, model, inputModel, dependencyManager).runSelfPreset()
            is ConstrainedTupleModel ->
                RustTupleRenderer(options, presetsFor { it.tuplePreset }, model, inputModel, dependencyManager).runSelfPreset()
            is ConstrainedUnionModel ->
                RustUnionRenderer(options, presetsFor { it.unionPreset }, model, inputModel, dependencyManager).runSelfPreset()
            else -> {
                options.logger.warn("Rust generator, cannot generate this type of model, ${model.name}")
                return RenderOutput("", "", emptyList())
            }
        }
        // The dependency list itself, like upstream (a shared dependency manager keeps collecting into it).
        return RenderOutput(result, model.name, dependencyManager.dependencies)
    }

    /**
     * Renders the crate support files of [input]: `Cargo.toml` (model name `CargoToml`) and `src/lib.rs` (`lib`),
     * one module per model. The output model is a placeholder named after the file path (upstream:
     * `ConstrainedSupportFileModel`, type `supportFile`).
     *
     * @param input see [generate]
     */
    @JvmOverloads
    public fun generateCompleteSupport(
        input: Any?,
        completeOptions: RustCompleteModelOptions = RustCompleteModelOptions(),
    ): List<OutputModel> {
        val inputModel = processInput(input)
        val manifestModel = supportFileModel("Cargo.toml", inputModel)
        val libModel = supportFileModel("src/lib.rs", inputModel)
        val manifestOutput = renderSupportFile(manifestModel, inputModel) { it.runManifestPreset(completeOptions.packageOptions) }
        val libOutput = renderSupportFile(libModel, inputModel) { it.runLibPreset(completeOptions.packageOptions) }
        return listOf(
            OutputModel(manifestOutput.result, manifestModel, "CargoToml", inputModel, manifestOutput.dependencies),
            OutputModel(libOutput.result, libModel, "lib", inputModel, libOutput.dependencies),
        )
    }

    /**
     * Generates a compile-able package (crate) in [outputDirectory]: the models in `src/<snake_name>.rs`
     * ([generateToFiles]) and, if [RustCompleteModelOptions.supportFiles], `Cargo.toml` and `src/lib.rs`
     * ([generateCompleteSupport]).
     *
     * Upstream: src/generators/rust/RustFileGenerator.ts `generateToPackage`.
     *
     * @param input see [generate]
     * @return the written models, then the support files
     */
    @JvmOverloads
    public fun generateToPackage(
        input: Any?,
        outputDirectory: String,
        completeOptions: RustCompleteModelOptions = RustCompleteModelOptions(),
    ): List<OutputModel> = writeToPackage(input, outputDirectory, completeOptions, FileWriter.FILE_SYSTEM)

    /** [generateToPackage] resolving JSON Schema `$ref`s first. */
    public suspend fun generateToPackageResolvingRefs(
        input: Any?,
        outputDirectory: String,
        completeOptions: RustCompleteModelOptions = RustCompleteModelOptions(),
        baseUri: String = AbstractInputProcessor.DEFAULT_BASE_URI,
    ): List<OutputModel> =
        generateToPackage(if (input is InputMetaModel) input else processResolvingRefs(input, baseUri), outputDirectory, completeOptions)

    internal fun writeToPackage(
        input: Any?,
        outputDirectory: String,
        completeOptions: RustCompleteModelOptions,
        writer: FileWriter,
    ): List<OutputModel> {
        // Crate package expects source code to be written to src/<filename>.rs
        val models = writeToFiles(generateCompleteModels(input, completeOptions), "$outputDirectory/src", writer)
        if (!completeOptions.supportFiles) return models
        // render lib.rs and Cargo.toml
        val supportOutput = generateCompleteSupport(input, completeOptions)
        for (outputModel in supportOutput) {
            writer.write(outputDirectory, outputModel.model.name, outputModel.result)
        }
        return models + supportOutput
    }

    private fun supportFileModel(path: String, inputModel: InputMetaModel): ConstrainedMetaModel =
        ConstrainedAnyModel(path, inputModel, ConstrainedMetaModelOptions(), "supportFile")

    private fun renderSupportFile(
        model: ConstrainedMetaModel,
        inputModel: InputMetaModel,
        run: (RustPackageRenderer) -> String,
    ): RenderOutput {
        val dependencyManager = dependencyManager()
        val renderer = RustPackageRenderer(options, presetsFor { it.packagePreset }, model, inputModel, dependencyManager)
        return RenderOutput(run(renderer), model.name, dependencyManager.dependencies)
    }
}
