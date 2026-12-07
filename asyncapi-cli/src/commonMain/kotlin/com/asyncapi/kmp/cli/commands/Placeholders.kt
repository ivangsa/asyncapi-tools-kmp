package com.asyncapi.kmp.cli.commands

import com.asyncapi.kmp.cli.CliIo
import com.asyncapi.kmp.cli.errors.ApplicationError
import com.asyncapi.kmp.cli.errors.CliErrorCode
import com.asyncapi.kmp.cli.output.StructuredOutput
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.arguments.multiple

/**
 * A command that accepts any arguments/flags and always fails: registered so the upstream command tree
 * is complete (help, suggestions) before each command is implemented.
 */
internal abstract class Placeholder(name: String, description: String, io: CliIo) :
    AsyncApiCommand(name, description, io) {
    override val treatUnknownOptionsAsArgs: Boolean = true

    @Suppress("unused")
    private val ignored by argument("args", help = "ignored").multiple()

    abstract fun failure(): ApplicationError

    final override suspend fun execute(): StructuredOutput = throw failure()
}

/** Upstream command not ported yet: exit 1, "not implemented yet (<task>)". */
internal class NotImplemented(
    private val path: String,
    description: String,
    private val task: String,
    io: CliIo,
) : Placeholder(path.substringAfterLast(' '), description, io) {
    override fun failure() = ApplicationError(
        CliErrorCode.INTERNAL_ERROR,
        "`asyncapi $path` is not implemented yet ($task).",
        details = linkedMapOf("command" to path, "task" to task),
    )
}

/** Upstream command permanently out of scope (D25, D40): exit 127 with the alternative. */
internal class OutOfScope(
    private val path: String,
    description: String,
    private val reason: String,
    private val alternative: String,
    io: CliIo,
) : Placeholder(path.substringAfterLast(' '), description, io) {
    override fun failure() = ApplicationError(
        CliErrorCode.COMMAND_NOT_FOUND,
        "`asyncapi $path` is not available in this CLI: $reason. $alternative",
        details = linkedMapOf("command" to path, "alternative" to alternative),
    )
}
