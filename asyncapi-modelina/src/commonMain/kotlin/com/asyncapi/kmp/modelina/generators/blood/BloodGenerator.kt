package com.asyncapi.kmp.modelina.generators.blood

import com.asyncapi.kmp.modelina.constrain.ConstrainContext
import com.asyncapi.kmp.modelina.constrain.ModelNameContext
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
import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic

/** Only the types of arrays and dictionaries depend on other models. */
private fun isSafeModelType(model: ConstrainedMetaModel): Boolean =
    model !is ConstrainedArrayModel && model !is ConstrainedDictionaryModel

/**
 * Generator for [Blood](https://github.com/anomalyco/blood): objects and tuples become `struct`s, enums and unions
 * `enum`s, each one with its `std.Json`; other root models are not rendered (warning, empty output).
 * [generateToPackage] also writes `package.blood`. Decisions: `docs/blood/decisions.md`.
 *
 * It throws `IllegalArgumentException` for a schema that has no correct type; what loses precision is a warning of
 * [BloodOptions.logger].
 */
public class BloodGenerator @JvmOverloads constructor(
    options: BloodOptions = BloodOptions(),
    inputProcessor: InputProcessor = InputProcessor(),
) : AbstractGenerator<BloodOptions, BloodPreset, BloodDependencyManager, BloodCompleteModelOptions>(
    "Blood",
    options,
    bloodInputProcessor(inputProcessor, options),
) {
    private val models = BloodModels(options)

    /** [generateCompleteModels] with default complete-model options. */
    public fun generateCompleteModels(input: Any?): List<OutputModel> =
        generateCompleteModels(input, BloodCompleteModelOptions())

    /** [generateToFiles] with default complete-model options. */
    public fun generateToFiles(input: Any?, outputDirectory: String): List<OutputModel> =
        generateToFiles(input, outputDirectory, BloodCompleteModelOptions())

    override fun outputFileName(modelName: String): String = fileName(modelName)

    override fun defaultDependencyManager(): BloodDependencyManager = BloodDependencyManager(options)

    override fun splitMetaModel(model: MetaModel): List<MetaModel> =
        // The input processor did it already, unless the input was an InputMetaModel.
        models.prepare(listOf(model)).flatMap {
            split(it, SplitOptions(splitEnum = true, splitObject = true, splitTuple = true, splitUnion = true))
        }

    override fun constrainToMetaModel(model: MetaModel, dependencyManager: BloodDependencyManager): ConstrainedMetaModel =
        constrainMetaModel(
            options.typeMapping,
            options.constraints,
            ConstrainContext(
                metaModel = model,
                constrainedName = "",
                options = options,
                dependencyManager = dependencyManager,
            ),
            ::isSafeModelType,
            options.logger,
        )

    /** The model with its `namespace`: a whole file. */
    override fun renderCompleteModel(
        model: ConstrainedMetaModel,
        inputModel: InputMetaModel,
        completeOptions: BloodCompleteModelOptions,
        dependencyManager: BloodDependencyManager,
    ): RenderOutput {
        val namespace = checkedNamespace(completeOptions.namespace)
        val output = render(model, inputModel, dependencyManager)
        if (output.renderedName.isEmpty()) return output
        checkFile(model, inputModel)
        return RenderOutput("namespace $namespace\n\n${output.result}\n", output.renderedName, output.dependencies)
    }

    override fun render(
        model: ConstrainedMetaModel,
        inputModel: InputMetaModel,
        dependencyManager: BloodDependencyManager,
    ): RenderOutput {
        val result = when (model) {
            is ConstrainedObjectModel ->
                BloodStructRenderer(options, presets { it.structPreset }, model, inputModel, dependencyManager).runSelfPreset()
            is ConstrainedEnumModel ->
                BloodEnumRenderer(options, presets { it.enumPreset }, model, inputModel, dependencyManager).runSelfPreset()
            is ConstrainedTupleModel ->
                BloodTupleRenderer(options, presets { it.tuplePreset }, model, inputModel, dependencyManager).runSelfPreset()
            is ConstrainedUnionModel ->
                BloodUnionRenderer(options, presets { it.unionPreset }, model, inputModel, dependencyManager).runSelfPreset()
            else -> {
                options.logger.warn("Blood: ${model.name} is ${model.type}, not a type of its own: nothing is generated for it")
                return RenderOutput("", "", emptyList())
            }
        }
        return RenderOutput(result, model.name, dependencyManager.dependencies)
    }

    /** The default preset, the descriptions unless they are off, and the presets of the options. */
    private fun <G : Any> presets(group: (BloodPreset) -> G?): List<G> {
        val description = bloodDescriptionPreset().takeIf { preset -> options.description && options.presets.none { it === preset } }
        return (listOfNotNull(options.defaultPreset, description) + options.presets).mapNotNull(group)
    }

    private fun checkedNamespace(namespace: String): String {
        val valid = namespace.split('.').all { NAMESPACE_PART.matches(it) && !isReservedBloodKeyword(it) }
        require(valid) { "Blood: '$namespace' is not a namespace: use names of letters, digits and '_' joined by '.', e.g. 'orders.events'" }
        return namespace
    }

    /** Two models never share a file. Only an [InputMetaModel] made by hand gets here with such names. */
    private fun checkFile(model: ConstrainedMetaModel, inputModel: InputMetaModel) {
        val file = outputFileName(model.name)
        val sharing = inputModel.models.keys.filter {
            outputFileName(options.constraints.modelName(ModelNameContext(it, options))) == file
        }
        require(sharing.size < 2) { "Blood: the models ${sharing.joinToString()} need the same file, $file: rename one" }
    }

    /**
     * Writes a Blood package in [outputDirectory]: the models and `package.blood`, named after the namespace.
     *
     * @param input see [generate]
     * @return the written models, then the manifest
     */
    @JvmOverloads
    public fun generateToPackage(
        input: Any?,
        outputDirectory: String,
        completeOptions: BloodCompleteModelOptions = BloodCompleteModelOptions(),
    ): List<OutputModel> = writeToPackage(input, outputDirectory, completeOptions, FileWriter.FILE_SYSTEM)

    /** [generateToPackage] resolving JSON Schema `$ref`s first. */
    public suspend fun generateToPackageResolvingRefs(
        input: Any?,
        outputDirectory: String,
        completeOptions: BloodCompleteModelOptions = BloodCompleteModelOptions(),
        baseUri: String = AbstractInputProcessor.DEFAULT_BASE_URI,
    ): List<OutputModel> =
        generateToPackage(if (input is InputMetaModel) input else processResolvingRefs(input, baseUri), outputDirectory, completeOptions)

    internal fun writeToPackage(
        input: Any?,
        outputDirectory: String,
        completeOptions: BloodCompleteModelOptions,
        writer: FileWriter,
    ): List<OutputModel> {
        val inputModel = processInput(input)
        val written = writeToFiles(generateCompleteModels(inputModel, completeOptions), outputDirectory, writer)
        val name = checkedNamespace(completeOptions.namespace).replace('.', '_')
        val text = """
            Package {
                name: "$name"
                version: "0.1.0"
                toolchain: "$BLOOD_VERSION"
            }
        """.trimIndent() + "\n"
        writer.write(outputDirectory, PACKAGE_FILE, text)
        val model = ConstrainedAnyModel(PACKAGE_FILE, inputModel, ConstrainedMetaModelOptions(), "supportFile")
        return written + OutputModel(text, model, "package", inputModel, emptyList())
    }

    public companion object {
        private const val PACKAGE_FILE = "package.blood"
        private val NAMESPACE_PART = Regex("[a-z_][a-z0-9_]*")

        /** The file that [generateToFiles] writes for the model named [modelName]. */
        @JvmStatic
        public fun fileName(modelName: String): String = "${bloodFileName(modelName)}.blood"
    }
}
