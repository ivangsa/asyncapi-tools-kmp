package com.asyncapi.kmp.cli.commands

import com.asyncapi.kmp.engine.absolute
import com.asyncapi.kmp.engine.describeSource
import com.asyncapi.kmp.engine.isFile
import com.asyncapi.kmp.engine.writeOutput
import com.asyncapi.kmp.cli.CliIo
import com.asyncapi.kmp.engine.CliServices
import com.asyncapi.kmp.engine.errors.ApplicationError
import com.asyncapi.kmp.engine.errors.CliErrorCode
import com.asyncapi.kmp.cli.input.ProxyOptions
import com.asyncapi.kmp.engine.input.ProxySettings
import com.asyncapi.kmp.engine.input.Specification
import com.asyncapi.kmp.cli.output.CliDiagnostic
import com.asyncapi.kmp.cli.output.DiagnosticLevel
import com.asyncapi.kmp.cli.output.DiagnosticsFormat
import com.asyncapi.kmp.cli.output.FailSeverity
import com.asyncapi.kmp.engine.output.JsonText
import com.asyncapi.kmp.cli.output.StructuredOutput
import com.asyncapi.kmp.cli.output.StructuredStatus
import com.asyncapi.kmp.cli.output.formatDiagnostics
import com.asyncapi.kmp.cli.output.governanceMessage
import com.asyncapi.kmp.parser.AsyncApiParser
import com.asyncapi.kmp.parser.AsyncApiParserOptions
import com.asyncapi.kmp.parser.InvalidTraitHandling
import com.asyncapi.kmp.tools.diff.AsyncApiDiff
import com.asyncapi.kmp.tools.diff.ChangeType
import com.asyncapi.kmp.tools.diff.Classifier
import com.asyncapi.kmp.tools.diff.DiffOptions
import com.asyncapi.kmp.tools.diff.DiffOutputFormat
import com.asyncapi.kmp.tools.diff.DiffOverrideInvalidError
import com.asyncapi.kmp.tools.diff.DiffVersionMismatchError
import com.asyncapi.kmp.tools.diff.MarkdownSubtype
import com.asyncapi.kmp.tools.diff.diff
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.groups.provideDelegate
import com.github.ajalt.clikt.parameters.options.default
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.types.choice
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlin.coroutines.cancellation.CancellationException

/**
 * `asyncapi diff <old> <new>`: classified change list (`asyncapi-tools`). Breaking changes exit 17
 * unless `--no-error`. `--watch` is rejected. Diagnostics flags are structural only (D28).
 *
 * Upstream: src/apps/cli/commands/diff.ts, flags/diff.flags.ts
 */
internal class Diff(io: CliIo, private val services: CliServices) :
    AsyncApiCommand("diff", "Find diff between two asyncapi files", io) {
    private val oldSpec by argument("old", help = "old spec path, URL or context-name")
    private val newSpec by argument("new", help = "new spec path, URL or context-name")
    private val format by option("-f", "--format", help = "format of the output")
        .choice("json", "yaml", "yml", "md").default("yaml")
    private val type by option("-t", "--type", help = "type of the output")
        .choice("breaking", "non-breaking", "unclassified", "all").default("all")
    private val markdownSubtypeFlag by option(
        "--markdownSubtype",
        help = "the format of changes made to AsyncAPI document. It works only when diff is generated using md type.",
    ).choice("json", "yaml", "yml")
    private val overridesPath by option("-o", "--overrides", help = "path to JSON file containing the override properties")
    private val noError by option("--no-error", help = "don't show error on breaking changes").flag()
    private val watch by option("-w", "--watch", help = "not available (no watch mode)").flag()
    private val logDiagnostics by option("--log-diagnostics", help = "log validation diagnostics or not")
        .flag("--no-log-diagnostics", default = false)
    private val diagnosticsFormat by option("--diagnostics-format", help = "format to use for validation diagnostics")
        .choice(*DiagnosticsFormat.ids.toTypedArray())
        .default(DiagnosticsFormat.STYLISH.id)
    private val failSeverity by option("--fail-severity", help = "diagnostics of this level or above will trigger a failure exit code")
        .choice(*FailSeverity.ids.toTypedArray())
        .default(FailSeverity.ERROR.id)
    private val saveOutput by option("-s", "--save-output", help = "The output file name. Omitting this flag the result will be printed in the console.")
    private val proxy by ProxyOptions()

    override suspend fun execute(): StructuredOutput {
        if (watch) {
            throw ApplicationError(
                CliErrorCode.CLI_FLAG_INVALID,
                "--watch not supported: this CLI has no watch mode.",
                linkedMapOf("flags" to listOf("--watch")),
            )
        }

        val proxySettings = proxy.settings(services.env)
        val first = services.input.load(oldSpec, proxySettings)
        val second = services.input.load(newSpec, proxySettings)
        val overrides = overridesPath?.let { readOverrides(it) } ?: emptyMap()

        // QUIRK Q344 (fixed): inapplicable markdownSubtype went to stdout and broke `--format=json`
        val inapplicable = if (format != "md" && markdownSubtypeFlag != null) {
            "Warning: The given markdownSubtype flag will not work with the given format.\nProvided flag markdownSubtype: $markdownSubtypeFlag"
        } else {
            null
        }
        if (inapplicable != null) logErr(inapplicable)

        val markdownSubtype = when {
            format == "md" && markdownSubtypeFlag == null -> MarkdownSubtype.YAML
            else -> markdownSubtypeFlag?.let { MarkdownSubtype.fromWire(it) } ?: MarkdownSubtype.JSON
        }
        val outputFormat = DiffOutputFormat.fromWire(format) ?: DiffOutputFormat.YAML

        val parsed = parseBoth(first, second, proxySettings)
        val result = try {
            diff(
                parsed.first,
                parsed.second,
                DiffOptions(overrides = overrides, output = outputFormat, markdownSubtype = markdownSubtype),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: DiffVersionMismatchError) {
            // QUIRK Q340 (fixed): upstream rethrows TypeError; stderr was `TypeError: ...`
            throw ApplicationError(
                CliErrorCode.DIFF_VERSION_MISMATCH,
                e.message ?: "diff between different AsyncAPI version is not allowed",
                displayName = "DiffVersionMismatchError",
                cause = e,
            )
        } catch (e: DiffOverrideInvalidError) {
            throw ApplicationError(
                CliErrorCode.DIFF_OVERRIDE_INVALID,
                e.message ?: "Override data must be an object",
                displayName = "DiffOverrideInvalidError",
                cause = e,
            )
        } catch (e: ApplicationError) {
            throw e
        } catch (e: Exception) {
            throw ApplicationError(
                CliErrorCode.DEPENDENCY_ERROR,
                e.message ?: "The diff operation failed.",
                cause = e,
            )
        }

        val breaking = result.breaking()
        val nonBreaking = result.nonBreaking()
        val unclassified = result.unclassified()
        val hasBreaking = breaking.isNotEmpty()
        val envelopeFormat = if (format == "yml") "yaml" else format
        val save = saveOutput
        val outputDescriptor = if (save != null) {
            val absolute = services.absolute(save)
            val overwritten = services.isFile(absolute)
            services.writeOutput(save, formatted(result, type, format))
            log("Output successfully written to: $save")
            linkedMapOf("path" to absolute, "format" to envelopeFormat, "overwritten" to overwritten)
        } else {
            emitHuman(result, type, format)
            null
        }

        val warnings = buildList {
            if (inapplicable != null) add(linkedMapOf("code" to "INAPPLICABLE_FLAG", "message" to inapplicable))
            if (hasBreaking && noError) {
                add(linkedMapOf("code" to "BREAKING_CHANGES_DETECTED", "message" to "Breaking changes were detected but --no-error was used."))
            }
        }
        val data = linkedMapOf(
            "old" to describeSource(services, oldSpec, first),
            "new" to describeSource(services, newSpec, second),
            "type" to type,
            "format" to envelopeFormat,
            "changes" to if (save != null) null else typedChanges(result, type),
            "counts" to linkedMapOf(
                "breaking" to breaking.size,
                "nonBreaking" to nonBreaking.size,
                "unclassified" to unclassified.size,
            ),
            "output" to outputDescriptor,
            "warnings" to warnings,
        )
        val message = if (hasBreaking) {
            "The diff completed and found breaking changes."
        } else {
            "The diff completed successfully."
        }
        if (hasBreaking && !noError) {
            // QUIRK Q341 (fixed): `--json` used to lose the change list (throw after suppressed this.log)
            throw ApplicationError(
                CliErrorCode.BREAKING_CHANGES_DETECTED,
                "Breaking changes detected",
                data,
                displayName = "DiffBreakingChangeError",
            )
        }
        val status = if (warnings.isNotEmpty()) StructuredStatus.WARNING else StructuredStatus.SUCCESS
        return StructuredOutput.success(message, data, status)
    }

    private fun emitHuman(result: AsyncApiDiff, type: String, format: String) {
        log(formatted(result, type, format))
    }

    private fun readOverrides(path: String): Map<String, Classifier> {
        val absolute = services.absolute(path)
        val text = try {
            if (!services.isFile(absolute)) {
                throw ApplicationError(
                    CliErrorCode.OVERRIDE_FILE_NOT_FOUND,
                    "Override file not found",
                    displayName = "DiffOverrideFileError",
                )
            }
            services.fs.readText(absolute)
        } catch (e: ApplicationError) {
            throw e
        } catch (e: Exception) {
            throw ApplicationError(
                CliErrorCode.OVERRIDE_FILE_NOT_FOUND,
                "Override file not found",
                displayName = "DiffOverrideFileError",
                cause = e,
            )
        }
        val element = try {
            Json.parseToJsonElement(text)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw ApplicationError(
                CliErrorCode.DIFF_OVERRIDE_INVALID,
                "Provided override file is not a valid JSON file",
                displayName = "DiffOverrideJSONError",
                cause = e,
            )
        }
        // QUIRK Q346 (fixed): JSON.parse of a non-object (`[]`, `"x"`) was passed through as overrides
        val obj = element as? JsonObject ?: throw ApplicationError(
            CliErrorCode.DIFF_OVERRIDE_INVALID,
            "Provided override file is not a valid JSON file",
            displayName = "DiffOverrideJSONError",
        )
        return obj.entries.associate { (pointer, value) ->
            val classifier = value as? JsonObject
            pointer to Classifier(
                add = overrideType(classifier?.get("add")),
                remove = overrideType(classifier?.get("remove")),
                edit = overrideType(classifier?.get("edit")),
            )
        }
    }

    private suspend fun parseBoth(first: Specification, second: Specification, proxy: ProxySettings): Pair<Any?, Any?> {
        val left = parseOne(first, proxy)
        val right = parseOne(second, proxy)
        if (left.error != null || right.error != null) {
            // QUIRK Q342 (fixed): parse failures were reported as `invalid-file` ("no file or context with name")
            val failed = left.error ?: right.error!!
            throw ApplicationError(
                CliErrorCode.DOCUMENT_PARSE_FAILED,
                failed,
                displayName = "ValidationError",
            )
        }
        if (logDiagnostics) {
            emitDiagnostics(first, left)
            emitDiagnostics(second, right)
        }
        if (left.root == null || right.root == null || left.invalid || right.invalid) {
            throw ApplicationError(
                CliErrorCode.ASYNCAPI_DOCUMENT_INVALID,
                "One or both AsyncAPI documents are invalid, so they cannot be compared.",
                displayName = "ValidationError",
            )
        }
        return left.root to right.root
    }

    private suspend fun parseOne(spec: Specification, proxy: ProxySettings): ParsedDoc {
        val parser = services.input.parser(
            spec,
            proxy,
            AsyncApiParserOptions(invalidTraitHandling = InvalidTraitHandling.COLLECT_AND_SKIP),
        )
        try {
            parser.validate()
        } catch (e: CancellationException) {
            throw e
        } catch (e: ApplicationError) {
            throw e
        } catch (e: Exception) {
            return ParsedDoc(null, emptyList(), invalid = true, error = e.message ?: "Failed to parse document")
        }
        collectGraph(parser)
        val defaultSource = spec.location ?: "-"
        val diagnostics = parser.getDocument().parserDiagnostics.map { CliDiagnostic.from(it, defaultSource) }
        val fail = FailSeverity.of(failSeverity)
        val invalid = diagnostics.any { it.severity.rank <= fail.rank }
        val errors = diagnostics.filter { it.severity == DiagnosticLevel.ERROR }
        val parseFailed = errors.firstOrNull { it.code == "parser" }
        return ParsedDoc(
            root = parser.getDocument().effectiveRoot,
            diagnostics = diagnostics,
            invalid = invalid,
            error = parseFailed?.message,
        )
    }

    /** Same graph as tools `parseSpecText`: dereference, traits, schema formats, parser ids. */
    private suspend fun collectGraph(parser: AsyncApiParser) {
        try {
            parser.dereference()
            parser.applyTraits()
            parser.convertSchemaFormats()
            parser.assignParserIds()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            // unresolved refs already recorded by validate()
        }
    }

    private fun emitDiagnostics(spec: Specification, parsed: ParsedDoc) {
        val sourceString = spec.describe()
        val format = DiagnosticsFormat.of(diagnosticsFormat) ?: DiagnosticsFormat.STYLISH
        val formatted = formatDiagnostics(parsed.diagnostics, format, spec.location ?: "-")
        val message = governanceMessage(sourceString, parsed.diagnostics.isNotEmpty(), parsed.invalid)
        if (parsed.invalid) logErr(message) else log(message)
        if (formatted.isNotEmpty()) log(formatted.removeSuffix("\n"))
    }

    private class ParsedDoc(
        val root: Any?,
        val diagnostics: List<CliDiagnostic>,
        val invalid: Boolean,
        val error: String?,
    )
}

private fun overrideType(element: kotlinx.serialization.json.JsonElement?): ChangeType =
    ChangeType.fromWire((element as? JsonPrimitive)?.contentOrNull.orEmpty()) ?: ChangeType.UNCLASSIFIED

internal fun typedChanges(output: AsyncApiDiff, type: String): Any = when (type) {
    "breaking" -> output.breaking().map { it.toMap() }
    "non-breaking" -> output.nonBreaking().map { it.toMap() }
    "unclassified" -> output.unclassified().map { it.toMap() }
    else -> output.documentMap()
}

internal fun formatted(output: AsyncApiDiff, type: String, format: String): String = when (format) {
    "json" -> JsonText.stringify(typedChanges(output, type), "  ")
    "yaml", "yml" -> when (type) {
        "breaking" -> output.breakingText()
        "non-breaking" -> output.nonBreakingText()
        "unclassified" -> output.unclassifiedText()
        else -> output.getOutputText()
    }
    "md" -> when (type) {
        "breaking" -> output.breakingText()
        "non-breaking" -> output.nonBreakingText()
        "unclassified" -> output.unclassifiedText()
        else -> output.getOutputText()
    }
    else -> "The output format $format is not supported at the moment."
}
