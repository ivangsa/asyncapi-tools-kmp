package com.asyncapi.kmp.modelina.config

import com.asyncapi.kmp.modelina.input.AbstractInputProcessor
import com.asyncapi.kmp.modelina.metamodel.OutputModel
import com.asyncapi.kmp.modelina.util.ModelLogger
import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic

/**
 * Runs Modelina from a [ModelinaConfig] (D29): picks the generator of the language, applies the options, built-in
 * presets and processor options, and calls the generator. Input = anything the generators accept (map-contract
 * AsyncAPI/OpenAPI/Swagger/JSON Schema/Avro values, or an `InputMetaModel`).
 *
 * Every function validates the config first ([ModelinaConfig.validate]) and throws [ModelinaConfigException].
 * The `*ResolvingRefs` variants dereference JSON Schema `$ref`s first (D5, D8); `baseUri` = URI of the file the input was
 * read from, for relative `$ref`s (default: none, local and absolute `$ref`s only; never the current directory, OQ17).
 * `logger` receives the messages of the run, e.g. warnings about models that cannot be generated (D21; default: none).
 */
public object ModelinaRunner {
    /**
     * Generates the models: complete models if [ModelinaConfig.completeOptions] is set, scattered models otherwise.
     */
    @JvmStatic
    @JvmOverloads
    public fun generate(
        config: ModelinaConfig,
        input: Any?,
        logger: ModelLogger = ModelLogger.NONE,
    ): List<OutputModel> = plan(config, logger).generate(input)

    /** [generate] resolving JSON Schema `$ref`s first. */
    public suspend fun generateResolvingRefs(
        config: ModelinaConfig,
        input: Any?,
        baseUri: String = AbstractInputProcessor.DEFAULT_BASE_URI,
        logger: ModelLogger = ModelLogger.NONE,
    ): List<OutputModel> = plan(config, logger).generateResolvingRefs(input, baseUri)

    /**
     * Generates complete models into [outputDirectory], one file per model (Rust with
     * [FileOptions.asPackage]: a crate). Returns the written models.
     */
    @JvmStatic
    @JvmOverloads
    public fun generateToFiles(
        config: ModelinaConfig,
        input: Any?,
        outputDirectory: String,
        logger: ModelLogger = ModelLogger.NONE,
    ): List<OutputModel> = plan(config, logger).generateToFiles(input, outputDirectory)

    /**
     * The files [generateToFiles] would write, in memory and in write order (no I/O): path relative to the output
     * directory (`/`-separated; Rust crate: `src/...`, `Cargo.toml`) → content.
     */
    @JvmStatic
    @JvmOverloads
    public fun generateFileContents(
        config: ModelinaConfig,
        input: Any?,
        logger: ModelLogger = ModelLogger.NONE,
    ): List<ModelFile> {
        val files = ArrayList<ModelFile>()
        plan(config, logger).generateToFiles(input, "") { directory, relativePath, content ->
            files += ModelFile(listOf(directory, relativePath).filter { it.isNotEmpty() }.joinToString("/").trimStart('/'), content)
        }
        return files
    }

    /** [generateToFiles] resolving JSON Schema `$ref`s first. */
    public suspend fun generateToFilesResolvingRefs(
        config: ModelinaConfig,
        input: Any?,
        outputDirectory: String,
        baseUri: String = AbstractInputProcessor.DEFAULT_BASE_URI,
        logger: ModelLogger = ModelLogger.NONE,
    ): List<OutputModel> = plan(config, logger).generateToFilesResolvingRefs(input, outputDirectory, baseUri)

    private fun plan(config: ModelinaConfig, logger: ModelLogger): ModelinaPlan {
        val errors = ConfigErrors()
        val plan = LanguageBindings.of(config.language).plan(config, errors, logger)
        errors.throwIfAny()
        return plan!!
    }
}

/** A file of [ModelinaRunner.generateFileContents]: [path] relative to the output directory, `/`-separated. */
public class ModelFile(public val path: String, public val content: String) {
    override fun toString(): String = "ModelFile($path)"
}
