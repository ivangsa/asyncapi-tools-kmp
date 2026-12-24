package com.asyncapi.kmp.cli.commands

import com.asyncapi.kmp.cli.output.STRUCTURAL_CODES
import com.asyncapi.kmp.cli.output.pathToPointer
import com.asyncapi.kmp.cli.testing.CliGolden
import com.asyncapi.kmp.cli.testing.CliResult
import com.asyncapi.kmp.cli.testing.withWorld
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * `validate` (C.011): testing/oracle/cli goldens (D31: exit code + (pointer, severity) of structural diagnostics)
 * plus own cases for flags, exit codes, `--json` envelope.
 */
class ValidateCommandTest {
    private val validYaml = """
        asyncapi: 3.0.0
        info:
          title: T
          version: 1.0.0
        channels: {}
    """.trimIndent() + "\n"

    private val invalidYaml = """
        asyncapi: 2.2.0
        info:
          title: Account Service
        version: 1.0.0
        description: misplaced
        channels:
          user/signedup:
            subscribe:
              message:
                payload:
                  type: object
    """.trimIndent() + "\n"

    private fun CliResult.data(): JsonObject = json.getValue("data").jsonObject
    private fun CliResult.errorCode() = json.getValue("errors").jsonArray.single().jsonObject.getValue("code").jsonPrimitive.content

    // --- oracle goldens (D31) ---

    @Test
    fun `validate goldens`() = runTest {
        val goldens = CliGolden.all("validate")
        assertTrue(goldens.isNotEmpty(), "no validate goldens")
        for (g in goldens) withWorld {
            g.setUp(this)
            val r = g.run(this)
            g.assertExit(r)
            // (pointer, severity) sets come from `--json` goldens only; stylish goldens pin the exit code
            if ("--json" in g.args) {
                val expected = pairsFromDiagnostics(g.json!!.jsonObject.getValue("data").jsonObject["diagnostics"] as? JsonArray)
                val actual = pairsFromDiagnostics(r.json.getValue("data").jsonObject["diagnostics"] as? JsonArray)
                assertEquals(expected, actual, "${g.id} (pointer, severity); stdout=${r.stdout.take(240)} stderr=${r.stderr.take(240)}")
            }
        }
    }

    // --- success ---

    @Test
    fun `valid document exits 0`() = runTest {
        withWorld {
            write("doc.yml", validYaml)
            val r = run("validate", "doc.yml")
            assertEquals(0, r.exitCode, r.stderr)
            assertTrue("is valid!" in r.stdout, r.stdout)
            val j = run("validate", "doc.yml", "--json")
            assertEquals(0, j.exitCode, j.stderr)
            assertEquals("success", j.json.getValue("status").jsonPrimitive.content)
            assertEquals("The AsyncAPI document is valid.", j.json.getValue("message").jsonPrimitive.content)
            val d = j.data()
            assertEquals(listOf("source", "valid", "score", "failSeverity", "diagnostics", "summary", "output", "warnings"), d.keys.toList())
            assertEquals(JsonPrimitive(true), d["valid"])
            assertEquals(JsonPrimitive(0), d["score"])
            assertEquals("error", d.getValue("failSeverity").jsonPrimitive.content)
            assertEquals(JsonNull, d["output"])
            assertEquals(listOf("errors", "warnings", "info", "hints"), d.getValue("summary").jsonObject.keys.toList())
        }
    }

    @Test
    fun `--no-log-diagnostics prints nothing on success`() = runTest {
        withWorld {
            write("doc.yml", validYaml)
            val r = run("validate", "doc.yml", "--no-log-diagnostics")
            assertEquals(0, r.exitCode, r.stderr)
            assertEquals("", r.stdout)
            assertEquals("", r.stderr)
        }
    }

    @Test
    fun `validate reads stdin and URLs`() = runTest {
        withWorld {
            env.stdin = validYaml
            val s = run("validate", "-", "--json")
            assertEquals(0, s.exitCode, s.stderr)
            assertEquals("stdin", s.data().getValue("source").jsonObject.getValue("kind").jsonPrimitive.content)
            http.responses["https://example.com/doc.yml"] = validYaml
            val u = run("validate", "https://example.com/doc.yml", "--json")
            assertEquals(0, u.exitCode, u.stderr)
            assertEquals("url", u.data().getValue("source").jsonObject.getValue("kind").jsonPrimitive.content)
        }
    }

    @Test
    fun `validate without input uses asyncapi file in cwd`() = runTest {
        withWorld {
            write("asyncapi.yaml", validYaml)
            val r = run("validate", "--json")
            assertEquals(0, r.exitCode, r.stderr)
            assertEquals("auto-detected", r.data().getValue("source").jsonObject.getValue("kind").jsonPrimitive.content)
        }
    }

    // --- failures / exit codes ---

    @Test
    fun `schema errors exit 11 SCHEMA_VALIDATION_FAILED`() = runTest {
        withWorld {
            write("bad.yml", invalidYaml)
            val r = run("validate", "bad.yml")
            assertEquals(11, r.exitCode, r.stderr)
            assertTrue("governance issues" in r.stderr, r.stderr)
            assertTrue(r.stderr.endsWith("ApplicationError: The AsyncAPI document failed validation.\n"), r.stderr)
            val j = run("validate", "bad.yml", "--json")
            assertEquals(11, j.exitCode)
            assertEquals("SCHEMA_VALIDATION_FAILED", j.errorCode())
            assertEquals(JsonPrimitive(false), j.data()["valid"])
            assertEquals("", j.stderr)
            val codes = j.data().getValue("diagnostics").jsonArray.map { it.jsonObject.getValue("code").jsonPrimitive.content }
            assertTrue(codes.any { it == "asyncapi-document-resolved" }, codes.toString())
        }
    }

    @Test
    fun `missing file exits 30`() = runTest {
        withWorld {
            write("asyncapi.yaml", validYaml)
            val r = run("validate", "./missing.yml")
            assertEquals(30, r.exitCode)
            assertEquals("error loading AsyncAPI document from file: ./missing.yml file does not exist.\n", r.stderr)
            assertEquals("SPEC_FILE_NOT_FOUND", run("validate", "./missing.yml", "--json").errorCode())
        }
    }

    @Test
    fun `invalid YAML exits 10 DOCUMENT_PARSE_FAILED`() = runTest {
        withWorld {
            write("bad.yml", ":\n  - [")
            val r = run("validate", "bad.yml", "--json")
            assertEquals(10, r.exitCode, r.stdout)
            assertEquals("DOCUMENT_PARSE_FAILED", r.errorCode())
        }
    }

    @Test
    fun `missing asyncapi version exits 10 ASYNCAPI_DOCUMENT_INVALID`() = runTest {
        withWorld {
            write("doc.yml", "info:\n  title: T\n  version: 1.0.0\n")
            val r = run("validate", "doc.yml", "--json")
            assertEquals(10, r.exitCode, r.stdout)
            assertEquals("ASYNCAPI_DOCUMENT_INVALID", r.errorCode())
        }
    }

    @Test
    fun `unresolved ref exits 12 REFERENCE_RESOLUTION_FAILED`() = runTest {
        withWorld {
            write(
                "doc.yml",
                """
                asyncapi: 3.0.0
                info:
                  title: T
                  version: 1.0.0
                channels:
                  c:
                    address: c
                    messages:
                      m:
                        ${'$'}ref: './missing.yml#/components/messages/M'
                operations:
                  o:
                    action: receive
                    channel:
                      ${'$'}ref: '#/channels/c'
                """.trimIndent() + "\n",
            )
            val r = run("validate", "doc.yml", "--json")
            assertEquals(12, r.exitCode, r.stdout)
            assertEquals("REFERENCE_RESOLUTION_FAILED", r.errorCode())
            val diags = r.data().getValue("diagnostics").jsonArray.map { it.jsonObject }
            assertTrue(diags.any { it.getValue("code").jsonPrimitive.content == "invalid-ref" && it.getValue("severity").jsonPrimitive.content == "error" }, diags.toString())
        }
    }

    @Test
    fun `--fail-severity warn fails on warnings`() = runTest {
        withWorld {
            write(
                "doc.yml",
                """
                asyncapi: 3.0.0
                info:
                  title: T
                  version: 1.0.0
                channels:
                  c:
                    address: c
                    messages:
                      m:
                        payload:
                          schemaFormat: application/vnd.madeup
                          schema:
                            type: object
                operations:
                  o:
                    action: receive
                    channel:
                      ${'$'}ref: '#/channels/c'
                """.trimIndent() + "\n",
            )
            val ok = run("validate", "doc.yml", "--json")
            assertEquals(0, ok.exitCode, ok.stdout)
            val codes = ok.data().getValue("diagnostics").jsonArray.map { it.jsonObject.getValue("code").jsonPrimitive.content }
            assertTrue(codes.any { it == "SCHEMA_FORMAT_UNSUPPORTED" }, codes.toString())
            val w = run("validate", "doc.yml", "--fail-severity", "warn", "--json")
            assertEquals(11, w.exitCode, w.stdout)
            assertEquals("GOVERNANCE_VALIDATION_FAILED", w.errorCode())
        }
    }

    @Test
    fun `unknown context and no current context use upstream codes`() = runTest {
        withWorld {
            val none = run("validate")
            assertEquals(30, none.exitCode, none.stderr)
            fs.writeText(fs.resolve(home, ".asyncapi-cli"), """{"store":{"prod":"doc.yml"}}""")
            val unknown = run("validate", "nope")
            assertEquals(55, unknown.exitCode, unknown.stderr)
            assertEquals("CONTEXT_NOT_FOUND", run("validate", "nope", "--json").errorCode())
        }
    }

    @Test
    fun `score follows upstream weights and is null without a document`() = runTest {
        withWorld {
            write("full.yml", """
                asyncapi: 3.0.0
                info:
                  title: T
                  version: 1.0.0
                  description: d
                  license:
                    name: MIT
                servers:
                  s:
                    host: localhost
                    protocol: kafka
                channels:
                  c:
                    address: c
            """.trimIndent() + "\n")
            val r = run("validate", "full.yml", "--score")
            assertEquals(0, r.exitCode, r.stderr)
            assertTrue("The score of the asyncapi document is 100\n" in r.stdout, r.stdout)
            assertEquals(JsonPrimitive(100), run("validate", "full.yml", "--json").data()["score"])
            write("doc.yml", invalidYaml)
            val invalid = run("validate", "doc.yml", "--score", "--json")
            assertEquals(JsonNull, invalid.json.getValue("data").jsonObject["score"]) // QUIRK Q327 (fixed): upstream 60
        }
    }

    // --- flags ---

    @Test
    fun `rejected flags exit 51`() = runTest {
        withWorld {
            write("doc.yml", validYaml)
            for (args in listOf(
                listOf("validate", "doc.yml", "--watch"),
                listOf("validate", "doc.yml", "--suppressAllWarnings"),
                listOf("validate", "doc.yml", "--suppressWarnings", "asyncapi-id"),
            )) {
                val r = run(*args.toTypedArray())
                assertEquals(51, r.exitCode, "$args ${r.stderr}")
                assertEquals("CLI_FLAG_INVALID", run(*args.toTypedArray(), "--json").errorCode())
            }
            assertEquals(51, run("validate", "doc.yml", "--diagnostics-format", "text").exitCode)
            assertEquals(51, run("validate", "doc.yml", "--fail-severity", "fatal").exitCode)
        }
    }

    @Test
    fun `--save-output stylish and json`() = runTest {
        withWorld {
            write("doc.yml", invalidYaml)
            val s = run("validate", "doc.yml", "-s", "out.txt")
            assertEquals(11, s.exitCode, s.stderr)
            assertTrue("Diagnostics saved to out.txt" in s.stdout, s.stdout)
            assertTrue(read(path("work/out.txt")).isNotEmpty())
            val j = run("validate", "doc.yml", "--diagnostics-format", "json", "-s", "out.json", "--json")
            assertEquals(11, j.exitCode)
            val out = j.data().getValue("output").jsonObject
            assertEquals(listOf("path", "format", "overwritten"), out.keys.toList())
            assertEquals("json", out.getValue("format").jsonPrimitive.content)
            val saved = read(path("work/out.json"))
            assertTrue(saved.trimStart().startsWith("["), saved.take(40))
        }
    }

    @Test
    fun `--save-output extension must match format`() = runTest {
        withWorld {
            write("doc.yml", validYaml)
            val r = run("validate", "doc.yml", "-s", "out.json")
            assertEquals(15, r.exitCode, r.stderr)
            assertEquals("DIAGNOSTICS_EXTENSION_MISMATCH", run("validate", "doc.yml", "-s", "out.json", "--json").errorCode())
            // QUIRK Q325 (fixed): extension compared case-insensitively
            assertEquals(0, run("validate", "doc.yml", "-s", "OUT.TXT").exitCode, run("validate", "doc.yml", "-s", "OUT.TXT").stderr)
        }
    }

    @Test
    fun `--save-output works with --no-log-diagnostics`() = runTest {
        withWorld {
            write("doc.yml", invalidYaml)
            val r = run("validate", "doc.yml", "--no-log-diagnostics", "-s", "out.txt")
            assertEquals(11, r.exitCode, r.stderr)
            assertEquals("", r.stdout)
            assertTrue(read(path("work/out.txt")).isNotEmpty())
        }
    }

    @Test
    fun `--diagnostics-format json prints json diagnostics`() = runTest {
        withWorld {
            write("doc.yml", invalidYaml)
            val r = run("validate", "doc.yml", "--diagnostics-format", "json")
            assertEquals(11, r.exitCode)
            assertTrue(r.stdout.contains("\"code\""), r.stdout)
            assertTrue(r.stdout.contains("asyncapi-document-resolved"), r.stdout)
        }
    }

    @Test
    fun `proxy flags are accepted`() = runTest {
        withWorld {
            write("doc.yml", validYaml)
            val r = run("validate", "doc.yml", "--proxyHost", "localhost", "--proxyPort", "8080", "--json")
            assertEquals(0, r.exitCode, r.stderr)
            assertEquals(42, run("validate", "doc.yml", "--proxyHost", "localhost").exitCode)
        }
    }

    // --- golden helpers ---

    private fun pairsFromDiagnostics(array: JsonArray?): Set<String> {
        if (array == null) return emptySet()
        return array.map { it.jsonObject }.filter { it["code"]?.jsonPrimitive?.contentOrNull in STRUCTURAL_CODES }
            .mapTo(linkedSetOf()) { row ->
                val path = (row["path"] as? JsonArray)?.map { it.jsonPrimitive.content }.orEmpty()
                val pointer = pathToPointer(path)
                val severity = row["severity"]?.jsonPrimitive?.contentOrNull ?: "error"
                "$pointer|$severity"
            }
    }
}
