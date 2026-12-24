package com.asyncapi.kmp.cli.commands

import com.asyncapi.kmp.cli.testing.CliGolden
import com.asyncapi.kmp.cli.testing.CliResult
import com.asyncapi.kmp.cli.testing.TestPaths
import com.asyncapi.kmp.cli.testing.TestWorld
import com.asyncapi.kmp.cli.testing.assertSameDocument
import com.asyncapi.kmp.cli.testing.readTextFile
import com.asyncapi.kmp.cli.testing.withWorld
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** `format` and `pretty` (C.007): testing/oracle/cli goldens (D31: documents equal as value, key order included) + own cases. */
class FormatCommandsTest {
    private val streetlights = readTextFile("${TestPaths.REPO}/testing/oracle/inputs/asyncapi/streetlights-mqtt.yml")
    private val simpleYaml = "asyncapi: 3.0.0\ninfo:\n  title: T\n  version: 1.0.0\nchannels: {}\n"
    private val simpleJson = "{\"asyncapi\":\"3.0.0\",\"info\":{\"title\":\"T\",\"version\":\"1.0.0\"},\"channels\":{}}"

    private fun CliResult.data(): JsonObject = json.getValue("data").jsonObject
    private fun CliResult.errorCode() = json.getValue("errors").jsonArray.single().jsonObject.getValue("code").jsonPrimitive.content

    // --- oracle goldens ---

    @Test
    fun `format goldens`() = runTest { runGoldens("format") }

    @Test
    fun `pretty goldens`() = runTest { runGoldens("pretty") }

    private suspend fun runGoldens(group: String) {
        val goldens = CliGolden.all(group)
        assertTrue(goldens.isNotEmpty(), "no $group goldens")
        for (g in goldens) withWorld {
            g.setUp(this)
            val r = g.run(this)
            g.assertExit(r)
            assertEquals(g.stdout, r.stdout, "${g.id} stdout")
            assertEquals(g.stderr, r.stderr, "${g.id} stderr")
            g.assertFiles(this) { path, expected, actual -> assertSameDocument(expected, actual, "${g.id}: $path") }
        }
    }

    // --- format ---

    @Test
    fun `format json to yaml with -o forces the target extension`() = runTest {
        withWorld {
            write("doc.json", simpleJson)
            val r = run("format", "doc.json", "-f", "yaml", "-o", "out.json")
            assertEquals(0, r.exitCode, r.stderr)
            assertEquals("succesfully formatted to yaml at out.yaml ✅\n", r.stdout)
            assertSameDocument(simpleYaml, read(path("work/out.yaml")))
            val y = run("format", "doc.json", "-f", "yml", "-o", "again.YAML")
            assertEquals("succesfully formatted to yml at again.yml ✅\n", y.stdout)
            assertSameDocument(simpleYaml, read(path("work/again.yml")))
        }
    }

    @Test
    fun `format prints to stdout without -o`() = runTest {
        withWorld {
            write("doc.yml", simpleYaml)
            val r = run("format", "doc.yml")
            assertEquals(0, r.exitCode, r.stderr)
            assertTrue(r.stdout.endsWith("\nsuccesfully logged after formatting to json ✅\n"), r.stdout)
            assertSameDocument(simpleJson, r.stdout.substringBefore("\nsuccesfully"))
            assertTrue(r.stdout.startsWith("{\n  \"asyncapi\": \"3.0.0\",\n  \"info\": {\n"), r.stdout)
        }
    }

    @Test
    fun `format --json envelope`() = runTest {
        withWorld {
            write("doc.yml", simpleYaml)
            val r = run("format", "doc.yml", "--json")
            assertEquals(0, r.exitCode, r.stderr)
            assertEquals("success", r.json.getValue("status").jsonPrimitive.content)
            val d = r.data()
            assertEquals(listOf("source", "sourceFormat", "targetFormat", "document", "output", "warnings"), d.keys.toList())
            assertEquals("yaml", d.getValue("sourceFormat").jsonPrimitive.content)
            assertEquals("json", d.getValue("targetFormat").jsonPrimitive.content)
            assertEquals(JsonNull, d["output"])
            assertEquals(listOf("asyncapi", "info", "channels"), d.getValue("document").jsonObject.keys.toList())
            val source = d.getValue("source").jsonObject
            assertEquals(listOf("input", "kind", "resolved"), source.keys.toList())
            assertEquals("file", source.getValue("kind").jsonPrimitive.content)
            assertEquals(fs.resolve(cwd, "doc.yml"), source.getValue("resolved").jsonPrimitive.content)

            val o = run("format", "doc.yml", "-o", "x.json", "--json")
            val out = o.data().getValue("output").jsonObject
            assertEquals(listOf("path", "format", "overwritten"), out.keys.toList())
            assertEquals(JsonPrimitive(false), out["overwritten"])
            assertEquals(JsonNull, o.data()["document"])
            assertEquals(JsonPrimitive(true), run("format", "doc.yml", "-o", "x", "--json").data().getValue("output").jsonObject["overwritten"])
        }
    }

    @Test
    fun `format reads stdin and URLs`() = runTest {
        withWorld {
            env.stdin = simpleJson
            val s = run("format", "-", "-f", "yaml", "--json")
            assertEquals(0, s.exitCode, s.stderr)
            assertEquals("stdin", s.data().getValue("source").jsonObject.getValue("kind").jsonPrimitive.content)
            http.responses["https://example.com/doc.yml"] = simpleYaml
            val u = run("format", "https://example.com/doc.yml", "--json")
            assertEquals(0, u.exitCode, u.stderr)
            assertEquals("url", u.data().getValue("source").jsonObject.getValue("kind").jsonPrimitive.content)
        }
    }

    @Test
    fun `format document already in the target format exits 13`() = runTest {
        withWorld {
            write("doc.json", simpleJson)
            write("doc.yml", simpleYaml)
            for ((args, text) in listOf(
                listOf("format", "doc.json", "-f", "json") to "Your document is already a JSON",
                listOf("format", "doc.json") to "Your document is already a JSON",
                listOf("format", "doc.yml", "-f", "yaml") to "Your document is already a YAML",
                listOf("format", "doc.yml", "-f", "yml") to "Your document is already a YAML",
            )) {
                val r = run(*args.toTypedArray())
                assertEquals(13, r.exitCode, "$args ${r.stderr}")
                assertEquals("ApplicationError: $text\n", r.stderr)
                val j = run(*args.toTypedArray(), "--json")
                assertEquals("DOCUMENT_ALREADY_IN_TARGET_FORMAT", j.errorCode())
            }
        }
    }

    @Test
    fun `format failures use upstream exit codes`() = runTest {
        withWorld {
            write("bad.json", "{\"a\": 1,}")
            write("bad.yml", "a: [1\nb: {")
            assertEquals(13, run("format", "bad.json").exitCode)
            assertEquals("DOCUMENT_FORMAT_UNSUPPORTED", run("format", "bad.yml", "--json").errorCode())
            val missing = run("format", "nope.yml")
            assertEquals(30, missing.exitCode)
            assertEquals("SPEC_FILE_NOT_FOUND", run("format", "nope.yml", "--json").errorCode())
            assertEquals(51, run("format", "bad.json", "-f", "xml").exitCode)
            write("doc.yml", simpleYaml)
            val noDir = run("format", "doc.yml", "-o", "missing-dir/out")
            assertEquals(30, noDir.exitCode, noDir.stderr)
            // no input and nothing to auto-detect
            assertEquals(30, run("format").exitCode)
        }
    }

    @Test
    fun `format without input uses asyncapi file in cwd`() = runTest {
        withWorld {
            write("asyncapi.yaml", simpleYaml)
            val r = run("format", "--json")
            assertEquals(0, r.exitCode, r.stderr)
            assertEquals("auto-detected", r.data().getValue("source").jsonObject.getValue("kind").jsonPrimitive.content)
        }
    }

    // --- pretty ---

    @Test
    fun `pretty in place beautifies yaml and json`() = runTest {
        withWorld {
            write("doc.yml", "asyncapi:   3.0.0\ninfo: {title: T, version: '1.0.0'}\nchannels: {}\n")
            val r = run("pretty", "doc.yml")
            assertEquals(0, r.exitCode, r.stderr)
            assertEquals("Asyncapi document doc.yml has been beautified in-place.\n", r.stdout)
            assertSameDocument(simpleYaml, read(path("work/doc.yml")))
            assertTrue("info:\n  title: T\n" in read(path("work/doc.yml")))

            write("doc.json", simpleJson)
            val j = run("pretty", "doc.json", "--json")
            assertEquals(0, j.exitCode, j.stderr)
            assertEquals("json", j.data().getValue("format").jsonPrimitive.content)
            assertEquals(JsonPrimitive(true), j.data().getValue("output").jsonObject["overwritten"])
            assertEquals(listOf("source", "format", "output", "warnings"), j.data().keys.toList())
            assertEquals("{\n  \"asyncapi\": \"3.0.0\",\n  \"info\": {\n    \"title\": \"T\",\n    \"version\": \"1.0.0\"\n  },\n  \"channels\": {}\n}", read(path("work/doc.json")))
        }
    }

    @Test
    fun `pretty -o writes a new file and leaves the input`() = runTest {
        withWorld {
            write("doc.yml", streetlights)
            val r = run("pretty", "doc.yml", "-o", "new.yml", "--json")
            assertEquals(0, r.exitCode, r.stderr)
            assertEquals(JsonPrimitive(false), r.data().getValue("output").jsonObject["overwritten"])
            assertEquals(streetlights, read(path("work/doc.yml")))
            assertSameDocument(streetlights, read(path("work/new.yml")))
        }
    }

    @Test
    fun `pretty failures use upstream exit codes`() = runTest {
        withWorld {
            write("bad.json", "{\"a\": 1,}")
            val r = run("pretty", "bad.json")
            assertEquals(13, r.exitCode, r.stderr)
            assertEquals("Error: Error formatting file: Error: Unsupported file format\n", r.stderr)
            assertEquals("DOCUMENT_FORMAT_UNSUPPORTED", run("pretty", "bad.json", "--json").errorCode())
            assertEquals(30, run("pretty", "nope.yml").exitCode)
            // `<spec-file>` is required (upstream required: true)
            assertEquals(50, run("pretty").exitCode)
        }
    }

    @Test
    fun `pretty QUIRK Q310 in place needs a file input`() = runTest {
        withWorld {
            http.responses["https://example.com/doc.yml"] = simpleYaml
            val u = run("pretty", "https://example.com/doc.yml", "--json")
            assertEquals(50, u.exitCode, u.stdout)
            assertEquals("CLI_INPUT_REQUIRED", u.errorCode())
            val ok = run("pretty", "https://example.com/doc.yml", "-o", "local.yml")
            assertEquals(0, ok.exitCode, ok.stderr)
            assertSameDocument(simpleYaml, read(path("work/local.yml")))
            env.stdin = simpleJson
            assertEquals(50, run("pretty", "-").exitCode)
            assertEquals(0, run("pretty", "-", "-o", "from-stdin.json").exitCode)
        }
    }
}
