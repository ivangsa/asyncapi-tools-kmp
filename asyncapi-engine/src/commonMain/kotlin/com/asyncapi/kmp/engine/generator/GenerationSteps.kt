package com.asyncapi.kmp.engine.generator

import com.asyncapi.kmp.engine.InternalEngineApi
import com.asyncapi.kmp.engine.CliServices
import com.asyncapi.kmp.engine.absolute
import com.asyncapi.kmp.engine.document.DocumentText
import com.asyncapi.kmp.engine.errors.ApplicationError
import com.asyncapi.kmp.engine.errors.CliErrorCode
import com.asyncapi.kmp.engine.errors.CliSignal
import com.asyncapi.kmp.engine.input.ProxySettings
import com.asyncapi.kmp.engine.input.Specification
import com.asyncapi.kmp.engine.input.applicationErrorCause
import com.asyncapi.kmp.engine.io.FileFailure
import com.asyncapi.kmp.engine.io.FileSystemException
import com.asyncapi.kmp.generator.AsyncApiSemantics
import com.asyncapi.kmp.generator.GenerationResult
import com.asyncapi.kmp.generator.GeneratorOutput
import com.asyncapi.kmp.generator.GeneratorSettings
import com.asyncapi.kmp.generator.TemplateGenerator
import com.asyncapi.kmp.generator.TemplateOptionType
import com.asyncapi.kmp.generator.TemplateSetManifest
import com.asyncapi.kmp.generator.loader.TemplateSet
import com.asyncapi.kmp.generator.loader.platformTemplateFileSystem
import com.asyncapi.kmp.modelina.config.ModelinaConfig
import com.asyncapi.kmp.modelina.config.ModelinaConfigException
import com.asyncapi.kmp.modelina.config.ModelinaRunner
import com.asyncapi.kmp.modelina.metamodel.OutputModel
import com.asyncapi.kmp.modelina.util.ModelLogger
import com.asyncapi.kmp.parser.AsyncApiDiagnostic
import com.asyncapi.kmp.parser.AsyncApiDiagnosticSeverity
import com.asyncapi.kmp.parser.AsyncApiDocument
import com.asyncapi.kmp.parser.AsyncApiParser
import kotlin.coroutines.cancellation.CancellationException

/**
 * Steps of `generate models` and `generate fromTemplate` shared by the commands and the public facade
 * [com.asyncapi.kmp.engine.api.AsyncApiGeneration] (Maven plugin). Failures are [ApplicationError]s with CLI codes.
 */
@InternalEngineApi
public object GenerationSteps {
    /** `generate models`: dereference, traits, schema formats, parser ids, then `validate()`. */
    suspend fun parseForModels(services: CliServices, spec: Specification, proxy: ProxySettings): AsyncApiParser {
        val parser = services.input.parser(spec, proxy)
        try {
            // QUIRK Q313 (fixed): a parser-js document walks AsyncAPI 3.x through the v2-API downgrade (OQ7) and yields 0 models
            parser.dereference().applyTraits().convertSchemaFormats().assignParserIds()
            parser.validate()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: ApplicationError) {
            throw error
        } catch (error: Throwable) {
            throw parseFailed(error)
        }
        return parser
    }

    fun document(parser: AsyncApiParser): AsyncApiDocument = try {
        parser.getDocument()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Throwable) {
        throw parseFailed(error)
    }

    /**
     * Modelina run; [directory] null = in memory. [baseUri] = the input: leftover `$ref`s resolve against it (OQ17).
     * The warnings of Modelina are added to [warnings], each message once.
     */
    suspend fun generateModels(
        config: ModelinaConfig,
        input: Any?,
        directory: String?,
        baseUri: String,
        warnings: MutableSet<String>,
    ): List<OutputModel> {
        val logger = object : ModelLogger {
            override fun warn(message: String, vararg context: Any?) { warnings += message }
            override fun error(message: String, vararg context: Any?) { warnings += message }
        }
        return try {
            if (directory == null) ModelinaRunner.generateResolvingRefs(config, input, baseUri, logger)
            else ModelinaRunner.generateToFilesResolvingRefs(config, input, directory, baseUri, logger)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: ModelinaConfigException) {
            throw ApplicationError(CliErrorCode.CLI_FLAG_VALUE_INVALID, error.message ?: "Invalid Modelina config.", cause = error)
        } catch (error: ApplicationError) {
            throw error
        } catch (error: Throwable) {
            throw ApplicationError(
                CliErrorCode.MODEL_GENERATION_FAILED,
                error.message ?: "An unknown error occurred during model generation.",
                cause = error,
            )
        }
    }

    /**
     * `generate fromTemplate`: same preparation as `generate models` (dereference, traits, schema formats, parser
     * ids); structural `validate()` is not run, the generator rejects non-3.x itself.
     */
    suspend fun parseForTemplate(services: CliServices, spec: Specification, proxy: ProxySettings): Map<String, Any?> {
        val parser = services.input.parser(spec, proxy)
        try {
            parser.dereference().applyTraits().convertSchemaFormats().assignParserIds()
        } catch (e: CancellationException) {
            throw e
        } catch (e: ApplicationError) {
            throw e
        } catch (e: Throwable) {
            throw e.applicationErrorCause() ?: parseFailed(e)
        }
        val document = document(parser)
        val errors = document.parserDiagnostics.filter { it.severity == AsyncApiDiagnosticSeverity.ERROR }
        if (errors.isNotEmpty()) {
            throw ApplicationError(
                CliErrorCode.DOCUMENT_PARSE_FAILED,
                "Failed to parse the AsyncAPI document: ${errors.first().message}",
                linkedMapOf("diagnostics" to errors.map { it.toPlain() }),
            )
        }
        @Suppress("UNCHECKED_CAST")
        return document.effectiveRoot as? Map<String, Any?> ?: throw ApplicationError(
            CliErrorCode.DOCUMENT_PARSE_FAILED,
            "Failed to parse the AsyncAPI document: the document is empty.",
        )
    }

    /** Resolved option values of [set] (`-p name=value` [params] over [config]), `file` options read (OQ27). */
    suspend fun templateOptions(services: CliServices, set: TemplateSet, params: List<String>, config: Map<String, Any?>): Map<String, Any?> {
        val resolved = set.manifest.resolveOptions(params, config)
        return readFileOptions(services, set.manifest, resolved.values ?: throw optionError(resolved.diagnostics))
    }

    /** Upstream `verifyTargetDir` unless [forceWrite] (OQ27(8)). [display] = the path as given. */
    fun checkOutput(services: CliServices, directory: String, display: String, forceWrite: Boolean) {
        if (forceWrite) return
        OutputSafety(services.fs, services.processes, services.env.home).rejection(directory, display)?.let { message ->
            throw ApplicationError(CliErrorCode.GENERATION_OUTPUT_UNSAFE, message, linkedMapOf("path" to directory))
        }
    }

    /** Renders [set] into [directory] ([checkOutput] already applied). Failures → [ApplicationError]. */
    fun renderTemplate(
        services: CliServices,
        runtime: TemplateRuntime,
        document: Map<String, Any?>,
        set: TemplateSet,
        options: Map<String, Any?>,
        directory: String,
        noOverwrite: List<String>,
    ): GenerationResult {
        val result = try {
            // The output rule was applied by checkOutput, so the generator's non-empty check is skipped.
            TemplateGenerator(runtime.helperLibraries()).generate(
                document,
                set,
                options,
                GeneratorOutput.directory(directory, OutputFileSystem(services.fs, platformTemplateFileSystem())),
                GeneratorSettings(forceWrite = true, noOverwrite = noOverwrite),
            )
        } catch (e: CliSignal) {
            throw e.error
        }
        if (!result.isSuccess) throw generationError(result.diagnostics)
        return result
    }

    /**
     * `file` options (OQ27): the value is a path (relative to the working directory); the generator gets the parsed
     * JSON/YAML content instead. Values that are already content (from `--config`) stay.
     */
    private suspend fun readFileOptions(services: CliServices, manifest: TemplateSetManifest, values: Map<String, Any?>): Map<String, Any?> {
        val out = LinkedHashMap(values)
        for (option in manifest.options) {
            if (option.type != TemplateOptionType.FILE) continue
            val path = out[option.name] as? String ?: continue
            val absolute = services.absolute(path)
            val text = try {
                services.fs.readText(absolute)
            } catch (e: FileSystemException) {
                val code = if (e.failure == FileFailure.NOT_FOUND) CliErrorCode.FILE_NOT_FOUND else CliErrorCode.FILE_READ_FAILED
                throw ApplicationError(code, "Could not read file $path of option '${option.name}': ${e.message}", linkedMapOf("path" to absolute), cause = e)
            }
            out[option.name] = try {
                DocumentText.load(text)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                throw ApplicationError(
                    CliErrorCode.CLI_FLAG_VALUE_INVALID,
                    "Invalid JSON/YAML file $path of option '${option.name}': ${e.message}",
                    linkedMapOf("path" to absolute),
                    cause = e,
                )
            }
        }
        return out
    }

    private fun parseFailed(error: Throwable) = ApplicationError(
        CliErrorCode.DOCUMENT_PARSE_FAILED,
        "Failed to parse the AsyncAPI document: ${error.message}",
        cause = error,
    )

    private fun optionError(diagnostics: List<AsyncApiDiagnostic>): ApplicationError {
        val errors = diagnostics.filter { it.severity == AsyncApiDiagnosticSeverity.ERROR }
        return ApplicationError(
            CliErrorCode.GENERATOR_PARAMETER_INVALID,
            errors.joinToString("\n") { it.message }.ifEmpty { "Invalid template option." },
            linkedMapOf("diagnostics" to diagnostics.map { it.toPlain() }),
        )
    }

    private fun generationError(diagnostics: List<AsyncApiDiagnostic>): ApplicationError {
        val errors = diagnostics.filter { it.severity == AsyncApiDiagnosticSeverity.ERROR }
        val first = errors.firstOrNull()
        val code = when (first?.code) {
            AsyncApiSemantics.VERSION_UNSUPPORTED, TemplateSetManifest.VERSION_OUT_OF_RANGE ->
                CliErrorCode.TEMPLATE_DOCUMENT_VERSION_UNSUPPORTED
            TemplateSetManifest.OPTION_INVALID, TemplateSetManifest.OPTION_UNKNOWN, TemplateSetManifest.OPTION_REQUIRED ->
                CliErrorCode.GENERATOR_PARAMETER_INVALID
            TemplateGenerator.OUTPUT_NOT_EMPTY -> CliErrorCode.GENERATION_OUTPUT_UNSAFE
            else -> CliErrorCode.GENERATION_FAILED
        }
        return ApplicationError(
            code,
            errors.joinToString("\n") { it.message }.ifEmpty { "Generation failed." },
            linkedMapOf("diagnostics" to diagnostics.map { it.toPlain() }),
        )
    }
}
