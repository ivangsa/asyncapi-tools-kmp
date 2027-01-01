package com.asyncapi.kmp.modelina.config

import com.asyncapi.kmp.modelina.generators.AbstractGenerator
import com.asyncapi.kmp.modelina.generators.CommonGeneratorOptions
import com.asyncapi.kmp.modelina.generators.Indentation
import com.asyncapi.kmp.modelina.metamodel.JsonSchemaOptions
import com.asyncapi.kmp.modelina.metamodel.OpenApiOptions
import com.asyncapi.kmp.modelina.metamodel.OutputModel
import com.asyncapi.kmp.modelina.metamodel.ProcessorOptions
import com.asyncapi.kmp.modelina.render.AbstractDependencyManager
import com.asyncapi.kmp.modelina.util.FileWriter
import com.asyncapi.kmp.modelina.util.IndentationTypes
import com.asyncapi.kmp.modelina.util.ModelLogger

/** A validated config, ready to run. */
internal interface ModelinaPlan {
    /** The decoded `<Lang>Options` (with presets and processor options). */
    val options: Any
    fun generate(input: Any?): List<OutputModel>
    suspend fun generateResolvingRefs(input: Any?, baseUri: String): List<OutputModel>
    fun generateToFiles(input: Any?, outputDirectory: String): List<OutputModel>
    /** [generateToFiles] through [writer] (no file system access unless [writer] does it). */
    fun generateToFiles(input: Any?, outputDirectory: String, writer: FileWriter): List<OutputModel>
    suspend fun generateToFilesResolvingRefs(input: Any?, outputDirectory: String, baseUri: String): List<OutputModel>
}

/** A built-in preset: canonical [name] (D29), upstream constant [aliases], and its options decoder. */
internal class PresetSpec<P : Any>(
    val name: String,
    val aliases: List<String>,
    val create: (ObjReader) -> P,
)

/**
 * Everything the config needs to know about one language: option/complete-option/preset decoders and how to build
 * and run the generator. One instance per language (see [LanguageBindings]).
 *
 * @param defaults `<Lang>Options()`: every option keeps its default unless the config sets it
 * @param decodeOptions generator options of the config on top of [defaults] (no presets/processor)
 * @param withPresets `copy(presets = ..., processorOptions = ..., logger = ...)`
 * @param packageWriter Rust only: `generateToPackage` (plain and resolving)
 */
internal class LanguageBinding<O : CommonGeneratorOptions<P, DM>, P : Any, DM : AbstractDependencyManager, CO>(
    val language: ModelinaLanguage,
    val defaults: O,
    val presets: List<PresetSpec<P>>,
    val decodeOptions: (O, ObjReader) -> O,
    val withPresets: (O, List<P>, ProcessorOptions, ModelLogger) -> O,
    val defaultComplete: CO,
    val decodeComplete: (CO, ObjReader) -> CO,
    val newGenerator: (O) -> AbstractGenerator<O, P, DM, CO>,
    val packageWriter: PackageWriter<O, P, DM, CO>? = null,
) {
    class PackageWriter<O : CommonGeneratorOptions<P, DM>, P : Any, DM : AbstractDependencyManager, CO>(
        val write: (AbstractGenerator<O, P, DM, CO>, Any?, String, CO, FileWriter) -> List<OutputModel>,
        val writeResolving: suspend (AbstractGenerator<O, P, DM, CO>, Any?, String, CO, String) -> List<OutputModel>,
    )

    /** Canonical preset names, in registration order. */
    val presetNames: List<String> get() = presets.map { it.name }

    fun presetAliases(name: String): List<String> = findPreset(name)?.aliases ?: emptyList()

    fun presetSpec(name: String): PresetSpec<P>? = findPreset(name)

    private fun findPreset(name: String): PresetSpec<P>? {
        val wanted = normalizeConfigName(name)
        return presets.firstOrNull { spec ->
            normalizeConfigName(spec.name) == wanted || spec.aliases.any { normalizeConfigName(it) == wanted }
        }
    }

    /** Decodes and validates [config]; `null` (errors recorded) if invalid. */
    fun plan(config: ModelinaConfig, errors: ConfigErrors, logger: ModelLogger = ModelLogger.NONE): ModelinaPlan? {
        val errorCount = errors.list.size
        val decoded = decodeObject(config.options, "options", errors) { decodeOptions(defaults, it) } ?: defaults
        val processor = decodeProcessor(config.processor, errors)
        val presetInstances = config.presets.mapIndexedNotNull { i, preset ->
            val spec = findPreset(preset.name)
            if (spec == null) {
                errors.add("presets[$i].name", "unknown preset '${preset.name}' for ${language.id} (available: ${presetNames.ifEmpty { listOf("none") }.joinToString(", ")})")
                null
            } else {
                decodeObject(preset.options, "presets[$i].options", errors) { spec.create(it) }
            }
        }
        val complete = config.completeOptions?.let { map ->
            decodeObject(map, "completeOptions", errors) { decodeComplete(defaultComplete, it) }
        }
        if (config.fileOptions.asPackage && packageWriter == null) {
            errors.add("fileOptions.asPackage", "only supported for rust")
        }
        if (errors.list.size > errorCount) return null
        val options = withPresets(decoded, presetInstances, processor, logger)
        return Plan(options, newGenerator(options), complete, complete ?: defaultComplete, config.fileOptions.asPackage)
    }

    private inner class Plan(
        override val options: O,
        val generator: AbstractGenerator<O, P, DM, CO>,
        val complete: CO?,
        val completeForFiles: CO,
        val asPackage: Boolean,
    ) : ModelinaPlan {
        override fun generate(input: Any?): List<OutputModel> =
            if (complete == null) generator.generate(input) else generator.generateCompleteModels(input, complete)

        override suspend fun generateResolvingRefs(input: Any?, baseUri: String): List<OutputModel> =
            if (complete == null) generator.generateResolvingRefs(input, baseUri)
            else generator.generateCompleteModelsResolvingRefs(input, complete, baseUri)

        override fun generateToFiles(input: Any?, outputDirectory: String): List<OutputModel> =
            generateToFiles(input, outputDirectory, FileWriter.FILE_SYSTEM)

        override fun generateToFiles(input: Any?, outputDirectory: String, writer: FileWriter): List<OutputModel> =
            if (asPackage) packageWriter!!.write(generator, input, outputDirectory, completeForFiles, writer)
            else generator.writeToFiles(generator.generateCompleteModels(input, completeForFiles), outputDirectory, writer)

        override suspend fun generateToFilesResolvingRefs(input: Any?, outputDirectory: String, baseUri: String): List<OutputModel> =
            if (asPackage) packageWriter!!.writeResolving(generator, input, outputDirectory, completeForFiles, baseUri)
            else generator.generateToFilesResolvingRefs(input, outputDirectory, completeForFiles, baseUri)
    }
}

/** `indentation: {type, size}` on top of [default] (language defaults differ, e.g. Kotlin 4 spaces). */
internal fun ObjReader.indentation(default: Indentation): Indentation =
    obj("indentation") { r ->
        Indentation(
            type = r.enum<IndentationTypes>("type", default.type),
            size = r.int("size", default.size),
        )
    } ?: default

internal fun decodeProcessor(map: Map<String, Any?>, errors: ConfigErrors): ProcessorOptions {
    val defaults = ProcessorOptions()
    return decodeObject(map, "processor", errors) { r ->
        defaults.copy(
            jsonSchema = r.obj("jsonSchema") { j ->
                val d = defaults.jsonSchema
                JsonSchemaOptions(
                    allowInheritance = j.boolean("allowInheritance", d.allowInheritance),
                    ignoreAdditionalProperties = j.boolean("ignoreAdditionalProperties", d.ignoreAdditionalProperties),
                    ignoreAdditionalItems = j.boolean("ignoreAdditionalItems", d.ignoreAdditionalItems),
                    interpretSingleEnumAsConst = j.boolean("interpretSingleEnumAsConst", d.interpretSingleEnumAsConst),
                    propertyNameForAdditionalProperties = j.string("propertyNameForAdditionalProperties", d.propertyNameForAdditionalProperties),
                )
            } ?: defaults.jsonSchema,
            openapi = r.obj("openapi") { o ->
                OpenApiOptions(includeComponentSchemas = o.boolean("includeComponentSchemas", defaults.openapi.includeComponentSchemas))
            } ?: defaults.openapi,
            avro = r.boolean("avro", defaults.avro),
        )
    } ?: defaults
}
