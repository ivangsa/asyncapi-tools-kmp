package com.asyncapi.kmp.cli.commands

import com.asyncapi.kmp.cli.CliIo
import com.asyncapi.kmp.cli.output.StructuredOutput
import com.github.ajalt.clikt.command.SuspendingCliktCommand
import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.option

/**
 * Base of every command: `--json` flag and envelope rendering (D24, D27).
 * Commands return their result from [execute]; failures are thrown as `ApplicationError` and rendered by the runner.
 * Human-readable output goes through [log] (suppressed with `--json`, like oclif `this.log`).
 *
 * Upstream: src/apps/cli/internal/base.ts
 */
internal abstract class AsyncApiCommand(
    name: String,
    private val description: String,
    protected val io: CliIo,
) : SuspendingCliktCommand(name) {
    val json: Boolean by option("--json", help = "Format output as json.").flag()

    override fun help(context: Context): String = description

    /** Runs the command; the returned result is printed as the `--json` envelope (nothing without `--json`). */
    abstract suspend fun execute(): StructuredOutput?

    final override suspend fun run() {
        val result = execute() ?: return
        if (json) io.out(result.render())
    }

    protected fun log(text: String) {
        if (!json) io.out(text + "\n")
    }

    /** Like [log] for stderr (`this.logToStderr`); also suppressed with `--json` so the envelope is the only output. */
    protected fun logErr(text: String) {
        if (!json) io.err(text + "\n")
    }
}
