package com.asyncapi.kmp.cli.commands

import com.asyncapi.kmp.cli.CliIo
import com.asyncapi.kmp.cli.output.StructuredOutput

/**
 * A command group (`generate`, `config`, ...). Without a subcommand clikt raises `PrintHelpMessage` and the
 * runner shows its help (`--json`: [result], `{topic, help, warnings}` like upstream), exit 0.
 *
 * Upstream: src/apps/cli/commands/{generate,new,start,studio,config,config/context}/index.ts
 */
internal open class Topic(
    name: String,
    private val description: String,
    io: CliIo,
    /** upstream `topic` value and result message prefix, e.g. `config context` / `Context`. */
    private val topicId: String = name,
    private val label: String = name.replaceFirstChar { it.uppercase() },
) : AsyncApiCommand(name, description, io) {
    /** Group commands do nothing themselves when a subcommand runs. */
    override suspend fun execute(): StructuredOutput? = null

    fun result(): StructuredOutput = StructuredOutput.success(
        "$label command help retrieved.",
        linkedMapOf("topic" to topicId, "help" to description, "warnings" to emptyList<Any>()),
    )
}
