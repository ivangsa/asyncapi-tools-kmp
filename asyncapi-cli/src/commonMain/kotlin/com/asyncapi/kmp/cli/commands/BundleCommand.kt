package com.asyncapi.kmp.cli.commands

import com.asyncapi.kmp.cli.CliIo
import com.asyncapi.kmp.cli.CliServices
import com.asyncapi.kmp.cli.document.DocumentText
import com.asyncapi.kmp.cli.document.TextFormat
import com.asyncapi.kmp.cli.errors.ApplicationError
import com.asyncapi.kmp.cli.errors.CliErrorCode
import com.asyncapi.kmp.cli.input.ProxyOptions
import com.asyncapi.kmp.cli.input.ProxySettings
import com.asyncapi.kmp.cli.input.RemoteLoader
import com.asyncapi.kmp.cli.input.applicationErrorCause
import com.asyncapi.kmp.cli.io.FileSystemException
import com.asyncapi.kmp.cli.output.StructuredOutput
import com.asyncapi.kmp.parser.AsyncApiDiagnostic
import com.asyncapi.kmp.parser.AsyncApiDiagnosticSeverity
import com.asyncapi.kmp.parser.AsyncApiDocument
import com.asyncapi.kmp.parser.AsyncApiParser
import com.asyncapi.kmp.parser.bundle.BundleOptions
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.arguments.multiple
import com.github.ajalt.clikt.parameters.groups.provideDelegate
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.option
import kotlin.coroutines.cancellation.CancellationException

/**
 * `asyncapi bundle <files...> [-o file] [-b base] [-d baseDir] [-x]`: inlines external `$ref`s (and merges extra
 * documents) into one AsyncAPI document. Without `-o` the result is printed; with `-o` the format follows the
 * target extension (`.json` / `.yaml` / `.yml`).
 *
 * Upstream: src/apps/cli/commands/bundle.ts, flags/bundle.flags.ts
 */
internal class Bundle(io: CliIo, private val services: CliServices) :
    AsyncApiCommand("bundle", "Bundle one or multiple AsyncAPI Documents and their references together.", io) {
    private val files by argument("files", help = "AsyncAPI documents to bundle (path, URL, context-name, or - for stdin)").multiple()
    private val output by option("-o", "--output", help = "The output file name. Omitting this flag the result will be printed in the console.")
    private val base by option("-b", "--base", help = "Path to the file which will act as a base. This is required when some properties need to be overwritten.")
    private val baseDir by option("-d", "--baseDir", help = "One relative/absolute path to directory relative to which paths to AsyncAPI Documents that should be bundled will be resolved.")
    private val xOrigin by option("-x", "--xOrigin", help = "Pass this switch to generate properties \"x-origin\" that will contain historical values of dereferenced \"\$ref\"s.").flag()
    private val proxy by ProxyOptions()

    override suspend fun execute(): StructuredOutput {
        if (files.isEmpty()) {
            throw ApplicationError(CliErrorCode.CLI_INPUT_REQUIRED, "At least one AsyncAPI document is required.")
        }
        val outputPath = output
        if (outputPath != null && fileExtension(outputPath) !in OUTPUT_EXTS) {
            // QUIRK Q332 (fixed): extension compared case-insensitively
            throw ApplicationError(
                CliErrorCode.FILE_EXTENSION_UNSUPPORTED,
                "Bundle output must use a .json, .yaml, or .yml extension.",
                details = linkedMapOf("path" to services.absolute(outputPath)),
            )
        }

        val proxySettings = proxy.settings(services.env)
        val absBaseDir = baseDir?.let { services.absolute(it) }
        val resolvedOutput = outputPath?.let { services.absolute(it) }
        val overwritten = resolvedOutput != null && isFile(resolvedOutput)

        val bundled = runBundler(absBaseDir, proxySettings)
        failOnErrors(bundled.document.parserDiagnostics)

        val format = if (outputPath != null) bundleFormat(outputPath) else printFormat(files.first(), bundled.text)
        val serialized = serialize(bundled.document.effectiveRoot, format)
        val written = if (outputPath != null && resolvedOutput != null) {
            services.writeOutput(outputPath, serialized)
            log("Check out your shiny new bundled files at $outputPath")
            linkedMapOf("path" to resolvedOutput, "format" to format, "overwritten" to overwritten)
        } else {
            log(serialized)
            null
        }

        return StructuredOutput.success(
            "The AsyncAPI documents were bundled successfully.",
            linkedMapOf(
                "sources" to bundled.sources,
                "document" to if (written == null) bundled.document.effectiveRoot else null,
                "format" to format,
                "output" to written,
                "warnings" to warningData(bundled.document.parserDiagnostics),
            ),
        )
    }

    private suspend fun runBundler(absBaseDir: String?, proxy: ProxySettings): Bundled {
        val first = files.first()
        // QUIRK Q336 (fixed): `--baseDir` applies to every path (upstream `chdir`); without it, D30 resolution.
        val useInputService = absBaseDir == null || first == "-" || RemoteLoader.isHttpUrl(first)
        if (useInputService) {
            files.drop(1).forEach { requireLocalFile(it, null) }
            base?.let { requireLocalFile(it, null) }
        } else {
            files.forEach { requireLocalFile(it, absBaseDir) }
            base?.let { requireLocalFile(it, absBaseDir) }
        }

        val extras = files.drop(1).map { bundlerPath(it, absBaseDir) }
        val options = BundleOptions(
            files = extras,
            base = base?.let { bundlerPath(it, absBaseDir) },
            baseDir = absBaseDir,
            xOrigin = xOrigin,
        )

        return try {
            if (useInputService) {
                // QUIRK Q334/Q335 (fixed): first input through InputService (`-`, URL, context name, file)
                val spec = services.input.load(first, proxy)
                val document = bundle(services.input.parser(spec, proxy), options)
                Bundled(
                    document, spec.text,
                    listOf(describeSource(services, first, spec)) + files.drop(1).map { describeExtra(it, absBaseDir) },
                )
            } else {
                val document = bundle(services.input.parserForUri(first, proxy), options)
                Bundled(document, "", files.map { describeExtra(it, absBaseDir) })
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: ApplicationError) {
            throw e
        } catch (e: Throwable) {
            // QUIRK Q337 (fixed): parse/load failures are DOCUMENT_PARSE_FAILED, not DEPENDENCY_ERROR
            throw e.applicationErrorCause() ?: mapBundlerThrow(e)
        }
    }

    private suspend fun bundle(parser: AsyncApiParser, options: BundleOptions): AsyncApiDocument =
        parser.bundle(options).getDocument()

    /**
     * QUIRK Q330 (fixed): missing extras/`--base` are SPEC_FILE_NOT_FOUND (30), not a raw ENOENT.
     * Paths with `--baseDir` are resolved against that directory.
     */
    private fun requireLocalFile(path: String, dir: String?) {
        if (path == "-" || RemoteLoader.isHttpUrl(path)) return
        val absolute = if (dir != null) services.fs.resolve(dir, path) else services.absolute(path)
        if (!isFile(absolute)) {
            throw ApplicationError(
                CliErrorCode.SPEC_FILE_NOT_FOUND,
                "$path file does not exist.",
                displayName = "error loading AsyncAPI document from file",
            )
        }
    }

    private fun bundlerPath(path: String, absBaseDir: String?): String = when {
        RemoteLoader.isHttpUrl(path) -> path
        absBaseDir != null -> path
        else -> services.absolute(path)
    }

    /** QUIRK Q331 (fixed): extras use the same source shape; URLs are redacted. */
    private fun describeExtra(input: String, absBaseDir: String?): Map<String, Any?> {
        if (RemoteLoader.isHttpUrl(input)) {
            return linkedMapOf("input" to redactUrl(input), "kind" to "url", "resolved" to redactUrl(input))
        }
        val resolved = if (absBaseDir != null) services.fs.resolve(absBaseDir, input) else services.absolute(input)
        return linkedMapOf("input" to input, "kind" to "file", "resolved" to resolved)
    }

    private fun isFile(path: String): Boolean = try {
        services.fs.isFile(path)
    } catch (_: FileSystemException) {
        false
    }

    private class Bundled(val document: AsyncApiDocument, val text: String, val sources: List<Map<String, Any?>>)
}

/** Last path-segment extension, lower-cased, including the dot (`path.extname`). Empty when none. */
internal fun fileExtension(path: String): String {
    val name = path.replace('\\', '/').substringAfterLast('/')
    val dot = name.lastIndexOf('.')
    return if (dot <= 0) "" else name.substring(dot).lowercase()
}

private val OUTPUT_EXTS = setOf(".json", ".yaml", ".yml")
private val YAML_EXTS = setOf(".yaml", ".yml")

private fun bundleFormat(fileName: String): String = if (fileExtension(fileName) == ".json") "json" else "yaml"

/**
 * Printed format: YAML for YAML inputs, JSON otherwise.
 * QUIRK Q333 (fixed): extension is case-insensitive.
 * QUIRK Q339 (fixed): no extension (stdin, URL without `.yaml`/`.json`) uses the document content, not always JSON.
 */
private suspend fun printFormat(input: String, text: String): String {
    val ext = fileExtension(input)
    if (ext in YAML_EXTS) return "yaml"
    if (ext == ".json") return "json"
    return if (DocumentText.detect(text) == TextFormat.YAML) "yaml" else "json"
}

private fun serialize(value: Any?, format: String): String =
    if (format == "yaml") DocumentText.toYaml(value) else DocumentText.toJson(value)

/** QUIRK Q338 (fixed): ERROR diagnostics fail the command; WARNINGs go into `--json` `warnings`. */
private fun failOnErrors(diagnostics: List<AsyncApiDiagnostic>) {
    val errors = diagnostics.filter { it.severity == AsyncApiDiagnosticSeverity.ERROR }
    if (errors.isEmpty()) return
    val first = errors.first()
    throw ApplicationError(
        bundlerCliCode(first.code),
        first.message,
        details = linkedMapOf(
            "diagnostics" to errors.map { diagnosticData(it) },
        ),
        displayName = "Error",
    )
}

private fun warningData(diagnostics: List<AsyncApiDiagnostic>): List<Map<String, Any?>> =
    diagnostics.filter { it.severity == AsyncApiDiagnosticSeverity.WARNING }.map { diagnosticData(it) }

private fun diagnosticData(d: AsyncApiDiagnostic): Map<String, Any?> = linkedMapOf(
    "code" to d.code,
    "message" to d.message,
    "pointer" to d.pointer,
)

private fun bundlerCliCode(code: String): CliErrorCode = when (code) {
    "BUNDLER_INPUT_INVALID", "BUNDLER_DOCUMENT_PARSE_FAILED", "parser" -> CliErrorCode.DOCUMENT_PARSE_FAILED
    "BUNDLER_VERSION_MISMATCH" -> CliErrorCode.DOCUMENT_VERSION_UNSUPPORTED
    "BUNDLER_REFERENCE_RESOLUTION_FAILED", "BUNDLER_CIRCULAR_REFERENCE" -> CliErrorCode.REFERENCE_RESOLUTION_FAILED
    else -> CliErrorCode.DEPENDENCY_ERROR
}

/**
 * JS file loaders throw a Node `ENOENT` that is not Kotlin `Exception`, so the parser's `loadRaw` does not
 * turn it into a diagnostic (JVM does). Map missing `$ref` targets to 12, other throws to 10.
 */
private fun mapBundlerThrow(e: Throwable): ApplicationError {
    val message = e.message ?: "Bundling failed."
    val notFound = message.contains("ENOENT") || message.contains("no such file", ignoreCase = true)
    return ApplicationError(
        if (notFound) CliErrorCode.REFERENCE_RESOLUTION_FAILED else CliErrorCode.DOCUMENT_PARSE_FAILED,
        message,
        displayName = "Error",
        cause = e,
    )
}
