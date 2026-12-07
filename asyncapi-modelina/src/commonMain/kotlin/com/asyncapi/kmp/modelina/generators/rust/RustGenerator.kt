package com.asyncapi.kmp.modelina.generators.rust

import com.asyncapi.kmp.modelina.constrain.ConstrainContext
import com.asyncapi.kmp.modelina.constrain.constrainMetaModel
import com.asyncapi.kmp.modelina.generators.AbstractGenerator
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

/**
 * All the constrained models that do not depend on others to determine the type (every kind but array and
 * dictionary).
 */
private fun isSafeModelType(model: ConstrainedMetaModel): Boolean =
    model !is ConstrainedArrayModel && model !is ConstrainedDictionaryModel

/**
 * Generator for Rust: objects become `struct`s, tuples tuple `struct`s, enums and unions `enum`s; other root models
 * are not rendered (warning, empty output). [generateCompleteSupport] renders the crate files `Cargo.toml` and
 * `src/lib.rs`.
 *
 * Upstream: src/generators/rust/RustGenerator.ts. `getRustOptions`/`mergePartialAndDefault` -> data class defaults;
 * the per-call dependency manager is an explicit parameter (D21). `RustFileGenerator` is phase 6.
 */
public class RustGenerator(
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
