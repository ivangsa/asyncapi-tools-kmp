package com.asyncapi.kmp.cli.commands

import com.asyncapi.kmp.engine.absolute
import com.asyncapi.kmp.engine.describeSource
import com.asyncapi.kmp.engine.writeOutput
import com.asyncapi.kmp.cli.CliIo
import com.asyncapi.kmp.engine.CliServices
import com.asyncapi.kmp.engine.document.DocumentText
import com.asyncapi.kmp.engine.document.TextFormat
import com.asyncapi.kmp.engine.errors.ApplicationError
import com.asyncapi.kmp.engine.errors.CliErrorCode
import com.asyncapi.kmp.engine.input.SpecSource
import com.asyncapi.kmp.cli.output.StructuredOutput
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.arguments.optional
import com.github.ajalt.clikt.parameters.options.default
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.types.choice

/**
 * `asyncapi format [spec-file] -f yaml|yml|json [-o file]`: converts a JSON document to YAML or a YAML one to JSON.
 * The input may be a file, URL, context name, `-` (stdin) or auto-detected (D30). Without `-o` the result is printed.
 * With `-o` the extension is forced to the target format (`out.yaml` + `-f json` → `out.json`).
 * Same format as the target → exit 13.
 *
 * Upstream: src/apps/cli/commands/format.ts, flags/format.flags.ts, models/SpecificationFile.ts
 */
internal class Format(io: CliIo, private val services: CliServices) :
    AsyncApiCommand("format", "Convert asyncapi documents from any format to yaml, yml or JSON", io) {
    private val specFile by argument("spec-file", help = "spec path, url, or context-name").optional()
    private val format by option("-f", "--format", help = "Specify the format to convert to").choice("yaml", "yml", "json").default("json")
    private val output by option("-o", "--output", help = "path to the file where the result is saved")

    override suspend fun execute(): StructuredOutput? {
        val spec = services.input.load(specFile)
        val text = spec.text
        val sourceFormat = DocumentText.detect(text) ?: throw ApplicationError(
            CliErrorCode.DOCUMENT_FORMAT_UNSUPPORTED, "File ${specFile ?: spec.location} is not of correct format.",
            displayName = "Error",
        )
        val toJson = format == "json"
        if (sourceFormat == TextFormat.JSON && toJson) alreadyIn("JSON")
        if (sourceFormat == TextFormat.YAML && !toJson) alreadyIn("YAML")
        // upstream: blank text converts to nothing and the command silently does nothing
        if (DocumentText.isBlank(text)) return null

        val value = DocumentText.load(text)
        val converted = if (toJson) DocumentText.toJson(value) else DocumentText.toYaml(value)
        val written = output?.let { write(it, converted) }
        if (written == null) {
            log(converted)
            log("succesfully logged after formatting to $format ✅")
        }
        return StructuredOutput.success(
            "The AsyncAPI document was formatted successfully.",
            linkedMapOf(
                "source" to describeSource(services, specFile, spec),
                "sourceFormat" to sourceFormat.id,
                "targetFormat" to format,
                "document" to if (written == null) value else null,
                "output" to written,
                "warnings" to emptyList<Any>(),
            ),
        )
    }

    private fun alreadyIn(name: String): Nothing =
        throw ApplicationError(CliErrorCode.DOCUMENT_ALREADY_IN_TARGET_FORMAT, "Your document is already a $name")

    private fun write(outputPath: String, text: String): Map<String, Any?> {
        val target = "${withoutExtension(outputPath)}.$format"
        val absolute = services.absolute(target)
        val overwritten = services.fs.isFile(absolute)
        services.writeOutput(target, text)
        log("succesfully formatted to $format at $target ✅")
        return linkedMapOf("path" to absolute, "format" to format, "overwritten" to overwritten)
    }

    /** Drops a trailing `.json`/`.yaml`/`.yml` (any case) so the target format's extension replaces it. */
    private fun withoutExtension(name: String): String {
        val dot = name.lastIndexOf('.')
        if (dot < 0) return name
        return if (name.substring(dot + 1).lowercase() in setOf("json", "yaml", "yml")) name.substring(0, dot) else name
    }
}

/**
 * `asyncapi pretty <spec-file> [-o file]`: re-indents/re-styles a JSON or YAML document, in place or into `-o`.
 * Upstream parses YAML as a document (comments kept); here the value is re-emitted, so YAML comments are dropped.
 * In-place needs a file input (QUIRK Q310 fixed): upstream writes a file named like the URL/context argument.
 *
 * Upstream: src/apps/cli/commands/pretty.ts, flags/pretty.flags.ts
 */
internal class Pretty(io: CliIo, private val services: CliServices) :
    AsyncApiCommand("pretty", "Beautify the AsyncAPI spec file (indentation, styling) in place or output the formatted spec to a new file.", io) {
    private val specFile by argument("spec-file", help = "spec path, url, or context-name")
    private val output by option("-o", "--output", help = "Output file path")

    override suspend fun execute(): StructuredOutput {
        val spec = services.input.load(specFile)
        val detected = DocumentText.detect(spec.text)
        if (detected == null) {
            throw ApplicationError(
                CliErrorCode.DOCUMENT_FORMAT_UNSUPPORTED, "Error formatting file: Error: Unsupported file format",
                displayName = "Error",
            )
        }
        val value = DocumentText.load(spec.text)
        val formatted = if (detected == TextFormat.JSON) DocumentText.toJson(value) else DocumentText.toYaml(value)

        // QUIRK Q310 (fixed): in-place only for files (and context files); URL/stdin need -o
        val target = output?.let { services.absolute(it) } ?: (spec.source as? SpecSource.File)?.absolutePath
            ?: throw ApplicationError(
                CliErrorCode.CLI_INPUT_REQUIRED,
                "--output is required when the input is a URL or stdin (nothing to beautify in place).",
            )
        val overwritten = services.fs.isFile(target)
        services.writeOutput(target, formatted)
        log(if (output != null) "Asyncapi document has been beautified $output" else "Asyncapi document $specFile has been beautified in-place.")

        val source = describeSource(services, specFile, spec)
        return StructuredOutput.success(
            "The AsyncAPI document was beautified successfully.",
            linkedMapOf(
                "source" to linkedMapOf("input" to specFile, "kind" to if (source["kind"] == "url") "url" else "file", "resolved" to source["resolved"]),
                "format" to detected.id,
                "output" to linkedMapOf("path" to target, "format" to detected.id, "overwritten" to overwritten),
                "warnings" to emptyList<Any>(),
            ),
        )
    }
}
