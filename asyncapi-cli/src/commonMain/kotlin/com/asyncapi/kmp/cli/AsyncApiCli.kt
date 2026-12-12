package com.asyncapi.kmp.cli

import com.asyncapi.kmp.engine.CliServices
import com.asyncapi.kmp.cli.commands.AsyncApiCommand
import com.asyncapi.kmp.cli.commands.Topic
import com.asyncapi.kmp.cli.commands.commandIds
import com.asyncapi.kmp.cli.commands.commandTree
import com.asyncapi.kmp.engine.errors.ApplicationError
import com.asyncapi.kmp.engine.errors.CliErrorCode
import com.asyncapi.kmp.cli.errors.ErrorMapper
import com.asyncapi.kmp.cli.output.StructuredError
import com.asyncapi.kmp.cli.output.StructuredOutput
import com.asyncapi.kmp.cli.output.StructuredStatus
import com.github.ajalt.clikt.command.parse
import com.github.ajalt.clikt.core.Abort
import com.github.ajalt.clikt.core.BaseCliktCommand
import com.github.ajalt.clikt.core.NoSuchArgument
import com.github.ajalt.clikt.core.NoSuchOption
import com.github.ajalt.clikt.core.NoSuchSubcommand
import com.github.ajalt.clikt.core.PrintHelpMessage
import com.github.ajalt.clikt.core.PrintMessage
import com.github.ajalt.clikt.core.ProgramResult
import com.github.ajalt.clikt.core.UsageError
import kotlin.coroutines.cancellation.CancellationException

/**
 * Entry point shared by the platform mains and in-process tests: parses [argv], runs the command,
 * renders failures (stderr, or the `--json` envelope on stdout) and returns the process exit code.
 *
 * Upstream: src/apps/cli/internal/base.ts (`catch`), hooks/command_not_found/myhook.ts
 */
internal object AsyncApiCli {
    suspend fun run(argv: List<String>, io: CliIo, services: CliServices = CliServices.platform()): Int =
        run(commandTree(io, services), argv, io)

    suspend fun run(root: AsyncApiCommand, argv: List<String>, io: CliIo): Int {
        val jsonMode = isJsonRequested(argv)
        return try {
            root.parse(argv)
            0
        } catch (e: CancellationException) {
            throw e
        } catch (e: PrintHelpMessage) {
            val help = root.getFormattedHelp(e).orEmpty().trimEnd() + "\n"
            val topic = e.context?.command as? Topic
            when {
                // group command without subcommand (incl. bare `asyncapi`): help, exit 0 like upstream
                e.error && topic != null -> {
                    io.out(if (jsonMode) topic.result().render() else help)
                    0
                }
                e.error -> {
                    io.err(help)
                    CliErrorCode.CLI_ARGUMENT_REQUIRED.exitCode
                }
                else -> {
                    io.out(help)
                    e.statusCode
                }
            }
        } catch (e: PrintMessage) {
            val text = e.message.orEmpty() + "\n"
            if (e.printError) io.err(text) else io.out(text)
            e.statusCode
        } catch (e: Abort) {
            fail(root, argv, e, jsonMode, io)
        } catch (e: ProgramResult) {
            e.statusCode
        } catch (e: Throwable) {
            fail(root, argv, e, jsonMode, io)
        }
    }

    /** `--json` anywhere before `--` (upstream: oclif `jsonEnabled()`, command_not_found hook). */
    fun isJsonRequested(argv: List<String>): Boolean = argv.takeWhile { it != "--" }.contains("--json")

    /** Envelope printed on SIGINT with `--json` (upstream `installSigintHandler`). */
    fun interruptedOutput(): String {
        val message = "The command was interrupted."
        return StructuredOutput(
            StructuredStatus.ERROR, message,
            linkedMapOf("event" to "server.stopped", "reason" to "signal"),
            listOf(StructuredError(CliErrorCode.INTERRUPTED.name, message)),
        ).render(pretty = false)
    }

    private fun fail(root: AsyncApiCommand, argv: List<String>, error: Throwable, jsonMode: Boolean, io: CliIo): Int {
        val unknown = (error as? UsageError)?.let { unknownCommand(root, argv, it) }
        val notFound = unknown != null
        val mapped = if (unknown != null) commandNotFound(root, unknown, error) else ErrorMapper.map(error)
        when {
            // upstream hook writes the envelope compact; command errors go through oclif logJson (2-space indent)
            jsonMode -> io.out(StructuredOutput.error(mapped).render(pretty = !notFound))
            notFound -> io.err("Error: ${mapped.message}\nRun `asyncapi --help` for a list of available commands.\n")
            error is UsageError -> io.err(root.getFormattedHelp(error).orEmpty().trimEnd() + "\n")
            else -> io.err("${mapped.displayName}: ${mapped.message}\n")
        }
        return mapped.exitCode
    }

    /**
     * The unknown command id (space-separated, e.g. `generate modles`) when [error] means "not a command":
     * unknown subcommand (clikt: [NoSuchSubcommand], or [NoSuchArgument] when more tokens follow) or unknown
     * flag on the root (oclif looks `asyncapi --foo` up as a command id).
     */
    private fun unknownCommand(root: AsyncApiCommand, argv: List<String>, error: UsageError): String? {
        val command = error.context?.command
        return when {
            error is NoSuchOption && error.context?.parent == null -> error.paramName
            error is NoSuchSubcommand || (error is NoSuchArgument && command?.registeredSubcommands()?.isNotEmpty() == true) -> {
                var current: BaseCliktCommand<*> = root
                val path = mutableListOf<String>()
                for (token in argv.takeWhile { it != "--" }) {
                    if (token.startsWith("-")) continue
                    val sub = current.registeredSubcommands().firstOrNull { it.commandName == token }
                    path += token
                    if (sub == null) break
                    current = sub
                }
                path.joinToString(" ")
            }
            else -> null
        }
    }

    private fun commandNotFound(root: AsyncApiCommand, command: String, error: Throwable): ApplicationError {
        val suggestion = commandIds(root).minByOrNull { levenshtein(command, it) }.orEmpty()
        return ApplicationError(
            CliErrorCode.COMMAND_NOT_FOUND,
            "$command is not a asyncapi command. Did you mean $suggestion?",
            details = linkedMapOf("command" to command, "suggestion" to suggestion),
            displayName = "Error",
            cause = error,
        )
    }

    private fun levenshtein(a: String, b: String): Int {
        var prev = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            val cur = IntArray(b.length + 1)
            cur[0] = i
            for (j in 1..b.length) {
                cur[j] = minOf(prev[j] + 1, cur[j - 1] + 1, prev[j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1)
            }
            prev = cur
        }
        return prev[b.length]
    }
}
