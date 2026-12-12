package com.asyncapi.kmp.cli.commands

import com.asyncapi.kmp.engine.absolute
import com.asyncapi.kmp.engine.describeSource
import com.asyncapi.kmp.engine.isFile
import com.asyncapi.kmp.engine.writeOutput
import com.asyncapi.kmp.cli.CliIo
import com.asyncapi.kmp.engine.CliServices
import com.asyncapi.kmp.engine.document.DocumentText
import com.asyncapi.kmp.engine.document.TextFormat
import com.asyncapi.kmp.engine.errors.ApplicationError
import com.asyncapi.kmp.engine.errors.CliErrorCode
import com.asyncapi.kmp.cli.input.ProxyOptions
import com.asyncapi.kmp.engine.input.SpecSource
import com.asyncapi.kmp.engine.input.Specification
import com.asyncapi.kmp.engine.output.JsonText
import com.asyncapi.kmp.cli.output.StructuredOutput
import com.asyncapi.kmp.parser.AsyncApiDiagnostic
import com.asyncapi.kmp.tools.optimizer.DisableOptimizationFor
import com.asyncapi.kmp.tools.optimizer.Optimizer
import com.asyncapi.kmp.tools.optimizer.OptimizerError
import com.asyncapi.kmp.tools.optimizer.OptimizerErrorCode
import com.asyncapi.kmp.tools.optimizer.OptimizerOptions
import com.asyncapi.kmp.tools.optimizer.OptimizerParseError
import com.asyncapi.kmp.tools.optimizer.OptimizerRules
import com.asyncapi.kmp.tools.optimizer.Output
import com.asyncapi.kmp.tools.optimizer.Report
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
 * `asyncapi optimize [spec-file]`: report and apply optimizer reporters (`asyncapi-tools`).
 * Never interactive: `--no-tty` is a no-op; flag defaults always apply.
 *
 * Upstream: src/apps/cli/commands/optimize.ts, flags/optimize.flags.ts
 */
internal class Optimize(io: CliIo, private val services: CliServices) :
    AsyncApiCommand("optimize", "optimize asyncapi specification file", io) {
    private val specFile by argument("spec-file", help = "spec path, url, or context-name").optional()
    private val optimization by option(
        "-p", "--optimization",
        help = "select the type of optimizations that you want to apply.",
    ).choice(*OPTIMIZATION_IDS).multiple()
    private val ignore by option(
        "-i", "--ignore",
        help = "list of components to be ignored from the optimization process",
    ).choice("schema").multiple()
    private val outputMethod by option(
        "-o", "--output",
        help = "select where you want the output.",
    ).choice(*OUTPUT_IDS).default(OUTPUT_TERMINAL)
    @Suppress("unused")
    private val noTty by option("--no-tty", help = "do not use an interactive terminal (no-op: never interactive)").flag()
    private val proxy by ProxyOptions()

    override suspend fun execute(): StructuredOutput {
        val proxySettings = proxy.settings(services.env)
        val spec = services.input.load(specFile, proxySettings)
        val selected = optimization.ifEmpty { OPTIMIZATION_IDS.toList() }
        val ignored = ignore
        val source = describeSource(services, specFile, spec)

        val (optimizer, report) = buildReport(spec)
        val applied = selected.filter { opt ->
            elements(report, kebabToCamel(opt)).any { element ->
                "schema" !in ignored || element.target?.contains(".schemas.") != true
            }
        }
        // QUIRK Q345 (fixed): "already optimized" uses selected rules and --ignore, not every reporter
        if (applied.isEmpty()) {
            // QUIRK Q347 (fixed): stdin/URL-less specs used `undefined` (`getFilePath() ?? getFileURL()`)
            val where = spec.location ?: spec.describe()
            val message = "🎉 Great news! Your file at $where is already optimized."
            log(message)
            return StructuredOutput.success(
                message,
                linkedMapOf(
                    "source" to source,
                    "optimized" to false,
                    "applied" to emptyList<String>(),
                    "ignored" to ignored,
                    "report" to reportToPlain(report),
                    "document" to if (outputMethod == OUTPUT_TERMINAL) DocumentText.load(spec.text) else null,
                    "output" to null,
                    "warnings" to emptyList<Any>(),
                ),
            )
        }

        val fileFormat = if (DocumentText.detect(spec.text) == TextFormat.JSON) "json" else "yaml"
        val map = optimizer.getOptimizedDocumentMap(
            OptimizerOptions(
                rules = OptimizerRules(
                    reuseComponents = "reuse-components" in selected,
                    removeComponents = "remove-components" in selected,
                    moveAllToComponents = "move-all-to-components" in selected,
                    moveDuplicatesToComponents = "move-duplicates-to-components" in selected,
                ),
                disableOptimizationFor = DisableOptimizationFor(schema = "schema" in ignored),
                output = if (fileFormat == "json") Output.JSON else Output.YAML,
            ),
        )
        val optimizedText = if (fileFormat == "json") DocumentText.toJson(map) else DocumentText.toYaml(map)
        val written = writeOptimized(spec, fileFormat, optimizedText)
        return StructuredOutput.success(
            "AsyncAPI document optimized successfully.",
            linkedMapOf(
                "source" to source,
                "optimized" to true,
                "applied" to applied,
                "ignored" to ignored,
                "report" to reportToPlain(report),
                "document" to if (written == null) map else null,
                "output" to written,
                "warnings" to emptyList<Any>(),
            ),
        )
    }

    private suspend fun buildReport(spec: Specification): Pair<Optimizer, List<Report>> {
        val optimizer = Optimizer(spec.text)
        val report = try {
            optimizer.getReport()
        } catch (e: CancellationException) {
            throw e
        } catch (e: OptimizerParseError) {
            throw optimizerParseFailure(e)
        } catch (e: OptimizerError) {
            throw optimizerFailure(e)
        }
        return optimizer to report
    }

    /**
     * Upstream dumps `OptimizerParseError.details` on stderr, then catch prints `OptimizerParseError: Parsing failed.`.
     * `--json` wraps a non-object `details` as `{details: ...}` (`toErrorJson`).
     */
    private fun optimizerParseFailure(error: OptimizerParseError): ApplicationError {
        val plain = optimizerDetails(error.details)
        if (plain != null) {
            logErr(if (plain is String) plain else JsonText.stringify(plain, "  "))
        }
        return ApplicationError(
            CliErrorCode.DOCUMENT_PARSE_FAILED,
            error.message ?: "Parsing failed.",
            optimizerErrorData(plain),
            displayName = "OptimizerParseError",
            cause = error,
        )
    }

    private fun optimizerFailure(error: OptimizerError): ApplicationError {
        val code = when (error.code) {
            OptimizerErrorCode.INPUT_INVALID -> CliErrorCode.DOCUMENT_SYNTAX_INVALID
            OptimizerErrorCode.DOCUMENT_PARSE_FAILED -> CliErrorCode.DOCUMENT_PARSE_FAILED
            OptimizerErrorCode.SERIALIZATION_FAILED -> CliErrorCode.FILE_SERIALIZATION_FAILED
            OptimizerErrorCode.REPORT_NOT_GENERATED -> CliErrorCode.INTERNAL_STATE_ERROR
        }
        return ApplicationError(
            code,
            error.message ?: "The optimizer failed.",
            displayName = error::class.simpleName ?: "OptimizerError",
            cause = error,
        )
    }

    private fun writeOptimized(spec: Specification, format: String, text: String): Map<String, Any?>? {
        when (outputMethod) {
            OUTPUT_TERMINAL -> {
                log("📄 Here is your optimized AsyncAPI document:\n")
                log(text.removeSuffix("\n"))
                return null
            }
            OUTPUT_NEW_FILE -> {
                val relative = newFilePath(spec, format)
                return writeAt(relative, format, text).also {
                    log("✅ Success! Your optimized file has been created at $relative.")
                }
            }
            OUTPUT_OVERWRITE -> {
                val file = spec.source as? SpecSource.File
                val relative = file?.path ?: "asyncapi.$format"
                val absolute = file?.absolutePath ?: services.absolute(relative)
                return writeAt(relative, format, text, absolute).also {
                    log("✅ Success! Your original file at ${file?.path ?: relative} has been updated.")
                }
            }
            else -> return null
        }
    }

    private fun writeAt(relative: String, format: String, text: String, absolute: String = services.absolute(relative)): Map<String, Any?> {
        val overwritten = services.isFile(absolute)
        services.writeOutput(relative, text)
        return linkedMapOf("path" to absolute, "format" to format, "overwritten" to overwritten)
    }
}

private val OPTIMIZATION_IDS = arrayOf(
    "remove-components",
    "reuse-components",
    "move-duplicates-to-components",
    "move-all-to-components",
)
private const val OUTPUT_TERMINAL = "terminal"
private const val OUTPUT_NEW_FILE = "new-file"
private const val OUTPUT_OVERWRITE = "overwrite"
private val OUTPUT_IDS = arrayOf(OUTPUT_TERMINAL, OUTPUT_NEW_FILE, OUTPUT_OVERWRITE)

private fun kebabToCamel(value: String): String =
    value.replace(Regex("-([a-z])")) { it.groupValues[1].uppercase() }

private fun elements(report: List<Report>, type: String) =
    report.find { it.type == type }?.elements.orEmpty()

internal fun reportToPlain(report: List<Report>): List<Map<String, Any?>> = report.map { group ->
    linkedMapOf(
        "type" to group.type,
        "elements" to group.elements.map { element ->
            linkedMapOf<String, Any?>().apply {
                put("path", element.path)
                put("action", element.action.id)
                element.target?.let { put("target", it) }
            }
        },
    )
}

/**
 * QUIRK Q343 (fixed): upstream `lastIndexOf('.')` on the full path; a dot in a directory or a
 * missing extension produced a wrong `_optimized` name. Use the filename's last dot.
 */
internal fun optimizedFileName(path: String, format: String): String {
    val slash = maxOf(path.lastIndexOf('/'), path.lastIndexOf('\\'))
    val dir = if (slash >= 0) path.substring(0, slash + 1) else ""
    val name = if (slash >= 0) path.substring(slash + 1) else path
    val dot = name.lastIndexOf('.')
    return if (dot <= 0) "${dir}${name}_optimized.$format" else "${dir}${name.substring(0, dot)}_optimized.${name.substring(dot + 1)}"
}

internal fun newFilePath(spec: Specification, format: String): String {
    val file = spec.source as? SpecSource.File
    return if (file != null) optimizedFileName(file.path, format) else "optimized-asyncapi.$format"
}

internal fun optimizerDetails(details: Any?): Any? = when (details) {
    is List<*> -> details.map { item -> if (item is AsyncApiDiagnostic) diagnosticPlain(item) else item }
    is AsyncApiDiagnostic -> diagnosticPlain(details)
    else -> details
}

internal fun optimizerErrorData(plain: Any?): Map<String, Any?>? {
    if (plain == null) return null
    if (plain is Map<*, *>) {
        val data = LinkedHashMap<String, Any?>()
        for ((key, value) in plain) data[key.toString()] = value
        return data
    }
    return linkedMapOf("details" to plain)
}

private fun diagnosticPlain(diagnostic: AsyncApiDiagnostic): Map<String, Any?> = linkedMapOf(
    "code" to diagnostic.code,
    "message" to diagnostic.message,
    "severity" to diagnostic.severity.name.lowercase(),
    "pointer" to diagnostic.pointer,
)
