package com.asyncapi.kmp.cli.commands

import com.asyncapi.kmp.engine.absolute
import com.asyncapi.kmp.engine.writeOutput
import com.asyncapi.kmp.cli.CliIo
import com.asyncapi.kmp.engine.CliServices
import com.asyncapi.kmp.engine.errors.ApplicationError
import com.asyncapi.kmp.engine.errors.CliErrorCode
import com.asyncapi.kmp.cli.output.StructuredOutput
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.types.int

/**
 * `asyncapi new file [-n name] [-e example]`: writes an example AsyncAPI document (default `asyncapi.yaml`, or the
 * JSON example for a `.json` name) and refuses to overwrite an existing file (exit 32).
 *
 * Never interactive (D24): upstream asks name/example in a TTY; here the non-TTY path always applies (defaults),
 * so `--no-tty` is a no-op. Studio (`-s`, `-y`, `-p`) is out of scope (D25): rejected with exit 51.
 *
 * Upstream: src/apps/cli/commands/new/file.ts, flags/new/file.flags.ts, utils/spec-file.ts
 */
internal class NewFile(io: CliIo, private val services: CliServices) :
    AsyncApiCommand("file", "Creates a new asyncapi file", io) {
    private val fileName by option("-n", "--file-name", help = "name of the file")
    private val example by option(
        "-e", "--example",
        help = "name of the example to use. Available examples are: ${NewFileExamples.all.keys.joinToString(", ")}",
    )
    private val studio by option("-s", "--studio", help = "not available (Studio is out of scope)").flag()
    private val yes by option("-y", "--yes", help = "not available (Studio is out of scope)").flag()
    private val port by option("-p", "--port", help = "not available (Studio is out of scope)").int()
    private val noTty by option("--no-tty", help = "do not use an interactive terminal (no-op: never interactive)").flag()

    override suspend fun execute(): StructuredOutput {
        val rejected = listOfNotNull("--studio".takeIf { studio }, "--yes".takeIf { yes }, "--port".takeIf { port != null })
        if (rejected.isNotEmpty()) {
            throw ApplicationError(
                CliErrorCode.CLI_FLAG_INVALID,
                "${rejected.joinToString(", ")} not supported: Studio is not available in this CLI (D25). " +
                    "Use AsyncAPI Studio online (https://studio.asyncapi.com) or the upstream CLI (`npx @asyncapi/cli new file --studio`).",
                linkedMapOf("flags" to rejected),
            )
        }
        val name = fileName?.takeIf { it.isNotEmpty() } ?: DEFAULT_FILE_NAME
        val template = example?.takeIf { it.isNotEmpty() }
            ?: if (name.endsWith(".json")) NewFileExamples.DEFAULT_JSON else NewFileExamples.DEFAULT_YAML
        val created = create(name, template)
        return StructuredOutput.success(
            "The AsyncAPI file has been successfully created.",
            linkedMapOf(
                "path" to created.first, "format" to created.second, "example" to template,
                "studioStarted" to false, "studio" to null, "warnings" to emptyList<Any>(),
            ),
        )
    }

    /** Upstream `createAsyncapiFile`: returns (absolute path, format). */
    private fun create(name: String, template: String): Pair<String, String> {
        val target = if (!name.contains('.')) {
            "$name.yaml"
        } else if (extension(name) in ALLOWED_EXTENSIONS) {
            name
        } else {
            throw ApplicationError(
                CliErrorCode.FILE_EXTENSION_UNSUPPORTED, "CLI Support only yml, yaml and json extension for file",
                linkedMapOf("path" to services.absolute(name)),
            )
        }
        val content = NewFileExamples.all[template] ?: throw ApplicationError(
            CliErrorCode.FILE_NOT_FOUND,
            "Example $template does not exist. Available examples: ${NewFileExamples.all.keys.joinToString(", ")}.",
            linkedMapOf("example" to template, "available" to NewFileExamples.all.keys.toList()),
        )
        val absolute = services.absolute(target)
        if (services.fs.isFile(absolute) || services.fs.isDirectory(absolute)) {
            throw ApplicationError(
                CliErrorCode.FILE_ALREADY_EXISTS, "A file named $target already exists. Please choose a different name.",
                linkedMapOf("path" to absolute),
            )
        }
        services.writeOutput(target, content)
        log("The $target has been successfully created.")
        return absolute to extension(target)
    }

    /** Node `path.extname(name).slice(1).toLowerCase()`. */
    private fun extension(name: String): String {
        val base = name.substringAfterLast('/').substringAfterLast('\\')
        val dot = base.lastIndexOf('.')
        return if (dot <= 0) "" else base.substring(dot + 1).lowercase()
    }

    private companion object {
        const val DEFAULT_FILE_NAME = "asyncapi.yaml"
        val ALLOWED_EXTENSIONS = setOf("yml", "yaml", "json")
    }
}
