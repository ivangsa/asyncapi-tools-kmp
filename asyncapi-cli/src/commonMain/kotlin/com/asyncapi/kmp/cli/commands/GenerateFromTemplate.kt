package com.asyncapi.kmp.cli.commands

import com.asyncapi.kmp.engine.absolute
import com.asyncapi.kmp.engine.describeSource
import com.asyncapi.kmp.engine.loadConfigFile
import com.asyncapi.kmp.cli.CliIo
import com.asyncapi.kmp.engine.CliServices
import com.asyncapi.kmp.engine.errors.ApplicationError
import com.asyncapi.kmp.engine.errors.CliErrorCode
import com.asyncapi.kmp.engine.errors.CliSignal
import com.asyncapi.kmp.engine.generator.GenerationSteps
import com.asyncapi.kmp.engine.generator.TemplateRuntime
import com.asyncapi.kmp.engine.generator.toPlain
import com.asyncapi.kmp.cli.input.ProxyOptions
import com.asyncapi.kmp.cli.output.StructuredOutput
import com.asyncapi.kmp.generator.GeneratedFileStatus
import com.asyncapi.kmp.parser.AsyncApiDiagnosticSeverity
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.arguments.optional
import com.github.ajalt.clikt.parameters.groups.provideDelegate
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.multiple
import com.github.ajalt.clikt.parameters.options.option

/**
 * `asyncapi generate fromTemplate [asyncapi] [set]`.
 *
 * The set is a built-in name, directory, zip, `https://` zip or `git+https://` URL (D36). Options are `-p name=value`
 * and `--config`. Output defaults to the current directory. This CLI never prompts, so a missing document or set is
 * an error (upstream prompts unless `--no-interactive` or `--json`).
 *
 * npm flags (`--install`, registry, hooks, `--map-base-url`, `--debug`, `--watch`) are rejected (D40).
 * `--trust-template-scripts` lets a remote set's `helpers/` scripts (`.js`) run (D38, G.012); without it such a set fails
 * (`TEMPLATE_SCRIPTS_UNTRUSTED`, exit 21). Helper libraries come from
 * [TemplateRuntime.helperLibraries]. `--config` failures use the same codes as `generate models` ([loadConfigFile]).
 * `--json` `generatedFiles` = files written by this run; `keptFiles` = existing files left as they were.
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
        help = "Run helper scripts (helpers/*.js) shipped by a remote (https, git) template set (D38).",
    ).flag()
    private val noCache by option("--no-cache", help = "Download remote template sets again and refresh the template cache (D36).").flag()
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
        val loaded = runtime.load(setSpec!!, proxySettings, noCache, trustScripts)
        val set = loaded.set!!
        val optionValues = GenerationSteps.templateOptions(services, set, params, loadConfig())
        // QUIRK Q352 (fixed): upstream turns every load failure into SPEC_FILE_NOT_FOUND unless the message looks like a parse error
        val spec = services.input.load(documentInput, proxySettings)
        val document = GenerationSteps.parseForTemplate(services, spec, proxySettings)
        val display = output?.takeIf { it.isNotEmpty() } ?: "."
        val directory = services.absolute(display)
        GenerationSteps.checkOutput(services, directory, display, forceWrite)
        val result = GenerationSteps.renderTemplate(services, runtime, document, set, optionValues, directory, noOverwrite)
        val line = "Check out your shiny new generated files at $display."
        log(line)
        val warnings = (loaded.diagnostics + result.diagnostics)
            .filter { it.severity == AsyncApiDiagnosticSeverity.WARNING }
        warnings.map { it.message }.distinct().forEach { logErr("Warning: $it") }
        return StructuredOutput.success(
            "Files generated successfully.",
            linkedMapOf(
                "source" to describeSource(services, documentInput, spec),
                "template" to setSpec,
                "outputDirectory" to directory,
                "generatedFiles" to result.files.filter { it.status == GeneratedFileStatus.WRITTEN }.map { services.fs.resolve(directory, it.path) }.sorted(),
                "keptFiles" to result.files.filter { it.status != GeneratedFileStatus.WRITTEN }.map {
                    linkedMapOf("path" to services.fs.resolve(directory, it.path), "status" to it.status.name.lowercase())
                },
                "logs" to listOf(line),
                "watching" to false,
                "diagnostics" to (loaded.diagnostics + result.diagnostics).map { it.toPlain() },
                "warnings" to warnings.map { it.toPlain() },
            ),
        )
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

    private suspend fun loadConfig(): Map<String, Any?> {
        val path = configPath ?: return emptyMap()
        val copy = linkedMapOf<String, Any?>()
        services.loadConfigFile(path).forEach { (key, item) -> if (key is String) copy[key] = item }
        return copy
    }
}
