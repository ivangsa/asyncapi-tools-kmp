package com.asyncapi.kmp.cli.commands

import com.asyncapi.kmp.cli.BuildInfo
import com.asyncapi.kmp.cli.CliIo
import com.github.ajalt.clikt.core.BaseCliktCommand
import com.github.ajalt.clikt.core.context
import com.github.ajalt.clikt.core.subcommands
import com.github.ajalt.clikt.parameters.options.versionOption

/** Root command `asyncapi`. Upstream: package.json `oclif` (bin, `--version`/`--v`). */
internal class AsyncApi(io: CliIo) : Topic(
    "asyncapi",
    "AsyncAPI CLI (Kotlin Multiplatform): generate models, validate, bundle, optimize, diff and format AsyncAPI documents.",
    io,
    topicId = "",
    label = "AsyncAPI",
) {
    init {
        context {
            // upstream (oclif) has no `@argfile` expansion
            readArgumentFile = null
            echoMessage = { _, message, newline, err ->
                val text = message.toString() + if (newline) "\n" else ""
                if (err) io.err(text) else io.out(text)
            }
        }
        versionOption(BuildInfo.CLI_VERSION, names = setOf("--version", "--v")) { versionText() }
    }

    companion object {
        /** D32: own version + parser + modelina. */
        fun versionText(): String = listOf(
            "asyncapi-cli/${BuildInfo.CLI_VERSION}",
            "asyncapi-parser/${BuildInfo.PARSER_VERSION}",
            "asyncapi-modelina/${BuildInfo.MODELINA_VERSION}",
        ).joinToString("\n")
    }
}

private const val STUDIO_ALTERNATIVE =
    "Use AsyncAPI Studio online (https://studio.asyncapi.com) or the upstream CLI (`npx @asyncapi/cli`)."

/**
 * The upstream command tree (v6.3.1, `src/apps/cli/commands/`). Commands not ported yet are
 * [NotImplemented] stubs naming their task; permanently excluded ones are [OutOfScope] (D25, D40).
 */
internal fun commandTree(io: CliIo): AsyncApi = AsyncApi(io).subcommands(
    NotImplemented("bundle", "Bundle one or multiple AsyncAPI Documents and their references together.", "C.013", io),
    Topic("config", "CLI config settings", io).subcommands(
        NotImplemented("config analytics", "Enable or disable analytics for metrics collection", "C.004", io),
        Topic("auth", "Manage authentication configs for resolving protected \$ref files", io, "config auth").subcommands(
            NotImplemented("config auth add", "Add an authentication config for resolving \$ref files requiring HTTP Authorization.", "C.004", io),
        ),
        Topic("context", "Manage short aliases for full paths to AsyncAPI documents", io, "config context").subcommands(
            NotImplemented("config context add", "Add a context to the store", "C.004", io),
            NotImplemented("config context current", "Shows the current context that is being used", "C.004", io),
            NotImplemented("config context edit", "Edit a context in the store", "C.004", io),
            NotImplemented("config context init", "Initialize context", "C.004", io),
            NotImplemented("config context list", "List all the stored contexts in the store", "C.004", io),
            NotImplemented("config context remove", "Delete a context from the store", "C.004", io),
            NotImplemented("config context use", "Set a context as current", "C.004", io),
        ),
        NotImplemented("config versions", "Show versions of AsyncAPI tools used", "C.004", io),
    ),
    OutOfScope(
        "convert", "Convert asyncapi documents older to newer versions or OpenAPI documents to AsyncAPI",
        "version/OpenAPI conversion is not ported (D25)",
        "Use the upstream CLI (`npx @asyncapi/cli convert`) or @asyncapi/converter.", io,
    ),
    NotImplemented("diff", "Find diff between two asyncapi files", "C.016", io),
    NotImplemented("format", "Convert asyncapi documents from any format to yaml, yml or JSON", "C.007", io),
    Topic("generate", "Generate typed models or other things like clients, applications or docs using template sets.", io).subcommands(
        OutOfScope(
            "generate client", "Generates clients baked-in AsyncAPI Generator.",
            "baked-in generator clients are not ported (D25, D40)",
            "Use `asyncapi generate fromTemplate <asyncapi> <template-set>`.", io,
        ),
        NotImplemented("generate fromTemplate", "Generates whatever you want using template sets.", "G.007", io),
        NotImplemented("generate models", "Generates typed models", "C.006", io),
    ),
    Topic("new", "Create a new AsyncAPI project, specification files, or templates for clients and applications.", io).subcommands(
        NotImplemented("new file", "Creates a new asyncapi file", "C.008", io),
        NotImplemented("new template", "Creates a new template", "G.007", io),
    ),
    NotImplemented("optimize", "optimize asyncapi specification file", "C.016", io),
    NotImplemented("pretty", "Beautify the AsyncAPI spec file (indentation, styling) in place or output the formatted spec to a new file.", "C.007", io),
    Topic("start", "Starts AsyncAPI-related services (not available in this CLI, D25).", io).subcommands(
        OutOfScope("start api", "starts the AsyncAPI server API.", "the server API is a Node web server (D25)", "Use the upstream CLI (`npx @asyncapi/cli start api`).", io),
        OutOfScope("start preview", "starts a new local instance of Studio in preview mode.", "Studio is a Node web app (D25)", STUDIO_ALTERNATIVE, io),
        OutOfScope("start studio", "starts a new local instance of Studio.", "Studio is a Node web app (D25)", STUDIO_ALTERNATIVE, io),
    ),
    Topic("studio", "Manage the optional AsyncAPI Studio installation (not available in this CLI, D25).", io).subcommands(
        OutOfScope("studio install", "Install the optional AsyncAPI Studio package.", "Studio is a Node web app (D25)", STUDIO_ALTERNATIVE, io),
    ),
    NotImplemented("validate", "validate asyncapi file", "C.011", io),
    // @oclif/plugin-autocomplete
    NotImplemented("autocomplete", "Display autocomplete installation instructions.", "D.001", io),
)

/** Space-separated ids of every command below [command] (e.g. `config context add`), for suggestions. */
internal fun commandIds(command: BaseCliktCommand<*>): List<String> =
    command.registeredSubcommands().flatMap { sub ->
        listOf(sub.commandName) + commandIds(sub).map { "${sub.commandName} $it" }
    }
