package com.asyncapi.kmp.modelina.config

import com.asyncapi.kmp.modelina.metamodel.OutputModel
import kotlin.jvm.JvmStatic

/**
 * Runs Modelina from a [ModelinaConfig] (D29): picks the generator of the language, applies the options, built-in
 * presets and processor options, and calls the generator. Input = anything the generators accept (map-contract
 * AsyncAPI/OpenAPI/Swagger/JSON Schema/Avro values, or an `InputMetaModel`).
 *
 * Every function validates the config first ([ModelinaConfig.validate]) and throws [ModelinaConfigException].
 * The `*ResolvingRefs` variants dereference JSON Schema `$ref`s first (D5, D8).
 */
public object ModelinaRunner {
    /**
     * Generates the models: complete models if [ModelinaConfig.completeOptions] is set, scattered models otherwise.
     */
    @JvmStatic
    public fun generate(config: ModelinaConfig, input: Any?): List<OutputModel> = plan(config).generate(input)

    /** [generate] resolving JSON Schema `$ref`s first. */
    public suspend fun generateResolvingRefs(config: ModelinaConfig, input: Any?): List<OutputModel> =
        plan(config).generateResolvingRefs(input)

    /**
     * Generates complete models into [outputDirectory], one file per model (Rust with
     * [FileOptions.asPackage]: a crate). Returns the written models.
     */
    @JvmStatic
    public fun generateToFiles(config: ModelinaConfig, input: Any?, outputDirectory: String): List<OutputModel> =
        plan(config).generateToFiles(input, outputDirectory)

    /** [generateToFiles] resolving JSON Schema `$ref`s first. */
    public suspend fun generateToFilesResolvingRefs(
        config: ModelinaConfig,
        input: Any?,
        outputDirectory: String,
    ): List<OutputModel> = plan(config).generateToFilesResolvingRefs(input, outputDirectory)

    private fun plan(config: ModelinaConfig): ModelinaPlan {
        val errors = ConfigErrors()
        val plan = LanguageBindings.of(config.language).plan(config, errors)
        errors.throwIfAny()
        return plan!!
    }
}
