package com.asyncapi.kmp.cli.commands

import com.asyncapi.kmp.cli.testing.CliGolden
import com.asyncapi.kmp.cli.testing.CliResult
import com.asyncapi.kmp.cli.testing.TestPaths
import com.asyncapi.kmp.cli.testing.readTextFile
import com.asyncapi.kmp.cli.testing.withWorld
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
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

/** `diff` (C.016): oracle/cli goldens (D31: change list + exit code) + own cases. */
class DiffCommandTest {
    private val v3 = readTextFile("${TestPaths.REPO}/oracle/cli/fixtures/diff/specification-v3.yml")
    private val v3diff = readTextFile("${TestPaths.REPO}/oracle/cli/fixtures/diff/specification-v3-diff.yml")
    private val simpleV3 = "asyncapi: 3.0.0\ninfo:\n  title: T\n  version: 1.0.0\nchannels: {}\n"
    private val simpleV2 = "asyncapi: 2.6.0\ninfo:\n  title: V2\n  version: 1.0.0\nchannels: {}\n"

    private fun CliResult.data(): JsonObject = json.getValue("data").jsonObject
    private fun CliResult.errorCode() = json.getValue("errors").jsonArray.single().jsonObject.getValue("code").jsonPrimitive.content

    @Test
    fun `diff goldens`() = runTest {
        val goldens = CliGolden.all("diff")
        assertTrue(goldens.isNotEmpty(), "no diff goldens")
        for (g in goldens) withWorld {
            g.setUp(this)
            val r = g.run(this)
            g.assertExit(r)
            assertEquals(changeList(g.stdout), changeList(r.stdout), "${g.id} changes")
            if (g.exitCode == 17) {
                assertEquals("DiffBreakingChangeError: Breaking changes detected\n", r.stderr)
            } else {
                assertEquals(g.stderr, r.stderr, "${g.id} stderr")
            }
        }
    }

    @Test
    fun `identical documents exit 0 with empty changes`() = runTest {
        withWorld {
            write("a.yml", simpleV3)
            write("b.yml", simpleV3)
            val r = run("diff", "a.yml", "b.yml", "--format=json")
            assertEquals(0, r.exitCode, r.stderr)
            assertEquals(JsonArray(emptyList()), changeList(r.stdout))
        }
    }

    @Test
    fun `breaking changes exit 17`() = runTest {
        withWorld {
            write("old.yml", v3)
            write("new.yml", v3diff)
            val r = run("diff", "old.yml", "new.yml", "--format=json")
            assertEquals(17, r.exitCode, r.stderr)
            assertEquals("DiffBreakingChangeError: Breaking changes detected\n", r.stderr)
            assertTrue(changeList(r.stdout).isNotEmpty())
        }
    }

    @Test
    fun `diff --no-error exits 0 on breaking changes`() = runTest {
        withWorld {
            write("old.yml", v3)
            write("new.yml", v3diff)
            val r = run("diff", "old.yml", "new.yml", "--format=json", "--no-error")
            assertEquals(0, r.exitCode, r.stderr)
            assertTrue(changeList(r.stdout).isNotEmpty())
        }
    }

    @Test
    fun `diff --json envelope keeps the change list on breaking Q341`() = runTest {
        withWorld {
            write("old.yml", v3)
            write("new.yml", v3diff)
            val r = run("diff", "old.yml", "new.yml", "--format=json", "--json")
            assertEquals(17, r.exitCode, r.stdout)
            assertEquals("BREAKING_CHANGES_DETECTED", r.errorCode())
            assertEquals("", r.stderr)
            val d = r.data()
            assertEquals(listOf("old", "new", "type", "format", "changes", "counts", "output", "warnings"), d.keys.toList())
            val changes = d.getValue("changes").jsonObject.getValue("changes").jsonArray
            assertTrue(changes.isNotEmpty(), changes.toString())
            assertTrue(changes.any { it.jsonObject.getValue("type").jsonPrimitive.content == "breaking" })

            val warn = run("diff", "old.yml", "new.yml", "--format=json", "--no-error", "--json")
            assertEquals(0, warn.exitCode, warn.stderr)
            assertEquals("warning", warn.json.getValue("status").jsonPrimitive.content)
            assertTrue(warn.data().getValue("warnings").jsonArray.any {
                it.jsonObject.getValue("code").jsonPrimitive.content == "BREAKING_CHANGES_DETECTED"
            })
        }
    }

    @Test
    fun `diff QUIRK Q340 version mismatch is DiffVersionMismatchError`() = runTest {
        withWorld {
            write("v3.yml", simpleV3)
            write("v2.yml", simpleV2)
            val r = run("diff", "v3.yml", "v2.yml")
            assertEquals(14, r.exitCode, r.stderr)
            assertTrue("DiffVersionMismatchError:" in r.stderr, r.stderr)
            val j = run("diff", "v3.yml", "v2.yml", "--json")
            assertEquals(14, j.exitCode)
            assertEquals("DIFF_VERSION_MISMATCH", j.errorCode())
        }
    }

    @Test
    fun `diff --watch is rejected`() = runTest {
        withWorld {
            write("a.yml", simpleV3)
            write("b.yml", simpleV3)
            val r = run("diff", "a.yml", "b.yml", "--watch")
            assertEquals(51, r.exitCode, r.stderr)
            assertEquals("CLI_FLAG_INVALID", run("diff", "a.yml", "b.yml", "--watch", "--json").errorCode())
        }
    }

    @Test
    fun `diff QUIRK Q344 markdownSubtype warning goes to stderr`() = runTest {
        withWorld {
            write("old.yml", v3)
            write("new.yml", v3diff)
            val r = run("diff", "old.yml", "new.yml", "--format=json", "--markdownSubtype=yaml", "--no-error")
            assertEquals(0, r.exitCode, r.stderr)
            assertTrue("markdownSubtype" in r.stderr, r.stderr)
            assertEquals(changeList(r.stdout).size, changeList(run("diff", "old.yml", "new.yml", "--format=json", "--no-error").stdout).size)
        }
    }

    @Test
    fun `diff overrides missing and invalid JSON`() = runTest {
        withWorld {
            write("a.yml", simpleV3)
            write("b.yml", simpleV3)
            val missing = run("diff", "a.yml", "b.yml", "--overrides", "nope.json")
            assertEquals(30, missing.exitCode, missing.stderr)
            assertEquals("DiffOverrideFileError: Override file not found\n", missing.stderr)
            assertEquals("OVERRIDE_FILE_NOT_FOUND", run("diff", "a.yml", "b.yml", "--overrides", "nope.json", "--json").errorCode())

            write("bad.json", "{")
            val invalid = run("diff", "a.yml", "b.yml", "--overrides", "bad.json")
            assertEquals(16, invalid.exitCode, invalid.stderr)
            assertEquals("DiffOverrideJSONError: Provided override file is not a valid JSON file\n", invalid.stderr)

            write("array.json", "[]")
            val array = run("diff", "a.yml", "b.yml", "--overrides", "array.json", "--json")
            assertEquals(16, array.exitCode, array.stdout)
            assertEquals("DIFF_OVERRIDE_INVALID", array.errorCode())
        }
    }

    @Test
    fun `diff --type filters the change list`() = runTest {
        withWorld {
            write("old.yml", v3)
            write("new.yml", v3diff)
            val breaking = run("diff", "old.yml", "new.yml", "--format=json", "--type=breaking", "--no-error")
            assertEquals(0, breaking.exitCode, breaking.stderr)
            val list = Json.parseToJsonElement(breaking.stdout).jsonArray
            assertTrue(list.isNotEmpty())
            assertTrue(list.all { it.jsonObject.getValue("type").jsonPrimitive.content == "breaking" })
        }
    }

    @Test
    fun `diff --save-output writes the diff`() = runTest {
        withWorld {
            write("a.yml", simpleV3)
            write("b.yml", simpleV3)
            val r = run("diff", "a.yml", "b.yml", "--format=json", "-s", "out.json")
            assertEquals(0, r.exitCode, r.stderr)
            assertTrue("Output successfully written to: out.json" in r.stdout, r.stdout)
            assertEquals(Json.parseToJsonElement("""{"changes":[]}"""), Json.parseToJsonElement(read(path("work/out.json"))))
            val j = run("diff", "a.yml", "b.yml", "--format=json", "-s", "out.json", "--json")
            val out = j.data().getValue("output").jsonObject
            assertEquals(listOf("path", "format", "overwritten"), out.keys.toList())
            assertEquals(JsonPrimitive(true), out["overwritten"])
            assertEquals(JsonNull, j.data()["changes"])
        }
    }

    @Test
    fun `diff QUIRK Q342 parse failure is not invalid-file`() = runTest {
        withWorld {
            write("bad.yml", ":\n  - [")
            write("ok.yml", simpleV3)
            val r = run("diff", "bad.yml", "ok.yml", "--json")
            assertEquals(10, r.exitCode, r.stdout)
            assertEquals("DOCUMENT_PARSE_FAILED", r.errorCode())
            assertTrue("no file or context with name" !in r.json.getValue("message").jsonPrimitive.content)
        }
    }

    @Test
    fun `diff missing file exits 30`() = runTest {
        withWorld {
            write("a.yml", simpleV3)
            val r = run("diff", "a.yml", "nope.yml")
            assertEquals(30, r.exitCode, r.stderr)
            assertEquals("SPEC_FILE_NOT_FOUND", run("diff", "a.yml", "nope.yml", "--json").errorCode())
        }
    }

    @Test
    fun `diff missing argument exits 50`() = runTest {
        withWorld {
            write("a.yml", simpleV3)
            assertEquals(50, run("diff", "a.yml").exitCode)
            assertEquals("CLI_ARGUMENT_REQUIRED", run("diff", "a.yml", "--json").errorCode())
        }
    }

    @Test
    fun `diff proxy flags are accepted`() = runTest {
        withWorld {
            write("a.yml", simpleV3)
            write("b.yml", simpleV3)
            assertEquals(42, run("diff", "a.yml", "b.yml", "--proxyHost", "h").exitCode)
            assertEquals(0, run("diff", "a.yml", "b.yml", "--proxyHost", "h", "--proxyPort", "8080").exitCode)
        }
    }
}

private fun changeList(stdout: String): JsonArray {
    val element = Json.parseToJsonElement(stdout.trim())
    return when (element) {
        is JsonObject -> element.getValue("changes").jsonArray
        is JsonArray -> element
        else -> error("not a change list: ${stdout.take(120)}")
    }
}
