package com.asyncapi.kmp.cli.testing

import com.asyncapi.kmp.cli.AsyncApiCli
import com.asyncapi.kmp.cli.CliIo
import com.asyncapi.kmp.engine.CliServices
import com.asyncapi.kmp.cli.commands.AsyncApiCommand
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

internal class CapturingIo : CliIo {
    val stdout = StringBuilder()
    val stderr = StringBuilder()
    override fun out(text: String) { stdout.append(text) }
    override fun err(text: String) { stderr.append(text) }
}

internal class CliResult(val exitCode: Int, val stdout: String, val stderr: String) {
    /** stdout parsed as one JSON value (the `--json` envelope). */
    val json: JsonObject get() = Json.parseToJsonElement(stdout).jsonObject
}

/** Runs `asyncapi <args>` in-process (full command tree, or [root] built on the capturing io). */
internal suspend fun cli(
    vararg args: String,
    services: CliServices? = null,
    root: ((CliIo) -> AsyncApiCommand)? = null,
): CliResult {
    val io = CapturingIo()
    val code = if (services != null) AsyncApiCli.run(args.toList(), io, services) else if (root == null) AsyncApiCli.run(args.toList(), io) else AsyncApiCli.run(root(io), args.toList(), io)
    return CliResult(code, io.stdout.toString(), io.stderr.toString())
}

/** An testing/oracle/cli golden (D31). */
internal fun golden(case: String): JsonObject =
    Json.parseToJsonElement(readTextFile("${TestPaths.CLI_GOLDENS}/$case")).jsonObject

/** Envelope shape: object key order recursively for the envelope + `errors[]` items (data is command-specific). */
internal fun envelopeShape(envelope: JsonObject): List<String> = buildList {
    addAll(envelope.keys)
    (envelope["errors"] as? kotlinx.serialization.json.JsonArray)?.forEach { e: JsonElement ->
        addAll(e.jsonObject.keys.map { "errors[].$it" })
    }
}
