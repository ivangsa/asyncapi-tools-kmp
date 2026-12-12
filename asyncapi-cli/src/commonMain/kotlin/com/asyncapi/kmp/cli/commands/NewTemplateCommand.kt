package com.asyncapi.kmp.cli.commands

import com.asyncapi.kmp.engine.absolute
import com.asyncapi.kmp.engine.listTree
import com.asyncapi.kmp.engine.writeOutput
import com.asyncapi.kmp.cli.CliIo
import com.asyncapi.kmp.engine.CliServices
import com.asyncapi.kmp.engine.errors.ApplicationError
import com.asyncapi.kmp.engine.errors.CliErrorCode
import com.asyncapi.kmp.engine.input.ProxySettings
import com.asyncapi.kmp.engine.io.FileFailure
import com.asyncapi.kmp.engine.io.FileSystemException
import com.asyncapi.kmp.cli.output.StructuredOutput
import com.github.ajalt.clikt.parameters.options.default
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.option

/**
 * `asyncapi new template`: writes a minimal template set (D40) — `asyncapi-template.yaml`, one Handlebars template,
 * `partials/` and `helpers/`. Not an npm React project.
 *
 * Upstream: src/apps/cli/commands/new/template.ts (npm `create-template` assets; not ported)
 */
internal class NewTemplate(io: CliIo, private val services: CliServices) :
    AsyncApiCommand("template", "Creates a new AsyncAPI template set", io) {
    private val name by option("-n", "--name", help = "Name of the project directory").default("project")
    private val templateName by option("-t", "--template", help = "Name stored in asyncapi-template.yaml (default: the directory name)")
    private val file by option("-f", "--file", help = "AsyncAPI document to copy into the set as asyncapi.yaml")
    private val forceWrite by option(
        "--force-write",
        help = "Write the scaffold even if the directory already exists",
    ).flag()

    override suspend fun execute(): StructuredOutput {
        val projectName = name.ifBlank { "project" }
        val manifestName = templateName?.takeIf { it.isNotBlank() } ?: projectName
        val directory = services.absolute(projectName)
        prepareDirectory(directory, projectName)
        val files = scaffold(manifestName)
        // QUIRK Q350 (fixed): upstream accepts -f and never reads it
        if (file != null) {
            val spec = services.input.load(file, ProxySettings.resolve(null, null, services.env))
            files["asyncapi.yaml"] = spec.text.replace("\r\n", "\n")
        }
        try {
            for ((relative, text) in files) {
                val target = services.fs.resolve(directory, relative)
                services.fs.parent(target)?.let { services.fs.createDirectories(it) }
                services.writeOutput(target, text)
            }
        } catch (e: FileSystemException) {
            val code = if (e.failure == FileFailure.PERMISSION_DENIED) CliErrorCode.FILE_PERMISSION_DENIED else CliErrorCode.TEMPLATE_COPY_FAILED
            throw ApplicationError(code, "Unable to create the project. ${e.message}", linkedMapOf("path" to directory), cause = e)
        } catch (e: ApplicationError) {
            // keep the write failure's code (30/31/35, `writeOutput`)
            throw ApplicationError(e.code, "Unable to create the project. ${e.message}", linkedMapOf("path" to directory), cause = e)
        }
        log("Template set '$manifestName' created at $projectName")
        log("Next: asyncapi generate fromTemplate <asyncapi> $projectName")
        val created = services.listTree(directory).map { path ->
            path.removePrefix(directory.trimEnd('/', '\\')).trimStart('/', '\\').replace('\\', '/')
        }.sorted()
        return StructuredOutput.success(
            "The template has been successfully created.",
            linkedMapOf(
                "path" to directory,
                "name" to projectName,
                "template" to manifestName,
                "createdFiles" to created,
                "warnings" to emptyList<String>(),
            ),
        )
    }

    private fun prepareDirectory(directory: String, projectName: String) {
        try {
            when {
                services.fs.isDirectory(directory) -> {
                    // QUIRK Q351 (fixed): upstream accepts --force-write and still fails with EEXIST
                    if (!forceWrite) {
                        throw ApplicationError(
                            CliErrorCode.DIRECTORY_ALREADY_EXISTS,
                            "Unable to create the project because the directory \"$projectName\" already exists at \"$directory\". " +
                                "Use --force-write to overwrite the scaffold, or choose another --name.",
                            linkedMapOf("path" to directory),
                        )
                    }
                }
                services.fs.isFile(directory) -> throw ApplicationError(
                    CliErrorCode.FILE_ALREADY_EXISTS,
                    "Unable to create the project because \"$projectName\" is a file.",
                    linkedMapOf("path" to directory),
                )
                else -> services.fs.createDirectories(directory)
            }
        } catch (e: ApplicationError) {
            throw e
        } catch (e: FileSystemException) {
            val code = when (e.failure) {
                FileFailure.PERMISSION_DENIED -> CliErrorCode.FILE_PERMISSION_DENIED
                else -> CliErrorCode.DIRECTORY_CREATE_FAILED
            }
            throw ApplicationError(
                code,
                "Unable to create the project. ${e.message}",
                linkedMapOf("path" to directory),
                cause = e,
            )
        }
    }

    private fun scaffold(manifestName: String): LinkedHashMap<String, String> = linkedMapOf(
        "asyncapi-template.yaml" to """
            |name: ${yamlString(manifestName)}
            |description: AsyncAPI template set
            |asyncapi: ">=3.0.0 <4.0.0"
            |templates:
            |  - slot: common
            |    template: templates/index.md.hbs
            |    target: index.md
            |""".trimMargin(),
        "templates/index.md.hbs" to """
            |{{> header}}
            |# {{asyncapi.info.title}}
            |
            |Version: {{asyncapi.info.version}}
            |
            |{{greeting asyncapi.info.title}}
            |""".trimMargin(),
        "partials/header.hbs" to "<!-- {{asyncapi.info.title}} -->\n",
        "helpers/greeting.js" to """
            |// Helpers: every top-level function not starting with _ is a template helper of the same name,
            |// called as name(...params, options) (options.hash, options.data.root). Sandboxed: no require, I/O or timers.
            |// Remote sets run scripts only with --trust-template-scripts (D38).
            |function greeting(name, options) {
            |  return _hello() + " " + name;
            |}
            |
            |function _hello() {
            |  return "Hello";
            |}
            |""".trimMargin(),
    )
}

private fun yamlString(value: String): String = "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""
