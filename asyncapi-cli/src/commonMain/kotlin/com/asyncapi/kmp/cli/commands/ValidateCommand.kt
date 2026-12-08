package com.asyncapi.kmp.cli.commands

import com.asyncapi.kmp.cli.CliIo
import com.asyncapi.kmp.cli.CliServices
import com.asyncapi.kmp.cli.errors.ApplicationError
import com.asyncapi.kmp.cli.errors.CliErrorCode
import com.asyncapi.kmp.cli.input.ProxyOptions
import com.asyncapi.kmp.cli.output.CliDiagnostic
import com.asyncapi.kmp.cli.output.DiagnosticLevel
import com.asyncapi.kmp.cli.output.DiagnosticsFormat
import com.asyncapi.kmp.cli.output.FailSeverity
import com.asyncapi.kmp.cli.output.StructuredOutput
import com.asyncapi.kmp.cli.output.diagnosticSummary
import com.asyncapi.kmp.cli.output.formatDiagnostics
import com.asyncapi.kmp.cli.output.governanceMessage
import com.asyncapi.kmp.parser.AsyncApiParser
import com.asyncapi.kmp.parser.AsyncApiParserOptions
import com.asyncapi.kmp.parser.InvalidTraitHandling
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.arguments.optional
import com.github.ajalt.clikt.parameters.groups.provideDelegate
import com.github.ajalt.clikt.parameters.options.default
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.multiple
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.types.choice
import kotlin.coroutines.cancellation.CancellationException

/**
 * `asyncapi validate [spec-file]`: structural validation via parser `validate()` (D28).
 * `--diagnostics-format stylish|json`, `--fail-severity`, `--log-diagnostics` / `--no-log-diagnostics`,
 * `-s/--save-output`, `--proxyHost/--proxyPort`. `--watch`, `--score`, `--suppress*` are rejected.
 *
 * Upstream: src/apps/cli/commands/validate.ts, flags/validate.flags.ts, flags/parser.flags.ts,
 * domains/services/validation.service.ts
 */
internal class Validate(io: CliIo, private val services: CliServices) :
    AsyncApiCommand("validate", "validate asyncapi file", io) {
    private val specFile by argument("spec-file", help = "spec path, url, or context-name").optional()
    private val logDiagnostics by option("--log-diagnostics", help = "log validation diagnostics or not")
        .flag("--no-log-diagnostics", default = true)
    // QUIRK Q321 (fixed): only stylish|json; other Spectral formats are a flag error
    private val diagnosticsFormat by option("--diagnostics-format", help = "format to use for validation diagnostics")
        .choice(*DiagnosticsFormat.ids.toTypedArray())
        .default(DiagnosticsFormat.STYLISH.id)
    private val failSeverity by option("--fail-severity", help = "diagnostics of this level or above will trigger a failure exit code")
        .choice(*FailSeverity.ids.toTypedArray())
        .default(FailSeverity.ERROR.id)
    private val saveOutput by option("-s", "--save-output", help = "The output file name. Omitting this flag the result will be printed in the console.")
    private val proxy by ProxyOptions()
    private val watch by option("-w", "--watch", help = "not available (no watch mode)").flag()
    private val score by option("--score", help = "not available (no semantic rules)").flag()
    // QUIRK Q322/Q323 (fixed): suppress* dropped the default Spectral ruleset / error codes; flags rejected (D28)
    private val suppressWarnings by option("--suppressWarnings", help = "not available (no semantic rules)").multiple()
    private val suppressAllWarnings by option("--suppressAllWarnings", help = "not available (no semantic rules)").flag()

    override suspend fun execute(): StructuredOutput {
        rejectUnsupported()
        val proxySettings = proxy.settings(services.env)
        val spec = services.input.load(specFile, proxySettings)
        val parser = services.input.parser(
            spec,
            proxySettings,
            AsyncApiParserOptions(invalidTraitHandling = InvalidTraitHandling.COLLECT_AND_SKIP),
        )
        parser.validate()
        collectTraitAndSchemaDiagnostics(parser)
        val defaultSource = spec.location ?: "-"
        val diagnostics = parser.getDocument().parserDiagnostics.map { CliDiagnostic.from(it, defaultSource) }
        val fail = FailSeverity.of(failSeverity)
        val format = DiagnosticsFormat.of(diagnosticsFormat) ?: DiagnosticsFormat.STYLISH
        val invalid = diagnostics.any { it.severity.rank <= fail.rank }
        val hasIssues = diagnostics.isNotEmpty()
        val formatted = formatDiagnostics(diagnostics, format, defaultSource)
        val output = emitDiagnostics(spec.describe(), formatted, format, hasIssues, invalid)

        val data = linkedMapOf(
            "source" to describeSource(services, specFile, spec),
            "valid" to !invalid,
            "score" to null, // QUIRK Q326 (fixed): no semantic score
            "failSeverity" to fail.id,
            "diagnostics" to diagnostics.map { it.toEnvelope() },
            "summary" to diagnosticSummary(diagnostics),
            "output" to output,
            "warnings" to emptyList<Any>(),
        )
        if (invalid) throw failure(diagnostics, fail, data)
        return StructuredOutput.success("The AsyncAPI document is valid.", data)
    }

    private fun rejectUnsupported() {
        val rejected = buildList {
            if (watch) add("--watch")
            if (score) add("--score")
            if (suppressAllWarnings) add("--suppressAllWarnings")
            if (suppressWarnings.isNotEmpty()) add("--suppressWarnings")
        }
        if (rejected.isEmpty()) return
        throw ApplicationError(
            CliErrorCode.CLI_FLAG_INVALID,
            "${rejected.joinToString(", ")} not supported: validate is structural only (D28). " +
                "No watch mode, score, or Spectral/semantic rules.",
            linkedMapOf("flags" to rejected),
        )
    }

    /**
     * D28 (4): traits and schemaFormat diagnostics live on the effective graph, so `$ref`s must be
     * resolved first. Unresolved refs already come from [AsyncApiParser.validate]; a failed
     * dereference is ignored so it cannot mask those codes.
     */
    private suspend fun collectTraitAndSchemaDiagnostics(parser: AsyncApiParser) {
        try {
            parser.dereference()
            parser.applyTraits()
            parser.convertSchemaFormats()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Throwable) {
            // invalid-ref / load failures already recorded by validate()
        }
    }

    /**
     * Human diagnostics + optional `-s`. `--json` suppresses console via [log]/[logErr].
     * QUIRK Q324 (fixed): `-s` writes even with `--no-log-diagnostics`.
     */
    private fun emitDiagnostics(
        sourceString: String,
        formatted: String,
        format: DiagnosticsFormat,
        hasIssues: Boolean,
        invalid: Boolean,
    ): Map<String, Any?>? {
        if (logDiagnostics) {
            val message = governanceMessage(sourceString, hasIssues, invalid)
            if (invalid) logErr(message) else log(message)
        }
        val save = saveOutput
        if (save != null) {
            validateSaveExtension(save, format)
            val absolute = services.absolute(save)
            val overwritten = services.fs.isFile(absolute)
            services.writeOutput(save, formatted)
            if (logDiagnostics) log("Diagnostics saved to $save")
            return linkedMapOf("path" to absolute, "format" to format.id, "overwritten" to overwritten)
        }
        if (logDiagnostics && formatted.isNotEmpty()) log(formatted.removeSuffix("\n"))
        return null
    }

    /** QUIRK Q325 (fixed): extension compared case-insensitively. */
    private fun validateSaveExtension(path: String, format: DiagnosticsFormat) {
        val base = path.substringAfterLast('/').substringAfterLast('\\')
        val dot = base.lastIndexOf('.')
        val actual = if (dot <= 0) "" else base.substring(dot)
        if (!actual.equals(format.extension, ignoreCase = true)) {
            throw ApplicationError(
                CliErrorCode.DIAGNOSTICS_EXTENSION_MISMATCH,
                "Invalid file extension for format \"${format.id}\". Expected extension: \"${format.extension}\"",
                linkedMapOf("path" to path, "format" to format.id, "expectedExtension" to format.extension),
            )
        }
    }

    /**
     * QUIRK Q320 (fixed): load / missing-or-unsupported version → exit 10, not SCHEMA_VALIDATION_FAILED (11).
     * Unresolved `$ref` → 12; fail-severity-only → GOVERNANCE_VALIDATION_FAILED; else schema (11).
     */
    private fun failure(
        diagnostics: List<CliDiagnostic>,
        fail: FailSeverity,
        data: Map<String, Any?>,
    ): ApplicationError {
        val errors = diagnostics.filter { it.severity == DiagnosticLevel.ERROR }
        return when {
            errors.any { it.code == "parser" } -> ApplicationError(
                CliErrorCode.DOCUMENT_PARSE_FAILED,
                errors.first { it.code == "parser" }.message,
                data,
            )
            errors.any { it.code == "asyncapi-is-asyncapi" } -> ApplicationError(
                CliErrorCode.ASYNCAPI_DOCUMENT_INVALID,
                "The AsyncAPI document failed validation.",
                data,
            )
            errors.any { it.code == "invalid-ref" } -> ApplicationError(
                CliErrorCode.REFERENCE_RESOLUTION_FAILED,
                "The AsyncAPI document failed validation: one or more references could not be resolved.",
                data,
            )
            errors.isEmpty() -> ApplicationError(
                CliErrorCode.GOVERNANCE_VALIDATION_FAILED,
                "The AsyncAPI document has ruleset diagnostics at or above the \"${fail.id}\" fail severity.",
                data,
            )
            else -> ApplicationError(
                CliErrorCode.SCHEMA_VALIDATION_FAILED,
                "The AsyncAPI document failed validation.",
                data,
            )
        }
    }
}
