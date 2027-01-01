package com.asyncapi.kmp.engine.api

import com.asyncapi.kmp.engine.CliServices
import com.asyncapi.kmp.engine.absolute
import com.asyncapi.kmp.engine.listTree
import com.asyncapi.kmp.engine.loadConfigFile
import com.asyncapi.kmp.engine.errors.ApplicationError
import com.asyncapi.kmp.engine.errors.CliErrorCode
import com.asyncapi.kmp.engine.generator.GenerationSteps
import com.asyncapi.kmp.engine.generator.ModelsConfigBuilder
import com.asyncapi.kmp.engine.generator.TemplateRuntime
import com.asyncapi.kmp.engine.input.ProxySettings
import com.asyncapi.kmp.engine.io.CliEnvironment
import com.asyncapi.kmp.engine.io.platformEnvironment
import com.asyncapi.kmp.engine.io.platformFileSystem
import com.asyncapi.kmp.generator.GeneratedFileStatus
import com.asyncapi.kmp.modelina.config.ModelinaLanguage
import com.asyncapi.kmp.parser.AsyncApiDiagnostic
import com.asyncapi.kmp.parser.AsyncApiDiagnosticSeverity
import kotlin.jvm.JvmOverloads

/**
 * Library form of `asyncapi generate models` and `asyncapi generate fromTemplate` for build tools (Maven plugin):
 * the same steps as the CLI commands ([GenerationSteps], [ModelsConfigBuilder], [TemplateRuntime]: input resolution,
 * parser preparation, Modelina config, template-set loading, output rule, writer). Relative paths (input, output,
 * `jar:file:` archives, config files) resolve against [workingDirectory]. Inputs: file, `https://` URL,
 * `classpath:` / `jar:` URI (JVM). Failures throw [GenerationException] with the CLI error code and exit code.
 * No proxy flags: HTTP uses the platform defaults; auth comes from the CLI auth file (D30).
 */
public class AsyncApiGeneration(workingDirectory: String) {
    private val services: CliServices = CliServices(WorkingDirectory(platformEnvironment(), workingDirectory), platformFileSystem())

    /** `generate models <language> <input> -o <outputDirectory>`. */
    public suspend fun models(request: ModelsRequest): GenerationReport = run {
        val language = ModelinaLanguage.fromId(request.language) ?: throw ApplicationError(
            CliErrorCode.GENERATION_LANGUAGE_UNSUPPORTED,
            "Unsupported model generation language: ${request.language}.",
        )
        val spec = services.input.load(request.input, ProxySettings.NONE)
        val configMap = request.configFile?.let { ModelsConfigBuilder.copyConfig(services.loadConfigFile(it)) } ?: linkedMapOf()
        val document = GenerationSteps.document(GenerationSteps.parseForModels(services, spec, ProxySettings.NONE))
        val errors = document.parserDiagnostics.filter { it.severity == AsyncApiDiagnosticSeverity.ERROR }
        if (errors.isNotEmpty()) {
            throw ApplicationError(
                CliErrorCode.ASYNCAPI_DOCUMENT_INVALID,
                "Input is not a correct AsyncAPI document so it cannot be processed:\n" + errors.joinToString("\n") { describe(it) },
            )
        }
        val config = ModelsConfigBuilder(language, request.language, configMap).build(
            request.presets,
            request.options.map { (key, value) -> "$key=$value" },
            request.packageName,
            request.namespace,
        )
        val directory = services.absolute(request.outputDirectory)
        val warnings = LinkedHashSet<String>()
        val models = GenerationSteps.generateModels(config, document.effectiveRoot, directory, spec.baseUri, warnings)
        GenerationReport(
            directory,
            services.listTree(directory),
            models.map { it.modelName },
            document.parserDiagnostics.map { describe(it) } + warnings,
        )
    }

    /** `generate fromTemplate <input> <templateSet> -o <outputDirectory>` (manifest `models` included). */
    public suspend fun fromTemplate(request: TemplateRequest): GenerationReport = run {
        val runtime = TemplateRuntime(services)
        val loaded = runtime.load(request.templateSet, ProxySettings.NONE, request.noCache, request.trustTemplateScripts)
        val set = loaded.set!!
        val config = linkedMapOf<String, Any?>()
        request.configFile?.let { path -> services.loadConfigFile(path).forEach { (k, v) -> if (k is String) config[k] = v } }
        val options = GenerationSteps.templateOptions(
            services, set, request.options.map { (key, value) -> "$key=$value" }, config,
        )
        val spec = services.input.load(request.input, ProxySettings.NONE)
        val document = GenerationSteps.parseForTemplate(services, spec, ProxySettings.NONE)
        val directory = services.absolute(request.outputDirectory)
        GenerationSteps.checkOutput(services, directory, request.outputDirectory, request.forceWrite)
        val result = GenerationSteps.renderTemplate(services, runtime, document, set, options, directory, request.noOverwrite)
        GenerationReport(
            directory,
            result.files.filter { it.status == GeneratedFileStatus.WRITTEN }.map { services.fs.resolve(directory, it.path) }.sorted(),
            emptyList(),
            (loaded.diagnostics + result.diagnostics).filter { it.severity != AsyncApiDiagnosticSeverity.ERROR }.map { describe(it) },
        )
    }

    private inline fun run(block: () -> GenerationReport): GenerationReport = try {
        block()
    } catch (e: ApplicationError) {
        throw GenerationException(e.code.name, e.exitCode, e.message, e)
    }

    private fun describe(d: AsyncApiDiagnostic): String =
        // the same text as the warnings of [models]: a build that runs both reports it once
        if (d.code == MODELS_WARNING) d.message
        else "${d.severity.name.lowercase()} ${d.code}${d.pointer?.takeIf { it.isNotEmpty() }?.let { " at $it" } ?: ""}: ${d.message}"
}

/** Input of [AsyncApiGeneration.models]; mirrors the `generate models` flags. */
public class ModelsRequest @JvmOverloads constructor(
    /** File path, `https://` URL, `classpath:` or `jar:` URI. */
    public val input: String,
    /** Modelina language id (`java`, `typescript`, ...). */
    public val language: String,
    public val outputDirectory: String,
    /** `--packageName` (Java, Kotlin, Go, Python, Dart, Scala). */
    public val packageName: String? = null,
    /** `--namespace` (C#, C++, PHP). */
    public val namespace: String? = null,
    /** `--preset` values: `name` or `name:k=v,k2=v2`. */
    public val presets: List<String> = emptyList(),
    /** `--option` values (dotted keys nest maps). */
    public val options: Map<String, String> = emptyMap(),
    /** `--config` file (D29 Modelina config, YAML/JSON). */
    public val configFile: String? = null,
)

/** Input of [AsyncApiGeneration.fromTemplate]; mirrors the `generate fromTemplate` flags. */
public class TemplateRequest @JvmOverloads constructor(
    /** File path, `https://` URL, `classpath:` or `jar:` URI. */
    public val input: String,
    /** Built-in name, directory, `.zip`, `https://` zip, `git+https://`, `classpath:` or `jar:` (JVM). */
    public val templateSet: String,
    public val outputDirectory: String,
    /** `-p name=value` template options. */
    public val options: Map<String, String> = emptyMap(),
    /** `--no-overwrite` globs. */
    public val noOverwrite: List<String> = emptyList(),
    /** `--force-write`: skip the non-empty / git-unstaged output rule. */
    public val forceWrite: Boolean = true,
    public val trustTemplateScripts: Boolean = false,
    public val noCache: Boolean = false,
    /** `--config` file of template options. */
    public val configFile: String? = null,
)

/**
 * Outcome of a run: [files] = absolute paths of written files (models: every file under [outputDirectory]),
 * [models] = generated model names (`models` only), [warnings] = non-error diagnostics and the warnings
 * of Modelina, one line each.
 */
public class GenerationReport(
    public val outputDirectory: String,
    public val files: List<String>,
    public val models: List<String>,
    public val warnings: List<String>,
)

/** A failed run: [code] = CLI error code name (e.g. `ASYNCAPI_DOCUMENT_INVALID`), [exitCode] = the CLI exit code. */
public class GenerationException(
    public val code: String,
    public val exitCode: Int,
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause)

/** Code of the Modelina warnings of a template set (`TemplateGenerator`). */
private const val MODELS_WARNING = "TEMPLATE_MODELS_WARNING"

private class WorkingDirectory(private val base: CliEnvironment, override val cwd: String) : CliEnvironment by base
