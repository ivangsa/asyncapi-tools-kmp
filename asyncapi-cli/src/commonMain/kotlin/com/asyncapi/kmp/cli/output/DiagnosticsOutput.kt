package com.asyncapi.kmp.cli.output

import com.asyncapi.kmp.engine.output.JsonText
import com.asyncapi.kmp.parser.AsyncApiDiagnostic
import com.asyncapi.kmp.parser.AsyncApiDiagnosticSeverity

/**
 * `--diagnostics-format` (D28): only stylish and json; other Spectral formats are rejected (QUIRK Q321).
 *
 * Upstream: src/domains/services/validation.service.ts (`formatDiagnosticsOutput`, `formatStylish`)
 */
internal enum class DiagnosticsFormat(val id: String, val extension: String) {
    STYLISH("stylish", ".txt"),
    JSON("json", ".json");

    companion object {
        val ids: List<String> = entries.map { it.id }
        fun of(id: String): DiagnosticsFormat? = entries.firstOrNull { it.id == id }
    }
}

/** `--fail-severity` values (upstream Spectral `error|warn|info|hint`). */
internal enum class FailSeverity(val id: String, val rank: Int) {
    ERROR("error", 0),
    WARN("warn", 1),
    INFO("info", 2),
    HINT("hint", 3);

    companion object {
        val ids: List<String> = entries.map { it.id }
        fun of(id: String): FailSeverity = entries.first { it.id == id }
    }
}

internal enum class DiagnosticLevel(val id: String, val rank: Int, val title: String) {
    ERROR("error", 0, "Errors"),
    WARNING("warning", 1, "Warnings"),
    INFO("info", 2, "Information"),
    HINT("hint", 3, "Hints");

    companion object {
        fun of(severity: AsyncApiDiagnosticSeverity): DiagnosticLevel = when (severity) {
            AsyncApiDiagnosticSeverity.ERROR -> ERROR
            AsyncApiDiagnosticSeverity.WARNING -> WARNING
        }
    }
}

/**
 * One CLI diagnostic: parser [AsyncApiDiagnostic] mapped to the `--json` envelope / stylish / json-format shapes.
 * [path] = JSON-pointer segments (envelope `path`); [pointer] is the comparison key (D31).
 */
internal class CliDiagnostic(
    val code: String,
    val message: String,
    val severity: DiagnosticLevel,
    val pointer: String,
    val path: List<String>,
    val source: String,
    val line: Int,
    val column: Int,
) {
    fun toEnvelope(): Map<String, Any?> = linkedMapOf(
        "code" to code,
        "message" to message,
        "severity" to severity.id,
        "path" to path,
        "range" to linkedMapOf(
            "start" to linkedMapOf("line" to envelopeLine(line), "character" to envelopeColumn(column)),
            "end" to linkedMapOf("line" to envelopeLine(line), "character" to envelopeColumn(column)),
        ),
    )

    fun toJsonFormat(): Map<String, Any?> = linkedMapOf(
        "code" to code,
        "message" to message,
        "severity" to severity.rank,
        "path" to path,
        "source" to source,
        "range" to linkedMapOf(
            "start" to linkedMapOf("line" to envelopeLine(line), "character" to envelopeColumn(column)),
            "end" to linkedMapOf("line" to envelopeLine(line), "character" to envelopeColumn(column)),
        ),
    )

    companion object {
        fun from(diagnostic: AsyncApiDiagnostic, defaultSource: String): CliDiagnostic {
            val pointer = diagnostic.pointer ?: ""
            val loc = diagnostic.sourceLocation
            return CliDiagnostic(
                code = diagnostic.code,
                message = diagnostic.message,
                severity = DiagnosticLevel.of(diagnostic.severity),
                pointer = pointer,
                path = pointerToPath(pointer),
                source = diagnostic.source ?: defaultSource,
                // JSRP locations are 1-based (YAML); stylish is 1-based; missing → 1:1 like Spectral on the root
                line = loc?.line?.let { if (it <= 0) 1 else it } ?: 1,
                column = loc?.column?.let { if (it <= 0) 1 else it } ?: 1,
            )
        }
    }
}

internal fun pointerToPath(pointer: String): List<String> {
    if (pointer.isEmpty() || pointer == "/") return emptyList()
    val body = if (pointer.startsWith("/")) pointer.substring(1) else pointer
    if (body.isEmpty()) return emptyList()
    return body.split('/').map { it.replace("~1", "/").replace("~0", "~") }
}

internal fun pathToPointer(path: List<String>): String =
    if (path.isEmpty()) "" else path.joinToString("") { "/${it.replace("~", "~0").replace("/", "~1")}" }

internal fun formatDiagnostics(diagnostics: List<CliDiagnostic>, format: DiagnosticsFormat, defaultSource: String): String =
    when (format) {
        DiagnosticsFormat.STYLISH -> formatStylish(diagnostics, defaultSource)
        DiagnosticsFormat.JSON -> JsonText.stringify(diagnostics.map { it.toJsonFormat() }, "  ")
    }

/**
 * Spectral-like stylish: grouped by severity (Errors/Warnings/…), then file, then aligned rows + a per-group summary.
 * Title line keeps the extra space before the newline (upstream `` `${title} ${stylish()}` ``, QUIRK Q328 kept).
 */
internal fun formatStylish(diagnostics: List<CliDiagnostic>, defaultSource: String): String {
    if (diagnostics.isEmpty()) return ""
    val grouped = diagnostics.groupBy { it.severity }
    return DiagnosticLevel.entries.mapNotNull { level ->
        grouped[level]?.let { "${level.title} ${stylishGroup(it, defaultSource)}" }
    }.joinToString("\n")
}

internal fun diagnosticSummary(diagnostics: List<CliDiagnostic>): Map<String, Int> = linkedMapOf(
    "errors" to diagnostics.count { it.severity == DiagnosticLevel.ERROR },
    "warnings" to diagnostics.count { it.severity == DiagnosticLevel.WARNING },
    "info" to diagnostics.count { it.severity == DiagnosticLevel.INFO },
    "hints" to diagnostics.count { it.severity == DiagnosticLevel.HINT },
)

internal fun governanceMessage(sourceString: String, hasIssues: Boolean, isFailSeverity: Boolean): String = when {
    !hasIssues -> "\n$sourceString is valid! $sourceString and referenced documents don't have governance issues."
    isFailSeverity -> "\n$sourceString and/or referenced documents have governance issues."
    else -> "\n$sourceString is valid but has (itself and/or referenced documents) governance issues."
}

/** Structural codes compared in the CLI oracle (D28/D31); messages are free. */
internal val STRUCTURAL_CODES: Set<String> = setOf(
    "parser",
    "asyncapi-is-asyncapi",
    "invalid-ref",
    "asyncapi-document-resolved",
    "asyncapi-document-unresolved",
)

private fun stylishGroup(diagnostics: List<CliDiagnostic>, defaultSource: String): String {
    val bySource = diagnostics.groupBy { it.source.ifEmpty { defaultSource } }
    val locWidth = diagnostics.maxOf { "${it.line}:${it.column}".length }
    val sevWidth = diagnostics.maxOf { it.severity.id.length }
    val codeWidth = diagnostics.maxOf { it.code.length }
    val msgWidth = diagnostics.maxOf { it.message.length }
    val body = bySource.entries.joinToString("\n") { (source, rows) ->
        val lines = rows.joinToString("\n") { d ->
            val loc = "${d.line}:${d.column}".padStart(locWidth)
            val sev = d.severity.id.padEnd(sevWidth)
            val code = d.code.padEnd(codeWidth)
            val msg = d.message.padEnd(msgWidth)
            val path = d.path.joinToString(".")
            if (path.isEmpty()) " $loc  $sev  $code  $msg" else " $loc  $sev  $code  $msg  $path"
        }
        "$source\n$lines"
    }
    return "\n$body\n${summaryLine(diagnostics)}\n"
}

private fun summaryLine(diagnostics: List<CliDiagnostic>): String {
    val errors = diagnostics.count { it.severity == DiagnosticLevel.ERROR }
    val warnings = diagnostics.count { it.severity == DiagnosticLevel.WARNING }
    val info = diagnostics.count { it.severity == DiagnosticLevel.INFO }
    val hints = diagnostics.count { it.severity == DiagnosticLevel.HINT }
    val n = diagnostics.size
    val problems = if (n == 1) "1 problem" else "$n problems"
    val infoWord = if (info == 1) "info" else "infos"
    return "\u2716 $problems ($errors errors, $warnings warnings, $info $infoWord, $hints hints)"
}

/** Envelope `range` is 0-based (Spectral); stylish is 1-based. */
private fun envelopeLine(line1: Int): Int = (line1 - 1).coerceAtLeast(0)
private fun envelopeColumn(column1: Int): Int = (column1 - 1).coerceAtLeast(0)
