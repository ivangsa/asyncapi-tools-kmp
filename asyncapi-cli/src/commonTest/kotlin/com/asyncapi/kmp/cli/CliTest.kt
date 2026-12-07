package com.asyncapi.kmp.cli

import com.asyncapi.kmp.cli.commands.AsyncApiCommand
import com.asyncapi.kmp.cli.errors.ApplicationError
import com.asyncapi.kmp.cli.errors.CliErrorCode
import com.asyncapi.kmp.cli.output.StructuredOutput
import com.asyncapi.kmp.cli.testing.cli
import com.asyncapi.kmp.cli.testing.envelopeShape
import com.asyncapi.kmp.cli.testing.golden
import com.github.ajalt.clikt.core.Abort
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.groups.mutuallyExclusiveOptions
import com.github.ajalt.clikt.parameters.groups.single
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.options.required
import com.github.ajalt.clikt.parameters.types.int
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CliTest {
    private fun JsonObject.str(key: String) = getValue(key).jsonPrimitive.content
    private fun JsonObject.errorCode() = getValue("errors").jsonArray.single().jsonObject.str("code")

    // --- root, help, version ---

    @Test
    fun `no arguments shows help and exits 0`() = runTest {
        val r = cli()
        assertEquals(0, r.exitCode)
        assertTrue("Usage: asyncapi" in r.stdout, r.stdout)
        assertTrue("generate" in r.stdout && "validate" in r.stdout, r.stdout)
    }

    @Test
    fun `--version shows cli, parser and modelina versions`() = runTest {
        for (flag in listOf("--version", "--v")) {
            val r = cli(flag)
            assertEquals(0, r.exitCode)
            assertEquals(AsyncApiVersions, r.stdout.lines().filter { it.isNotEmpty() }.map { it.substringBefore('/') })
            assertTrue(r.stdout.startsWith("asyncapi-cli/${BuildInfo.CLI_VERSION}\n"), r.stdout)
        }
    }

    @Test
    fun `--help on a command exits 0`() = runTest {
        val r = cli("validate", "--help")
        assertEquals(0, r.exitCode)
        assertTrue("Usage: asyncapi validate" in r.stdout, r.stdout)
    }

    // --- topics ---

    @Test
    fun `--json without subcommand gives the root topic envelope`() = runTest {
        val r = cli("--json")
        assertEquals(0, r.exitCode)
        assertEquals("AsyncAPI command help retrieved.", r.json.str("message"))
    }

    @Test
    fun `topic without subcommand shows help`() = runTest {
        val r = cli("generate")
        assertEquals(0, r.exitCode)
        assertTrue("Usage: asyncapi generate" in r.stdout && "models" in r.stdout, r.stdout)
    }

    @Test
    fun `topic --json renders the success envelope like oclif logJson`() = runTest {
        val r = cli("config", "context", "--json")
        assertEquals(0, r.exitCode)
        assertEquals(
            """
            |{
            |  "status": "success",
            |  "message": "Context command help retrieved.",
            |  "data": {
            |    "topic": "config context",
            |    "help": "Manage short aliases for full paths to AsyncAPI documents",
            |    "warnings": []
            |  },
            |  "errors": []
            |}
            |""".trimMargin(),
            r.stdout,
        )
    }

    @Test
    fun `success envelope has the shape of the optimize golden`() = runTest {
        val expected = golden("optimize/unoptimized-json.json").getValue("json").jsonObject
        val actual = cli("generate", "--json").json
        assertEquals(envelopeShape(expected), envelopeShape(actual))
        assertEquals(expected.str("status"), actual.str("status"))
        assertTrue(actual.getValue("data") is JsonObject)
        assertEquals(JsonArray(emptyList()), actual.getValue("errors"))
    }

    // --- unknown commands / flags ---

    @Test
    fun `unknown command exits 127`() = runTest {
        val r = cli("validat", "x.yml")
        assertEquals(127, r.exitCode)
        assertTrue("validat is not a asyncapi command. Did you mean validate?" in r.stderr, r.stderr)
        assertEquals("", r.stdout)
    }

    @Test
    fun `unknown command --json prints the compact hook envelope`() = runTest {
        val r = cli("generate", "modles", "--json")
        assertEquals(127, r.exitCode)
        assertEquals(1, r.stdout.trimEnd('\n').lines().size, r.stdout)
        assertEquals(
            """{"status":"error","message":"generate modles is not a asyncapi command. Did you mean generate models?",""" +
                """"data":{"command":"generate modles","suggestion":"generate models"},""" +
                """"errors":[{"code":"COMMAND_NOT_FOUND","message":"generate modles is not a asyncapi command. Did you mean generate models?"}]}""" + "\n",
            r.stdout,
        )
    }

    @Test
    fun `unknown root flag exits 127 like oclif`() = runTest {
        assertEquals(127, cli("--foo").exitCode)
    }

    @Test
    fun `unknown flag on a command exits 51`() = runTest {
        val r = cli("generate", "--foo")
        assertEquals(51, r.exitCode)
        assertTrue("--foo" in r.stderr, r.stderr)
        val j = cli("generate", "--foo", "--json")
        assertEquals(51, j.exitCode)
        assertEquals("CLI_FLAG_INVALID", j.json.errorCode())
        assertTrue(j.stdout.startsWith("{\n  \"status\": \"error\",\n"), j.stdout)
    }

    // --- stubs and out-of-scope commands ---

    @Test
    fun `not yet implemented commands fail with their task`() = runTest {
        val stubs = mapOf(
            "bundle" to "C.013", "config analytics" to "C.004", "config auth add" to "C.004",
            "config context add" to "C.004", "config context current" to "C.004", "config context edit" to "C.004",
            "config context init" to "C.004", "config context list" to "C.004", "config context remove" to "C.004",
            "config context use" to "C.004", "config versions" to "C.004", "diff" to "C.016", "format" to "C.007",
            "generate fromTemplate" to "G.007", "generate models" to "C.006", "new file" to "C.008",
            "new template" to "G.007", "optimize" to "C.016", "pretty" to "C.007", "validate" to "C.011",
            "autocomplete" to "D.001",
        )
        for ((path, task) in stubs) {
            val r = cli(*path.split(' ').toTypedArray(), "doc.yml", "-o", "out", "--unknown-flag")
            assertEquals(1, r.exitCode, path)
            assertEquals("ApplicationError: `asyncapi $path` is not implemented yet ($task).\n", r.stderr, path)
        }
    }

    @Test
    fun `not yet implemented command --json envelope`() = runTest {
        val r = cli("validate", "doc.yml", "--json")
        assertEquals(1, r.exitCode)
        assertEquals("INTERNAL_ERROR", r.json.errorCode())
        assertEquals(JsonPrimitive("C.011"), r.json.getValue("data").jsonObject["task"])
    }

    @Test
    fun `error envelope has the shape of the validate golden`() = runTest {
        val expected = golden("validate/invalid-json.json").getValue("json").jsonObject
        val actual = cli("validate", "specification-invalid.yml", "--json").json
        assertEquals(envelopeShape(expected), envelopeShape(actual))
        assertEquals(expected.str("status"), actual.str("status"))
        assertEquals(actual.str("message"), actual.getValue("errors").jsonArray.single().jsonObject.str("message"))
    }

    @Test
    fun `out-of-scope commands exit 127 and suggest the alternative`() = runTest {
        val out = mapOf(
            "convert" to "@asyncapi/converter",
            "start api" to "npx @asyncapi/cli start api",
            "start preview" to "studio.asyncapi.com",
            "start studio" to "studio.asyncapi.com",
            "studio install" to "studio.asyncapi.com",
            "generate client" to "asyncapi generate fromTemplate",
        )
        for ((path, alternative) in out) {
            val r = cli(*path.split(' ').toTypedArray(), "doc.yml")
            assertEquals(127, r.exitCode, path)
            assertTrue(r.stderr.startsWith("ApplicationError: `asyncapi $path` is not available in this CLI"), r.stderr)
            assertTrue(alternative in r.stderr, r.stderr)
            assertTrue("D25" in r.stderr, r.stderr)
            val j = cli(*path.split(' ').toTypedArray(), "--json")
            assertEquals(127, j.exitCode)
            assertEquals("COMMAND_NOT_FOUND", j.json.errorCode())
        }
    }

    // --- usage errors and failures (own test command) ---

    private class Probe(io: CliIo) : AsyncApiCommand("probe", "test command", io) {
        val file by argument()
        val port by option("--port").int()
        val name by option("--name").required()
        val mode by mutuallyExclusiveOptions(option("--enable").flag(), option("--disable").flag()).single()
        override suspend fun execute(): StructuredOutput? = when (file) {
            "abort" -> throw Abort()
            "boom" -> throw IllegalStateException("boom")
            "app" -> throw ApplicationError(CliErrorCode.CONTEXT_NOT_FOUND, "no ctx", details = linkedMapOf("context" to "x"))
            else -> StructuredOutput.success("ok", linkedMapOf("file" to file, "port" to port))
        }
    }

    private suspend fun probe(vararg args: String) = cli(*args, root = ::Probe)

    @Test
    fun `usage errors map to upstream args exit codes`() = runTest {
        assertEquals(0, probe("a.yml", "--name", "n").exitCode)
        assertEquals(50, probe("--name", "n").exitCode) // missing argument
        assertEquals(50, probe("a.yml").exitCode) // missing required option
        assertEquals(51, probe("a.yml", "b.yml", "--name", "n").exitCode) // unexpected argument
        assertEquals(51, probe("a.yml", "--name", "n", "--port", "x").exitCode) // not an integer
        assertEquals(51, probe("a.yml", "--name").exitCode) // option without value
        assertEquals(52, probe("a.yml", "--name", "n", "--enable", "--disable").exitCode) // exclusive
        val j = probe("--name", "n", "--json")
        assertEquals("CLI_ARGUMENT_REQUIRED", j.json.errorCode())
        assertEquals(JsonNull, j.json["data"])
    }

    @Test
    fun `failures map to exit codes`() = runTest {
        assertEquals(130, probe("abort", "--name", "n").exitCode)
        val boom = probe("boom", "--name", "n")
        assertEquals(1, boom.exitCode)
        assertEquals("Error: boom\n", boom.stderr)
        val app = probe("app", "--name", "n")
        assertEquals(55, app.exitCode)
        assertEquals("ApplicationError: no ctx\n", app.stderr)
        val j = probe("app", "--name", "n", "--json")
        assertEquals(55, j.exitCode)
        assertEquals("", j.stderr)
        assertEquals(
            "{\n  \"status\": \"error\",\n  \"message\": \"no ctx\",\n  \"data\": {\n    \"context\": \"x\"\n  },\n" +
                "  \"errors\": [\n    {\n      \"code\": \"CONTEXT_NOT_FOUND\",\n      \"message\": \"no ctx\"\n    }\n  ]\n}\n",
            j.stdout,
        )
    }

    @Test
    fun `--json success result and no human output`() = runTest {
        val r = probe("a.yml", "--name", "n", "--port", "8", "--json")
        assertEquals(0, r.exitCode)
        assertEquals("{\"file\":\"a.yml\",\"port\":8}", r.json.getValue("data").toString())
        assertFalse(probe("a.yml", "--name", "n").stdout.isNotEmpty())
    }

    @Test
    fun `--json after -- is an argument`() {
        assertFalse(AsyncApiCli.isJsonRequested(listOf("validate", "--", "--json")))
        assertTrue(AsyncApiCli.isJsonRequested(listOf("validate", "--json")))
    }

    @Test
    fun `interrupted envelope`() {
        assertEquals(
            """{"status":"error","message":"The command was interrupted.","data":{"event":"server.stopped","reason":"signal"},""" +
                """"errors":[{"code":"INTERRUPTED","message":"The command was interrupted."}]}""" + "\n",
            AsyncApiCli.interruptedOutput(),
        )
    }

    private companion object {
        val AsyncApiVersions = listOf("asyncapi-cli", "asyncapi-parser", "asyncapi-modelina")
    }
}
