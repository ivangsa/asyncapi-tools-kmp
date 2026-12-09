package com.asyncapi.kmp.cli.commands

import com.asyncapi.kmp.cli.CliIo
import com.asyncapi.kmp.cli.CliServices
import com.asyncapi.kmp.cli.document.DocumentText
import com.asyncapi.kmp.cli.errors.ApplicationError
import com.asyncapi.kmp.cli.errors.CliErrorCode
import com.asyncapi.kmp.cli.errors.CliSignal
import com.asyncapi.kmp.cli.generator.OutputSafety
import com.asyncapi.kmp.cli.generator.TemplateRuntime
import com.asyncapi.kmp.cli.generator.toPlain
import com.asyncapi.kmp.cli.input.ProxyOptions
import com.asyncapi.kmp.cli.input.ProxySettings
import com.asyncapi.kmp.cli.input.Specification
import com.asyncapi.kmp.cli.input.applicationErrorCause
import com.asyncapi.kmp.cli.io.FileFailure
import com.asyncapi.kmp.cli.io.FileSystemException
import com.asyncapi.kmp.cli.output.StructuredOutput
import com.asyncapi.kmp.generator.AsyncApiSemantics
import com.asyncapi.kmp.generator.GeneratorOutput
import com.asyncapi.kmp.generator.GeneratorSettings
import com.asyncapi.kmp.generator.TemplateGenerator
import com.asyncapi.kmp.generator.TemplateOptionType
import com.asyncapi.kmp.generator.TemplateSetManifest
import com.asyncapi.kmp.parser.AsyncApiDiagnostic
import com.asyncapi.kmp.parser.AsyncApiDiagnosticSeverity
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.arguments.optional
import com.github.ajalt.clikt.parameters.groups.provideDelegate
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.multiple
import com.github.ajalt.clikt.parameters.options.option
import kotlin.coroutines.cancellation.CancellationException

/**
 * `asyncapi generate fromTemplate [asyncapi] [set]`.
 *
 * The set is a built-in name, directory, zip, `https://` zip or `git+https://` URL (D36). Options are `-p name=value`
 * and `--config`. Output defaults to the current directory. This CLI never prompts, so a missing document or set is
 * an error (upstream prompts unless `--no-interactive` or `--json`).
 *
 * npm flags (`--install`, registry, hooks, `--map-base-url`, `--debug`, `--watch`) are rejected (D40).
 * `--trust-template-scripts` is accepted; scripts are not run until G.012. Helper libraries come from
 * [TemplateRuntime.helperLibraries] (G.005 plugs in there).
 *
 * Upstream: src/apps/cli/commands/generate/fromTemplate.ts, internal/base/BaseGeneratorCommand.ts
 */
internal class GenerateFromTemplate(io: CliIo, private val services: CliServices) :
    AsyncApiCommand("fromTemplate", "Generates whatever you want using template sets.", io) {
    private val asyncapi by argument(
        "asyncapi",
        help = "Path, URL or context name of the AsyncAPI document, or - for stdin",
    ).optional()
    private val template by argument(
        "template",
        help = "Template set: built-in name, directory, .zip, https zip URL, or git+https://host/org/repo.git#ref",
    ).optional()
    private val output by option("-o", "--output", help = "Directory where to put the generated files (defaults to the current directory)")
    private val params by option("-p", "--param", help = "Template option, name=value. Repeatable.").multiple()
    private val forceWrite by option(
        "--force-write",
        help = "Write into the output directory even if it is not empty or the git work tree has unstaged changes",
    ).flag()
    private val noOverwrite by option("-n", "--no-overwrite", help = "Glob of files to skip when regenerating. Repeatable.").multiple()
    private val configPath by option("--config", help = "YAML or JSON file of template options. -p overrides it.")
    private val trustScripts by option(
        "--trust-template-scripts",
        help = "Trust helper scripts shipped by a remote template set (D38). Running them is G.012.",
    ).flag()
    private val noCache by option("--no-cache", help = "Do not read or write the template cache (D36).").flag()
    private val noInteractive by option("--no-interactive", help = "Disable interactive mode (no-op: this CLI never prompts).").flag()

    private val install by option("-i", "--install", help = "Not supported (no npm install, D40).").flag()
    private val debug by option("--debug", help = "Not supported (D40).").flag()
    private val watch by option("-w", "--watch", help = "Not supported (no watch mode, D40).").flag()
    private val disableHook by option("-d", "--disable-hook", help = "Not supported (no hooks, D40).").multiple()
    private val mapBaseUrl by option("--map-base-url", help = "Not supported (D40).")
    private val registryUrl by option("--registry-url", help = "Not supported (no npm registry, D40).")
    private val registryAuth by option("--registry-auth", help = "Not supported (no npm registry, D40).")
    private val registryToken by option("--registry-token", help = "Not supported (no npm registry, D40).")
    private val proxy by ProxyOptions()

    override suspend fun execute(): StructuredOutput = try {
        generate()
    } catch (e: CliSignal) {
        throw e.error
    }

    private suspend fun generate(): StructuredOutput {
        rejectNpmFlags()
        if (noInteractive) {
            // accepted and ignored: generation is never interactive
        }
        val documentInput = asyncapi?.takeIf { it.isNotEmpty() }
        val setSpec = template?.takeIf { it.isNotEmpty() }
        val missing = listOfNotNull(
            "AsyncAPI document".takeIf { documentInput == null },
            "template".takeIf { setSpec == null },
        )
        if (missing.isNotEmpty()) {
            throw ApplicationError(
                CliErrorCode.CLI_ARGUMENT_REQUIRED,
                "Missing required generation input: ${missing.joinToString(", ")}.",
            )
        }
        val proxySettings = proxy.settings(services.env)
        val runtime = TemplateRuntime(services)
        val (loader, loadOptions) = runtime.loader(proxySettings, noCache, trustScripts)
        val loaded = try {
            loader.load(localSpec(setSpec!!), loadOptions)
        } catch (e: CliSignal) {
            throw e.error
        }
        val set = loaded.set
        if (set == null) throw runtime.loadError(loaded.diagnostics)
        val config = loadConfig()
        val resolved = set.manifest.resolveOptions(params, config)
        val optionValues = readFileOptions(set.manifest, resolved.values ?: throw optionError(resolved.diagnostics))
        // QUIRK Q352 (fixed): upstream turns every load failure into SPEC_FILE_NOT_FOUND unless the message looks like a parse error
        val spec = services.input.load(documentInput, proxySettings)
        val document = parseDocument(spec, proxySettings)
        val display = output?.takeIf { it.isNotEmpty() } ?: "."
        val directory = services.absolute(display)
        if (!forceWrite) {
            OutputSafety(services.fs, services.processes).rejection(directory, display)?.let { message ->
                throw ApplicationError(CliErrorCode.GENERATION_OUTPUT_UNSAFE, message, linkedMapOf("path" to directory))
            }
        }
        val result = try {
            // The CLI already applied the git / empty-directory rule, so the generator's non-empty check is skipped.
            TemplateGenerator(runtime.helperLibraries()).generate(
                document,
                set,
                optionValues,
                GeneratorOutput.directory(directory),
                GeneratorSettings(forceWrite = true, noOverwrite = noOverwrite),
            )
        } catch (e: CliSignal) {
            throw e.error
        }
        if (!result.isSuccess) throw generationError(result.diagnostics)
        val line = "Check out your shiny new generated files at $display."
        log(line)
        val warnings = (loaded.diagnostics + result.diagnostics)
            .filter { it.severity == AsyncApiDiagnosticSeverity.WARNING }
        return StructuredOutput.success(
            "Files generated successfully.",
            linkedMapOf(
                "source" to describeSource(services, documentInput, spec),
                "template" to setSpec,
                "outputDirectory" to directory,
                "generatedFiles" to services.listTree(directory),
                "logs" to listOf(line),
                "watching" to false,
                "diagnostics" to (loaded.diagnostics + result.diagnostics).map { it.toPlain() },
                "warnings" to warnings.map { it.toPlain() },
            ),
        )
    }

    /** A local directory or zip is resolved against the run's cwd (the loader uses the process cwd). */
    private fun localSpec(spec: String): String {
        if (spec.startsWith("git+") || spec.startsWith("https://") || spec.startsWith("http://")) return spec
        val absolute = try {
            services.absolute(spec)
        } catch (e: FileSystemException) {
            return spec
        }
        return if (services.fs.isDirectory(absolute) || services.fs.isFile(absolute)) absolute else spec
    }

    private fun rejectNpmFlags() {
        val rejected = buildList {
            if (install) add("--install")
            if (debug) add("--debug")
            if (watch) add("--watch")
            if (disableHook.isNotEmpty()) add("--disable-hook")
            if (mapBaseUrl != null) add("--map-base-url")
            if (registryUrl != null) add("--registry-url")
            if (registryAuth != null) add("--registry-auth")
            if (registryToken != null) add("--registry-token")
        }
        if (rejected.isEmpty()) return
        throw ApplicationError(
            CliErrorCode.CLI_FLAG_INVALID,
            "${rejected.joinToString(", ")} is not supported: this CLI does not install npm packages, run hooks, " +
                "rewrite schema URLs or watch files (D40). A template set is a directory, a zip, an https zip URL " +
                "or a git+https URL. Pass options with -p name=value or --config.",
            linkedMapOf("flags" to rejected),
        )
    }

    /**
     * `file` options (OQ27): the value is a path (relative to the working directory); the generator gets the parsed
     * JSON/YAML content instead. Values that are already content (from `--config`) stay.
     */
    private suspend fun readFileOptions(manifest: TemplateSetManifest, values: Map<String, Any?>): Map<String, Any?> {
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

    private suspend fun loadConfig(): Map<String, Any?> {
        val path = configPath ?: return emptyMap()
        val absolute = services.absolute(path)
        val text = try {
            services.fs.readText(absolute)
        } catch (e: FileSystemException) {
            val code = if (e.failure == FileFailure.NOT_FOUND) CliErrorCode.FILE_NOT_FOUND else CliErrorCode.FILE_READ_FAILED
            throw ApplicationError(code, "Could not read config file $path: ${e.message}", linkedMapOf("path" to absolute), cause = e)
        }
        val value = try {
            DocumentText.load(text)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            throw ApplicationError(
                CliErrorCode.CLI_FLAG_VALUE_INVALID,
                "Invalid config file $path: ${e.message}",
                linkedMapOf("path" to absolute),
                cause = e,
            )
        }
        val map = value as? Map<*, *> ?: throw ApplicationError(
            CliErrorCode.CLI_FLAG_VALUE_INVALID,
            "Config file $path must be an object.",
            linkedMapOf("path" to absolute),
        )
        val copy = linkedMapOf<String, Any?>()
        map.forEach { (key, item) -> if (key is String) copy[key] = item }
        return copy
    }

    /**
     * Same preparation as `generate models`: dereference, traits, schema formats, parser ids.
     * Structural `validate()` is not run; the generator rejects non-3.x itself.
     */
    private suspend fun parseDocument(spec: Specification, proxy: ProxySettings): Map<String, Any?> {
        val parser = services.input.parser(spec, proxy)
        try {
            parser.dereference().applyTraits().convertSchemaFormats().assignParserIds()
        } catch (e: CancellationException) {
            throw e
        } catch (e: ApplicationError) {
            throw e
        } catch (e: Throwable) {
            throw e.applicationErrorCause() ?: ApplicationError(
                CliErrorCode.DOCUMENT_PARSE_FAILED,
                "Failed to parse the AsyncAPI document: ${e.message}",
                cause = e,
            )
        }
        val document = try {
            parser.getDocument()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            throw ApplicationError(
                CliErrorCode.DOCUMENT_PARSE_FAILED,
                "Failed to parse the AsyncAPI document: ${e.message}",
                cause = e,
            )
        }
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
}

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
