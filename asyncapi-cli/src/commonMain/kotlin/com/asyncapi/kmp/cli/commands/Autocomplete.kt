package com.asyncapi.kmp.cli.commands

import com.asyncapi.kmp.cli.CliIo
import com.asyncapi.kmp.cli.output.StructuredOutput
import com.github.ajalt.clikt.completion.CompletionGenerator
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.arguments.default
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.types.choice

/**
 * `asyncapi autocomplete [bash|zsh|fish]`: prints the clikt completion script to stdout (OQ30).
 * Install: `asyncapi autocomplete bash > ~/.asyncapi-complete.sh` and `source` it from the shell rc.
 *
 * Upstream: @oclif/plugin-autocomplete (bash/zsh/powershell, prints install instructions, `-r` refreshes its cache).
 * No cache here, so `-r` is accepted and ignored; powershell is not supported by clikt.
 */
internal class Autocomplete(io: CliIo) : AsyncApiCommand("autocomplete", "Display autocomplete installation instructions.", io) {
    private val shell by argument("shell", help = "Shell type (default: bash).")
        .choice(*SHELLS).default("bash")

    @Suppress("unused")
    private val refreshCache by option("-r", "--refresh-cache", help = "Accepted for compatibility; there is no cache.").flag()

    override suspend fun execute(): StructuredOutput {
        val script = CompletionGenerator.generateCompletionForCommand(currentContext.findRoot().command, shell)
        if (!json) io.out(if (script.endsWith("\n")) script else "$script\n")
        return StructuredOutput.success("Completion script for $shell.", linkedMapOf("shell" to shell, "script" to script))
    }

    private companion object {
        val SHELLS = arrayOf("bash", "zsh", "fish")
    }
}
