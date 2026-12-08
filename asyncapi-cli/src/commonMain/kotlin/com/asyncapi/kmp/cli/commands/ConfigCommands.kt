package com.asyncapi.kmp.cli.commands

import com.asyncapi.kmp.cli.BuildInfo
import com.asyncapi.kmp.cli.CliIo
import com.asyncapi.kmp.cli.CliServices
import com.asyncapi.kmp.cli.config.AuthEntry
import com.asyncapi.kmp.cli.config.ContextStore
import com.asyncapi.kmp.cli.errors.ApplicationError
import com.asyncapi.kmp.cli.errors.CliErrorCode
import com.asyncapi.kmp.cli.output.StructuredOutput
import com.asyncapi.kmp.cli.output.StructuredStatus
import com.github.ajalt.clikt.core.context
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.arguments.optional
import com.github.ajalt.clikt.parameters.options.default
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.multiple
import com.github.ajalt.clikt.parameters.options.option

private const val INIT_HINT = "You have no context file configured.\nRun asyncapi config context init to initialize it."

/** Absolute form of [path] (upstream `path.resolve`). */
private fun CliServices.absolute(path: String): String = fs.resolve(env.cwd, path)

/**
 * Runs a context store [action], mapping the store's missing/empty context file errors to the messages of the
 * command (upstream catches `MissingContextFileError`/`ContextFileEmptyError` per command).
 */
private fun <T> ContextStore.guarded(unableTo: String, action: () -> T): T = try {
    action()
} catch (e: ApplicationError) {
    throw when (e.code) {
        CliErrorCode.CONTEXT_FILE_NOT_FOUND ->
            ApplicationError(e.code, "Unable to $unableTo. $INIT_HINT", cause = e)
        CliErrorCode.CONTEXT_FILE_EMPTY -> ApplicationError(e.code, "Context file $path is empty.", cause = e)
        else -> e
    }
}

private fun usageHints(name: String) =
    "You can set it as your current context:\n  asyncapi config context use $name\n" +
        "You can use this context when needed by passing $name as a parameter:\n  asyncapi validate $name"

/** Upstream: src/apps/cli/commands/config/context/add.ts */
internal class ContextAdd(io: CliIo, private val services: CliServices) :
    AsyncApiCommand("add", "Add a context to the store", io) {
    private val name by argument("context-name", help = "context name")
    private val specFilePath by argument("spec-file-path", help = "file path of the spec file")
    private val setCurrent by option("-s", "--set-current", help = "Set context being added as the current context").flag()

    override suspend fun execute(): StructuredOutput {
        val store = services.contexts
        store.guarded("add context") {
            store.add(name, specFilePath)
            log("Context $name added successfully!\n${usageHints(name)}")
            if (setCurrent) {
                store.use(name)
                log("\nThe newly added context, $name, is set as your current context!")
            }
        }
        return StructuredOutput.success(
            "Context added successfully.",
            linkedMapOf(
                "name" to name, "path" to services.absolute(specFilePath), "current" to setCurrent,
                "contextFile" to store.path, "warnings" to emptyList<Any>(),
            ),
        )
    }
}

/** Upstream: src/apps/cli/commands/config/context/edit.ts */
internal class ContextEdit(io: CliIo, private val services: CliServices) :
    AsyncApiCommand("edit", "Edit a context in the store", io) {
    private val name by argument("context-name", help = "context name")
    private val newSpecFilePath by argument("new-spec-file-path", help = "file path of the spec file")

    override suspend fun execute(): StructuredOutput {
        val store = services.contexts
        val previous = store.guarded("edit context") {
            val previous = store.load().store[name]
            store.edit(name, newSpecFilePath)
            previous
        }
        log("Context $name edited successfully!\n${usageHints(name)}")
        return StructuredOutput.success(
            "Context edited successfully.",
            linkedMapOf(
                "name" to name, "previousPath" to previous?.let { services.absolute(it) },
                "path" to services.absolute(newSpecFilePath), "contextFile" to store.path,
                "warnings" to emptyList<Any>(),
            ),
        )
    }
}

/** Upstream: src/apps/cli/commands/config/context/current.ts */
internal class ContextCurrent(io: CliIo, private val services: CliServices) :
    AsyncApiCommand("current", "Shows the current context that is being used", io) {
    override suspend fun execute(): StructuredOutput {
        val store = services.contexts
        val current = try {
            store.guarded("show current context") { store.current() }
        } catch (e: ApplicationError) {
            if (e.code != CliErrorCode.CURRENT_CONTEXT_NOT_SET) throw e
            throw ApplicationError(
                e.code, "No context is set as current.\nRun asyncapi config context to see all available options.", cause = e,
            )
        }
        log("${current.current}: ${current.context}")
        return StructuredOutput.success(
            "Current context retrieved.",
            linkedMapOf(
                "context" to linkedMapOf("name" to current.current, "path" to services.absolute(current.context)),
                "contextFile" to store.path, "warnings" to emptyList<Any>(),
            ),
        )
    }
}

/** Upstream: src/apps/cli/commands/config/context/list.ts */
internal class ContextList(io: CliIo, private val services: CliServices) :
    AsyncApiCommand("list", "List all the stored contexts in the store", io) {
    override suspend fun execute(): StructuredOutput {
        val store = services.contexts
        val file = try {
            store.load()
        } catch (e: ApplicationError) {
            if (e.code != CliErrorCode.CONTEXT_FILE_NOT_FOUND) throw e
            val message = "Unable to list contexts. $INIT_HINT"
            log("$message\n")
            return warning("No context file is configured.", store, emptyList(), "CONTEXT_FILE_NOT_FOUND", message)
        }
        if (file.isEmpty) {
            val message = "Context file ${store.path} is empty."
            log(message)
            return warning("No contexts are configured.", store, emptyList(), "CONTEXT_FILE_EMPTY", message)
        }
        for ((name, path) in file.store) log("$name: $path")
        return StructuredOutput.success(
            "Contexts retrieved.",
            linkedMapOf(
                "contexts" to file.store.map { (name, path) ->
                    linkedMapOf("name" to name, "path" to services.absolute(path), "current" to (file.current == name))
                },
                "contextFile" to store.path, "warnings" to emptyList<Any>(),
            ),
        )
    }

    private fun warning(message: String, store: ContextStore, contexts: List<Any>, code: String, text: String) =
        StructuredOutput.success(
            message,
            linkedMapOf(
                "contexts" to contexts, "contextFile" to store.path,
                "warnings" to listOf(linkedMapOf("code" to code, "message" to text)),
            ),
            StructuredStatus.WARNING,
        )
}

/** Upstream: src/apps/cli/commands/config/context/remove.ts */
internal class ContextRemove(io: CliIo, private val services: CliServices) :
    AsyncApiCommand("remove", "Delete a context from the store", io) {
    private val name by argument("context-name", help = "Name of the context to delete")

    override suspend fun execute(): StructuredOutput {
        val store = services.contexts
        val (removed, wasCurrent) = store.guarded("remove context") {
            val file = store.load()
            val removed = file.store[name]
            val wasCurrent = file.current == name
            store.remove(name)
            removed!! to wasCurrent
        }
        log("Context $name removed successfully!\n")
        return StructuredOutput.success(
            "Context removed successfully.",
            linkedMapOf(
                "name" to name, "path" to services.absolute(removed), "wasCurrent" to wasCurrent,
                "contextFile" to store.path, "warnings" to emptyList<Any>(),
            ),
        )
    }
}

/** Upstream: src/apps/cli/commands/config/context/use.ts */
internal class ContextUse(io: CliIo, private val services: CliServices) :
    AsyncApiCommand("use", "Set a context as current", io) {
    private val name by argument("context-name", help = "name of the saved context")

    override suspend fun execute(): StructuredOutput {
        val store = services.contexts
        val path = store.guarded("set the current context") {
            val path = store.load().store[name]
            store.use(name)
            path!!
        }
        log("Context $name is now set as current.")
        return StructuredOutput.success(
            "Current context updated.",
            linkedMapOf(
                "name" to name, "path" to services.absolute(path), "contextFile" to store.path,
                "warnings" to emptyList<Any>(),
            ),
        )
    }
}

/** Upstream: src/apps/cli/commands/config/context/init.ts */
internal class ContextInit(io: CliIo, private val services: CliServices) :
    AsyncApiCommand("init", "Initialize context", io) {
    private val contextFilePath by argument(
        "context-file-path",
        help = "Specify directory in which context file should be created:\n" +
            "- current directory          : asyncapi config context init . (default)\n" +
            "- root of current repository : asyncapi config context init ./\n" +
            "- user's home directory      : asyncapi config context init ~",
    ).optional()

    override suspend fun execute(): StructuredOutput {
        val path = services.contexts.init(contextFilePath)
        log("Context initialized at $path")
        return StructuredOutput.success(
            "Context initialized successfully.",
            linkedMapOf("path" to path, "created" to true, "warnings" to emptyList<Any>()),
        )
    }
}

/**
 * `-h` is `--header` here (no short help flag), like upstream.
 * Upstream: src/apps/cli/commands/config/auth/add.ts
 */
internal class AuthAdd(io: CliIo, private val services: CliServices) : AsyncApiCommand(
    "add", "Add an authentication config for resolving \$ref files requiring HTTP Authorization.", io,
) {
    init {
        context { helpOptionNames = setOf("--help") }
    }

    private val pattern by argument("pattern", help = "Glob pattern for matching protected URLs (e.g. github.com/org/repo/**/*.*)")
    private val token by argument(
        "token",
        help = "Authentication token or environment variable reference (prefix with $, e.g. \$GITHUB_TOKEN)",
    )
    private val authType by option("-a", "--auth-type", help = "Authentication type (default is \"Bearer\")")
    private val header by option("-h", "--header", help = "Additional header in key=value format; can be used multiple times").multiple()

    override suspend fun execute(): StructuredOutput {
        val variable = AuthEntry.tokenVariable(token)
        val headers = linkedMapOf<String, String>()
        for (entry in header) {
            // QUIRK Q304 (fixed): upstream `split('=')` cuts the value at a second `=` (`k=a=b` -> `a`).
            val key = entry.substringBefore('=').trim()
            val value = entry.substringAfter('=', "").trim()
            if (key.isNotEmpty() && value.isNotEmpty()) headers[key] = value else io.err("Warning: Ignored invalid header format: $entry\n")
        }
        val type = authType?.takeIf { it.isNotEmpty() } ?: "Bearer"
        // Q303 (fixed): the token is stored as given (`$VAR` included) and resolved when used.
        val entry = AuthEntry(pattern, token, type, headers.takeIf { it.isNotEmpty() })
        try {
            services.auth.add(entry)
        } catch (e: ApplicationError) {
            throw ApplicationError(
                CliErrorCode.CONFIG_WRITE_FAILED, "Failed to add auth config: ${e.message}", cause = e,
            )
        }
        log("Auth config added for $pattern using ${if (variable != null) "env var ($variable)" else "raw token"} with auth type $type")
        if (entry.headers != null) log("Headers: ${com.asyncapi.kmp.cli.output.JsonText.stringify(entry.headers, "  ")}")
        return StructuredOutput.success(
            "Authentication config added.",
            linkedMapOf(
                "pattern" to pattern, "authType" to type, "tokenSource" to if (variable != null) "environment" else "literal",
                "headers" to headers, "configPath" to services.auth.path, "warnings" to emptyList<Any>(),
            ),
        )
    }
}

/** Upstream: src/apps/cli/commands/config/versions.ts (D32: own cli + parser + modelina versions). */
internal class ConfigVersions(io: CliIo) : AsyncApiCommand("versions", "Show versions of AsyncAPI tools used", io) {
    override suspend fun execute(): StructuredOutput {
        val packages = listOf("asyncapi-parser" to BuildInfo.PARSER_VERSION, "asyncapi-modelina" to BuildInfo.MODELINA_VERSION)
        log("\nasyncapi-cli/${BuildInfo.CLI_VERSION}\n")
        packages.forEachIndexed { i, (name, version) ->
            log("  ${if (i == packages.lastIndex) "└" else "├"}$name/$version" + if (i == packages.lastIndex) "\n" else "")
        }
        log("Repository: $REPOSITORY")
        return StructuredOutput.success(
            "AsyncAPI tool versions retrieved.",
            linkedMapOf(
                "cli" to linkedMapOf("name" to "asyncapi-cli", "version" to BuildInfo.CLI_VERSION),
                "packages" to packages.map { (name, version) -> linkedMapOf("name" to name, "version" to version) },
                "repository" to REPOSITORY,
                "warnings" to emptyList<Any>(),
            ),
        )
    }

    private companion object {
        const val REPOSITORY = "https://github.com/asyncapi/asyncapi-tools-kmp"
    }
}

/**
 * No-op (D32): no telemetry is collected; upstream's flags are accepted and ignored.
 * Upstream: src/apps/cli/commands/config/analytics.ts
 */
internal class ConfigAnalytics(io: CliIo) : AsyncApiCommand("analytics", "Enable or disable analytics for metrics collection", io) {
    @Suppress("unused")
    private val disable by option("-d", "--disable", help = "disable analytics (no-op)").flag()

    @Suppress("unused")
    private val enable by option("-e", "--enable", help = "enable analytics (no-op)").flag()

    @Suppress("unused")
    private val status by option("-s", "--status", help = "show current status of analytics (no-op)").flag()

    override suspend fun execute(): StructuredOutput {
        val message = "No telemetry is collected by this CLI; there is nothing to enable or disable."
        log("\n$message\n")
        return StructuredOutput.success(
            "No telemetry is collected.",
            linkedMapOf("enabled" to false, "changed" to false, "warnings" to emptyList<Any>()),
        )
    }
}
