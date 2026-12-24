package com.asyncapi.kmp.cli.commands

import com.asyncapi.kmp.cli.testing.CliGolden
import com.asyncapi.kmp.cli.testing.CliResult
import com.asyncapi.kmp.cli.testing.TestPaths
import com.asyncapi.kmp.cli.testing.assertSameDocument
import com.asyncapi.kmp.cli.testing.readTextFile
import com.asyncapi.kmp.cli.testing.withWorld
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
import kotlin.test.assertTrue

/** `optimize` (C.016): testing/oracle/cli goldens (D31: document equal as value, key order) + own cases. */
class OptimizeCommandTest {
    private val unoptimized = readTextFile("${TestPaths.REPO}/testing/oracle/cli/fixtures/optimize/unoptimizedSpec.yml")
    private val simpleYaml = "asyncapi: 3.0.0\ninfo:\n  title: T\n  version: 1.0.0\nchannels: {}\n"

    private fun CliResult.data(): JsonObject = json.getValue("data").jsonObject
    private fun CliResult.errorCode() = json.getValue("errors").jsonArray.single().jsonObject.getValue("code").jsonPrimitive.content

    @Test
    fun `optimize goldens`() = runTest {
        val goldens = CliGolden.all("optimize")
        assertTrue(goldens.isNotEmpty(), "no optimize goldens")
        for (g in goldens) withWorld {
            g.setUp(this)
            val r = g.run(this)
            g.assertExit(r)
            if (g.args.contains("--json")) {
                val expected = g.json!!.jsonObject.getValue("data").jsonObject.getValue("document")
                val actual = r.json.getValue("data").jsonObject.getValue("document")
                assertSameDocument(expected.toString(), actual.toString(), "${g.id} document")
            } else {
                assertSameDocument(optimizeDocument(g.stdout), optimizeDocument(r.stdout), "${g.id} document")
            }
        }
    }

    @Test
    fun `already optimized exits 0`() = runTest {
        withWorld {
            write("doc.yml", simpleYaml)
            val r = run("optimize", "doc.yml", "--no-tty")
            assertEquals(0, r.exitCode, r.stderr)
            assertTrue("already optimized" in r.stdout, r.stdout)
            val j = run("optimize", "doc.yml", "--no-tty", "--json")
            assertEquals(0, j.exitCode, j.stderr)
            assertEquals(JsonPrimitive(false), j.data()["optimized"])
            assertEquals(JsonArray(emptyList()), j.data()["applied"])
        }
    }

    @Test
    fun `optimize --json envelope`() = runTest {
        withWorld {
            write("unoptimizedSpec.yml", unoptimized)
            val r = run("optimize", "unoptimizedSpec.yml", "--no-tty", "--json")
            assertEquals(0, r.exitCode, r.stderr)
            assertEquals("success", r.json.getValue("status").jsonPrimitive.content)
            val d = r.data()
            assertEquals(listOf("source", "optimized", "applied", "ignored", "report", "document", "output", "warnings"), d.keys.toList())
            assertEquals(JsonPrimitive(true), d["optimized"])
            assertEquals(JsonNull, d["output"])
            assertTrue(d.getValue("document") is JsonObject)
            val source = d.getValue("source").jsonObject
            assertEquals(listOf("input", "kind", "resolved"), source.keys.toList())
            assertEquals("file", source.getValue("kind").jsonPrimitive.content)
            assertEquals(fs.resolve(cwd, "unoptimizedSpec.yml"), source.getValue("resolved").jsonPrimitive.content)
        }
    }

    @Test
    fun `optimize new-file writes yaml and json`() = runTest {
        withWorld {
            write("unoptimizedSpec.yml", unoptimized)
            val r = run("optimize", "unoptimizedSpec.yml", "--no-tty", "-o", "new-file")
            assertEquals(0, r.exitCode, r.stderr)
            assertTrue("unoptimizedSpec_optimized.yml" in r.stdout, r.stdout)
            assertTrue(read(path("work/unoptimizedSpec_optimized.yml")).contains("asyncapi:"))

            write(
                "unoptimizedSpec.json",
                """{"asyncapi":"2.0.0","info":{"title":"T","version":"1.0.0"},"channels":{},"components":{"messages":{"unused":{"payload":{"type":"object"}}}}}""",
            )
            val j = run("optimize", "unoptimizedSpec.json", "--no-tty", "-o", "new-file", "--json")
            assertEquals(0, j.exitCode, j.stderr)
            val out = j.data().getValue("output").jsonObject
            assertEquals("json", out.getValue("format").jsonPrimitive.content)
            assertEquals(JsonNull, j.data()["document"])
            assertTrue(read(path("work/unoptimizedSpec_optimized.json")).startsWith("{"))
        }
    }

    @Test
    fun `optimize overwrite updates the original`() = runTest {
        withWorld {
            write("doc.yml", unoptimized)
            val r = run("optimize", "doc.yml", "--no-tty", "-o", "overwrite")
            assertEquals(0, r.exitCode, r.stderr)
            assertTrue("has been updated" in r.stdout, r.stdout)
            assertTrue(read(path("work/doc.yml")).contains("components:"))
        }
    }

    @Test
    fun `optimize reads stdin URLs and context names`() = runTest {
        withWorld {
            env.stdin = unoptimized
            val s = run("optimize", "-", "--no-tty", "--json")
            assertEquals(0, s.exitCode, s.stderr)
            assertEquals("stdin", s.data().getValue("source").jsonObject.getValue("kind").jsonPrimitive.content)

            http.responses["https://example.com/doc.yml"] = unoptimized
            val u = run("optimize", "https://example.com/doc.yml", "--no-tty", "--json")
            assertEquals(0, u.exitCode, u.stderr)
            assertEquals("url", u.data().getValue("source").jsonObject.getValue("kind").jsonPrimitive.content)

            write("from-ctx.yml", unoptimized)
            fs.writeText(fs.resolve(home, ".asyncapi-cli"), """{"current":"prod","store":{"prod":"from-ctx.yml"}}""")
            val c = run("optimize", "prod", "--no-tty", "--json")
            assertEquals(0, c.exitCode, c.stderr)
            assertEquals("context", c.data().getValue("source").jsonObject.getValue("kind").jsonPrimitive.content)
        }
    }

    @Test
    fun `optimize QUIRK Q345 selected rules and --ignore`() = runTest {
        withWorld {
            write("doc.yml", unoptimized)
            val onlyRemove = run("optimize", "doc.yml", "--no-tty", "-p", "remove-components", "--json")
            assertEquals(0, onlyRemove.exitCode, onlyRemove.stderr)
            val applied = onlyRemove.data().getValue("applied").jsonArray.map { it.jsonPrimitive.content }
            assertTrue(applied.all { it == "remove-components" }, applied.toString())

            val ignore = run("optimize", "doc.yml", "--no-tty", "--ignore", "schema", "--json")
            assertEquals(0, ignore.exitCode, ignore.stderr)
            assertEquals(listOf("schema"), ignore.data().getValue("ignored").jsonArray.map { it.jsonPrimitive.content })
        }
    }

    @Test
    fun `optimize QUIRK Q343 filename uses the last dot of the file name`() = runTest {
        assertEquals("dir.with.dot/spec_optimized.yml", optimizedFileName("dir.with.dot/spec.yml", "yaml"))
        assertEquals("spec_optimized.yml", optimizedFileName("spec.yml", "yaml"))
        assertEquals("spec_optimized.yaml", optimizedFileName("spec", "yaml"))
        withWorld {
            write("dir.with.dot/spec.yml", unoptimized)
            val r = run("optimize", "dir.with.dot/spec.yml", "--no-tty", "-o", "new-file")
            assertEquals(0, r.exitCode, r.stderr)
            assertTrue("dir.with.dot/spec_optimized.yml" in r.stdout, r.stdout)
            assertTrue(read(path("work/dir.with.dot/spec_optimized.yml")).contains("asyncapi:"))
        }
    }

    @Test
    fun `optimize parse failure is OptimizerParseError`() = runTest {
        withWorld {
            write("bad.yml", "info:\n  title: T\n")
            val r = run("optimize", "bad.yml", "--no-tty")
            assertEquals(10, r.exitCode, r.stderr)
            assertTrue("OptimizerParseError: Parsing failed." in r.stderr, r.stderr)
            val j = run("optimize", "bad.yml", "--no-tty", "--json")
            assertEquals(10, j.exitCode, j.stdout)
            assertEquals("DOCUMENT_PARSE_FAILED", j.errorCode())
        }
    }

    @Test
    fun `optimize missing file exits 30`() = runTest {
        withWorld {
            val r = run("optimize", "nope.yml", "--no-tty")
            assertEquals(30, r.exitCode, r.stderr)
            assertEquals("SPEC_FILE_NOT_FOUND", run("optimize", "nope.yml", "--json").errorCode())
        }
    }

    @Test
    fun `optimize proxy flags are accepted`() = runTest {
        withWorld {
            write("doc.yml", simpleYaml)
            assertEquals(42, run("optimize", "doc.yml", "--proxyHost", "h").exitCode)
            assertEquals(0, run("optimize", "doc.yml", "--no-tty", "--proxyHost", "h", "--proxyPort", "8080").exitCode)
        }
    }
}

private fun optimizeDocument(stdout: String): String {
    val marker = "📄 Here is your optimized AsyncAPI document:"
    val i = stdout.indexOf(marker)
    require(i >= 0) { "no optimize header: ${stdout.take(240)}" }
    return stdout.substring(i + marker.length).trimStart('\n')
}
