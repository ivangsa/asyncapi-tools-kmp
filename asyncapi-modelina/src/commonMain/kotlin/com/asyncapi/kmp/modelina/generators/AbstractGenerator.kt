package com.asyncapi.kmp.modelina.generators

import com.asyncapi.kmp.modelina.input.AbstractInputProcessor
import com.asyncapi.kmp.modelina.input.InputProcessor
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedUnionModel
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import com.asyncapi.kmp.modelina.metamodel.MetaModel
import com.asyncapi.kmp.modelina.metamodel.OutputModel
import com.asyncapi.kmp.modelina.metamodel.ProcessorOptions
import com.asyncapi.kmp.modelina.metamodel.RenderOutput
import com.asyncapi.kmp.modelina.metamodel.UnionModel
import com.asyncapi.kmp.modelina.render.AbstractDependencyManager
import com.asyncapi.kmp.modelina.util.FileWriter
import com.asyncapi.kmp.modelina.util.IndentationTypes
import com.asyncapi.kmp.modelina.util.ModelLogger
import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic

/** Indentation of the generated code. Upstream: `CommonGeneratorOptions.indentation`. */
public data class Indentation @JvmOverloads constructor(
    val type: IndentationTypes = IndentationTypes.SPACES,
    val size: Int = 2,
) {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: Indentation) {
        public fun type(type: IndentationTypes): Builder = apply { built = built.copy(type = type) }
        public fun size(size: Int): Builder = apply { built = built.copy(size = size) }
        public fun build(): Indentation = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(Indentation())
    }
}

/**
 * Options every generator has; each language implements it with a data class with defaults.
 *
 * Upstream: `CommonGeneratorOptions` (src/generators/AbstractGenerator.ts).
 *
 * @param P the language preset type
 * @param DM the language dependency manager
 */
public interface CommonGeneratorOptions<P : Any, DM : AbstractDependencyManager> {
    public val indentation: Indentation

    /** Built-in rendering of the language; runs before [presets]. */
    public val defaultPreset: P

    /** Custom presets, run in order after [defaultPreset]. */
    public val presets: List<P>

    /** Options for processing the input; its logger defaults to [logger]. */
    public val processorOptions: ProcessorOptions

    /**
     * Dependency manager factory, called once per generated model; `null` = the language default. Return the same
     * instance every time to collect the dependencies of all models.
     */
    public val dependencyManager: (() -> DM)?

    /** Receives processing/constraining messages (D21: no global logger). */
    public val logger: ModelLogger
}

/**
 * Abstract generator implemented by each built-in language (D21: not extensible, internal constructor and
 * language hooks). Generation is synchronous (D8); the `*ResolvingRefs` variants dereference JSON Schema `$ref`s
 * first (D5).
 *
 * Upstream: src/generators/AbstractGenerator.ts. Per-call `options: { dependencyManager }` -> explicit parameter;
 * `getDependencyManagerInstance` -> [dependencyManager]; `getPresets(type)` -> [presetsFor]; global
 * `InputProcessor.processor` -> owned [inputProcessor]. File output (upstream `AbstractFileGenerator` + `<Lang>FileGenerator`
 * subclasses) -> [generateToFiles] with the language's [outputFileName].
 *
 * @param CO the language's complete-model options
 */
public abstract class AbstractGenerator<O : CommonGeneratorOptions<P, DM>, P : Any, DM : AbstractDependencyManager, CO> internal constructor(
    public val languageName: String,
    public val options: O,
    private val inputProcessor: InputProcessor = InputProcessor(),
) {
    /** Render a constrained model to code (model code only). */
    internal abstract fun render(
        model: ConstrainedMetaModel,
        inputModel: InputMetaModel,
        dependencyManager: DM = dependencyManager(),
    ): RenderOutput

    /** Render a complete model: model code plus its imports/exports. */
    internal abstract fun renderCompleteModel(
        model: ConstrainedMetaModel,
        inputModel: InputMetaModel,
        completeOptions: CO,
        dependencyManager: DM = dependencyManager(),
    ): RenderOutput

    /** Constrain a meta model to the language (typically `constrainMetaModel(..., safeTypes, options.logger)`). */
    internal abstract fun constrainToMetaModel(model: MetaModel, dependencyManager: DM): ConstrainedMetaModel

    /** Split out the models the language renders separately. */
    internal abstract fun splitMetaModel(model: MetaModel): List<MetaModel>

    /** The language's dependency manager, used when [CommonGeneratorOptions.dependencyManager] is `null`. */
    internal abstract fun defaultDependencyManager(): DM

    internal fun dependencyManager(): DM = options.dependencyManager?.invoke() ?: defaultDependencyManager()

    /** [CommonGeneratorOptions.processorOptions] with [CommonGeneratorOptions.logger] unless it has its own. */
    private fun processorOptions(): ProcessorOptions = options.processorOptions.let {
        if (it.logger === ModelLogger.NONE) it.copy(logger = options.logger) else it
    }

    /** Process any supported input format into an [InputMetaModel]. */
    public fun process(input: Any?): InputMetaModel = inputProcessor.process(input, processorOptions())

    /**
     * Like [process], resolving JSON Schema `$ref`s first. [baseUri]: URI of the file [input] was read from (relative
     * `$ref`s), see [AbstractInputProcessor.processResolvingRefs]; the same in every `*ResolvingRefs` function.
     */
    public suspend fun processResolvingRefs(input: Any?, baseUri: String = AbstractInputProcessor.DEFAULT_BASE_URI): InputMetaModel =
        inputProcessor.processResolvingRefs(input, processorOptions(), baseUri)

    /**
     * Generates a scattered model where dependencies and rendered results are separated.
     *
     * @param input an [InputMetaModel] (used as is, split in place) or any input the processors accept
     */
    public fun generate(input: Any?): List<OutputModel> {
        val inputModel = processInput(input)
        return constrainedModels(inputModel).map { (model, dependencyManager) ->
            render(model, inputModel, dependencyManager).toOutputModel(model, inputModel)
        }
    }

    /**
     * Generates the full output of each model (code, package/model dependencies) instead of a scattered model.
     *
     * @param input see [generate]
     */
    public fun generateCompleteModels(input: Any?, completeOptions: CO): List<OutputModel> {
        val inputModel = processInput(input)
        return constrainedModels(inputModel).map { (model, dependencyManager) ->
            renderCompleteModel(model, inputModel, completeOptions, dependencyManager).toOutputModel(model, inputModel)
        }
    }

    /** [generate] resolving JSON Schema `$ref`s first. */
    public suspend fun generateResolvingRefs(input: Any?, baseUri: String = AbstractInputProcessor.DEFAULT_BASE_URI): List<OutputModel> =
        generate(if (input is InputMetaModel) input else processResolvingRefs(input, baseUri))

    /** [generateCompleteModels] resolving JSON Schema `$ref`s first. */
    public suspend fun generateCompleteModelsResolvingRefs(
        input: Any?,
        completeOptions: CO,
        baseUri: String = AbstractInputProcessor.DEFAULT_BASE_URI,
    ): List<OutputModel> =
        generateCompleteModels(if (input is InputMetaModel) input else processResolvingRefs(input, baseUri), completeOptions)

    /**
     * Generates all the models to [outputDirectory], each model in its own file (overwriting existing files; missing
     * directories are created). Models that were not rendered (empty name) are neither written nor returned.
     *
     * Upstream: `<Lang>FileGenerator.generateToFiles` (src/generators/AbstractFileGenerator.ts). Synchronous (D8),
     * `ensureFilesWritten` dropped (the writes are complete on return).
     *
     * @param input see [generate]
     * @return the written models
     */
    public fun generateToFiles(input: Any?, outputDirectory: String, completeOptions: CO): List<OutputModel> =
        writeToFiles(generateCompleteModels(input, completeOptions), outputDirectory)

    /** [generateToFiles] resolving JSON Schema `$ref`s first. */
    public suspend fun generateToFilesResolvingRefs(
        input: Any?,
        outputDirectory: String,
        completeOptions: CO,
        baseUri: String = AbstractInputProcessor.DEFAULT_BASE_URI,
    ): List<OutputModel> =
        writeToFiles(generateCompleteModelsResolvingRefs(input, completeOptions, baseUri), outputDirectory)

    /** File name of a model named [modelName], relative to the output directory (e.g. `<modelName>.java`). */
    internal abstract fun outputFileName(modelName: String): String

    /** Writes the rendered [models] (non-empty name) with [writer]; returns them. */
    internal fun writeToFiles(
        models: List<OutputModel>,
        outputDirectory: String,
        writer: FileWriter = FileWriter.FILE_SYSTEM,
    ): List<OutputModel> {
        //Filter anything out that have not been successfully generated
        val generatedModels = models.filter { it.modelName.isNotEmpty() }
        for (outputModel in generatedModels) {
            writer.write(outputDirectory, outputFileName(outputModel.modelName), outputModel.result)
        }
        return generatedModels
    }

    /** The [group] of the default preset, then of each custom preset that has it. */
    internal fun <G : Any> presetsFor(group: (P) -> G?): List<G> =
        listOfNotNull(group(options.defaultPreset)) + options.presets.mapNotNull(group)

    private fun RenderOutput.toOutputModel(model: ConstrainedMetaModel, inputModel: InputMetaModel) =
        OutputModel(result = result, model = model, modelName = renderedName, inputModel = inputModel, dependencies = dependencies)

    /** Process the input if needed and split out the models the language renders separately (in place). */
    internal fun processInput(input: Any?): InputMetaModel {
        val inputModel = if (input is InputMetaModel) input else process(input)
        val splitOutModels = LinkedHashMap<String, MetaModel>()
        for (model in inputModel.models.values) {
            for (splitModel in splitMetaModel(model)) {
                splitOutModels[splitModel.name] = splitModel
            }
        }
        inputModel.models = splitOutModels
        return inputModel
    }

    /**
     * Constrain every model with its own dependency manager, union models first; sets `implementedBy` on extended
     * models and `parents` on union members.
     */
    private fun constrainedModels(inputModel: InputMetaModel): List<Pair<ConstrainedMetaModel, DM>> {
        fun constrain(model: MetaModel): Pair<ConstrainedMetaModel, DM> {
            val dependencyManager = dependencyManager()
            return constrainToMetaModel(model, dependencyManager) to dependencyManager
        }
        val (unionModels, otherModels) = inputModel.models.values.partition { it is UnionModel }
        val unions = unionModels.map(::constrain)
        val all = unions + otherModels.map(::constrain)
        for ((model, _) in all) {
            setImplementedBy(all, model)
            setParents(unions, model)
        }
        return all
    }

    private fun setImplementedBy(models: List<Pair<ConstrainedMetaModel, DM>>, model: ConstrainedMetaModel) {
        for (extend in model.options.extend ?: return) {
            val extendModel = models.firstOrNull { it.first.name == extend.name }?.first
                ?: error("Could not find the model ${extend.name} to extend in the constrained models")
            val implementedBy = extendModel.options.implementedBy
                ?: mutableListOf<ConstrainedMetaModel>().also { extendModel.options.implementedBy = it }
            implementedBy.add(model)
        }
    }

    private fun setParents(unions: List<Pair<ConstrainedMetaModel, DM>>, model: ConstrainedMetaModel) {
        for ((union, _) in unions) {
            if (union is ConstrainedUnionModel && union.union.any { it.name == model.name && it.type == model.type }) {
                val parents = model.options.parents
                    ?: mutableListOf<ConstrainedMetaModel>().also { model.options.parents = it }
                parents.add(union)
            }
        }
    }
}
