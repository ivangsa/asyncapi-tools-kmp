package com.asyncapi.kmp.cli.commands

import com.asyncapi.kmp.engine.absolute
import com.asyncapi.kmp.cli.testing.CliGolden
import com.asyncapi.kmp.cli.testing.CliResult
import com.asyncapi.kmp.cli.testing.assertSameDocument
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

/** `bundle` (C.013): testing/oracle/cli goldens (D31: documents equal as value, key order included) + own cases. */
class BundleCommandTest {
    private val simpleYaml = "asyncapi: 3.0.0\ninfo:\n  title: T\n  version: 1.0.0\nchannels: {}\n"
    private val extraYaml = "asyncapi: 3.0.0\ninfo:\n  title: Extra\n  version: 1.0.0\nchannels:\n  extra:\n    address: extra\n"
    private val v2Yaml = "asyncapi: 2.6.0\ninfo:\n  title: V2\n  version: 1.0.0\nchannels: {}\n"

    private fun CliResult.data(): JsonObject = json.getValue("data").jsonObject
    private fun CliResult.errorCode() = json.getValue("errors").jsonArray.single().jsonObject.getValue("code").jsonPrimitive.content

    @Test
    fun `bundle goldens`() = runTest {
        val goldens = CliGolden.all("bundle")
        assertTrue(goldens.isNotEmpty(), "no bundle goldens")
        for (g in goldens) withWorld {
            g.setUp(this)
            val r = g.run(this)
            g.assertExit(r)
            assertEquals(g.stdout, r.stdout, "${g.id} stdout")
            assertEquals(g.stderr, r.stderr, "${g.id} stderr")
            g.assertFiles(this) { path, expected, actual -> assertSameDocument(expected, actual, "${g.id}: $path") }
        }
    }

    @Test
    fun `bundle writes yaml and json`() = runTest {
        withWorld {
            write("doc.yml", simpleYaml)
            val r = run("bundle", "doc.yml", "-o", "out.yaml")
            assertEquals(0, r.exitCode, r.stderr)
            assertEquals("Check out your shiny new bundled files at out.yaml\n", r.stdout)
            assertSameDocument(simpleYaml, read(path("work/out.yaml")))

            val j = run("bundle", "doc.yml", "--output=out.json")
            assertEquals(0, j.exitCode, j.stderr)
            assertSameDocument(simpleYaml, read(path("work/out.json")))
            assertTrue(read(path("work/out.json")).startsWith("{"), read(path("work/out.json")))
        }
    }

    @Test
    fun `bundle prints to stdout without -o`() = runTest {
        withWorld {
            write("doc.yml", simpleYaml)
            val r = run("bundle", "doc.yml")
            assertEquals(0, r.exitCode, r.stderr)
            assertSameDocument(simpleYaml, r.stdout)
        }
    }

    @Test
    fun `bundle --json envelope`() = runTest {
        withWorld {
            write("doc.yml", simpleYaml)
            val r = run("bundle", "doc.yml", "--json")
            assertEquals(0, r.exitCode, r.stderr)
            assertEquals("success", r.json.getValue("status").jsonPrimitive.content)
            val d = r.data()
            assertEquals(listOf("sources", "document", "format", "output", "warnings"), d.keys.toList())
            assertEquals("yaml", d.getValue("format").jsonPrimitive.content)
            assertEquals(JsonNull, d["output"])
            assertEquals(listOf("asyncapi", "info", "channels"), d.getValue("document").jsonObject.keys.toList())
            val source = d.getValue("sources").jsonArray.single().jsonObject
            assertEquals(listOf("input", "kind", "resolved"), source.keys.toList())
            assertEquals("file", source.getValue("kind").jsonPrimitive.content)
            assertEquals(fs.resolve(cwd, "doc.yml"), source.getValue("resolved").jsonPrimitive.content)

            val o = run("bundle", "doc.yml", "-o", "x.yaml", "--json")
            val out = o.data().getValue("output").jsonObject
            assertEquals(listOf("path", "format", "overwritten"), out.keys.toList())
            assertEquals(JsonPrimitive(false), out["overwritten"])
            assertEquals(JsonNull, o.data()["document"])
            assertEquals(JsonPrimitive(true), run("bundle", "doc.yml", "-o", "x.yaml", "--json").data().getValue("output").jsonObject["overwritten"])
        }
    }

    @Test
    fun `bundle merges extra files and --base wins`() = runTest {
        withWorld {
            write("main.yml", simpleYaml)
            write("extra.yml", extraYaml)
            write("base.yml", "asyncapi: 3.0.0\ninfo:\n  title: Base\n  version: 2.0.0\nchannels: {}\n")
            val r = run("bundle", "main.yml", "extra.yml", "-o", "out.yaml", "--json")
            assertEquals(0, r.exitCode, r.stderr)
            assertEquals(2, r.data().getValue("sources").jsonArray.size)
            val merged = read(path("work/out.yaml"))
            assertTrue("extra:" in merged && "address: extra" in merged, merged)

            val b = run("bundle", "main.yml", "extra.yml", "--base", "base.yml", "-o", "based.yaml")
            assertEquals(0, b.exitCode, b.stderr)
            assertTrue("title: Base" in read(path("work/based.yaml")), read(path("work/based.yaml")))
            assertTrue("version: '2.0.0'" in read(path("work/based.yaml")) || "version: 2.0.0" in read(path("work/based.yaml")))
        }
    }

    @Test
    fun `bundle --xOrigin writes x-origin on inlined refs`() = runTest {
        withWorld {
            write("channels.yaml", "channels:\n  a:\n    address: a\n")
            write("main.yaml", "asyncapi: 3.0.0\ninfo:\n  title: T\n  version: 1.0.0\nchannels:\n  a:\n    \$ref: './channels.yaml#/channels/a'\n")
            val r = run("bundle", "main.yaml", "-x", "-o", "out.yaml")
            assertEquals(0, r.exitCode, r.stderr)
            assertTrue("x-origin:" in read(path("work/out.yaml")), read(path("work/out.yaml")))
        }
    }

    @Test
    fun `bundle --baseDir resolves every path against that directory`() = runTest {
        withWorld {
            write("nested/main.yaml", simpleYaml)
            write("nested/extra.yaml", extraYaml)
            val r = run("bundle", "main.yaml", "extra.yaml", "-d", "nested", "-o", "out.yaml")
            assertEquals(0, r.exitCode, r.stderr)
            assertTrue("address: extra" in read(path("work/out.yaml")), read(path("work/out.yaml")))
        }
    }

    @Test
    fun `bundle reads stdin URLs and context names`() = runTest {
        withWorld {
            env.stdin = simpleYaml
            val s = run("bundle", "-", "--json")
            assertEquals(0, s.exitCode, s.stderr)
            assertEquals("stdin", s.data().getValue("sources").jsonArray.single().jsonObject.getValue("kind").jsonPrimitive.content)
            assertEquals("yaml", s.data().getValue("format").jsonPrimitive.content)

            http.responses["https://example.com/doc.yml"] = simpleYaml
            val u = run("bundle", "https://example.com/doc.yml", "--json")
            assertEquals(0, u.exitCode, u.stderr)
            assertEquals("url", u.data().getValue("sources").jsonArray.single().jsonObject.getValue("kind").jsonPrimitive.content)

            write("from-ctx.yml", simpleYaml)
            fs.writeText(fs.resolve(home, ".asyncapi-cli"), """{"current":"prod","store":{"prod":"from-ctx.yml"}}""")
            val c = run("bundle", "prod", "--json")
            assertEquals(0, c.exitCode, c.stderr)
            assertEquals("context", c.data().getValue("sources").jsonArray.single().jsonObject.getValue("kind").jsonPrimitive.content)
        }
    }

    @Test
    fun `bundle QUIRK Q331 redacts credentials in --json sources`() = runTest {
        withWorld {
            val url = "https://user:pass@example.com/doc.yml?token=secret"
            http.responses[url] = simpleYaml
            val r = run("bundle", url, "--json")
            assertEquals(0, r.exitCode, r.stderr)
            val source = r.data().getValue("sources").jsonArray.single().jsonObject
            assertEquals("url", source.getValue("kind").jsonPrimitive.content)
            val resolved = source.getValue("resolved").jsonPrimitive.content
            assertTrue("user:pass" !in resolved, resolved)
            assertTrue("token=[REDACTED]" in resolved, resolved)
        }
    }

    @Test
    fun `bundle QUIRK Q332 output extension is case-insensitive`() = runTest {
        withWorld {
            write("doc.yml", simpleYaml)
            val r = run("bundle", "doc.yml", "-o", "out.JSON", "--json")
            assertEquals(0, r.exitCode, r.stderr)
            assertEquals("json", r.data().getValue("format").jsonPrimitive.content)
            assertEquals("json", r.data().getValue("output").jsonObject.getValue("format").jsonPrimitive.content)
        }
    }

    @Test
    fun `bundle QUIRK Q333 printFormat is case-insensitive`() = runTest {
        withWorld {
            write("doc.YAML", simpleYaml)
            val r = run("bundle", "doc.YAML", "--json")
            assertEquals(0, r.exitCode, r.stderr)
            assertEquals("yaml", r.data().getValue("format").jsonPrimitive.content)
        }
    }

    @Test
    fun `bundle failures use upstream exit codes`() = runTest {
        withWorld {
            write("doc.yml", simpleYaml)
            assertEquals(50, run("bundle").exitCode)
            assertEquals("CLI_INPUT_REQUIRED", run("bundle", "--json").errorCode())

            val missing = run("bundle", "nope.yml")
            assertEquals(30, missing.exitCode, missing.stderr)
            assertEquals("SPEC_FILE_NOT_FOUND", run("bundle", "nope.yml", "--json").errorCode())

            val extra = run("bundle", "doc.yml", "missing-extra.yml", "--json")
            assertEquals(30, extra.exitCode, extra.stdout)
            assertEquals("SPEC_FILE_NOT_FOUND", extra.errorCode())

            val ext = run("bundle", "doc.yml", "--output=bundle.txt", "--json")
            assertEquals(33, ext.exitCode, ext.stdout)
            assertEquals("FILE_EXTENSION_UNSUPPORTED", ext.errorCode())
            assertEquals(services.absolute("bundle.txt"), ext.data().getValue("path").jsonPrimitive.content)

            write("bad.yml", ":\n  -")
            assertEquals(10, run("bundle", "bad.yml").exitCode)
            assertEquals("DOCUMENT_PARSE_FAILED", run("bundle", "bad.yml", "--json").errorCode())
        }
    }

    @Test
    fun `bundle QUIRK Q338 unresolved ref exits 12`() = runTest {
        withWorld {
            write("main.yaml", "asyncapi: 3.0.0\ninfo:\n  title: T\n  version: 1.0.0\nchannels:\n  a:\n    \$ref: './nope.yaml#/channels/a'\n")
            val r = run("bundle", "main.yaml", "--json")
            assertEquals(12, r.exitCode, r.stdout)
            assertEquals("REFERENCE_RESOLUTION_FAILED", r.errorCode())
        }
    }

    @Test
    fun `bundle version mismatch exits 14`() = runTest {
        withWorld {
            write("v3.yml", simpleYaml)
            write("v2.yml", v2Yaml)
            val r = run("bundle", "v3.yml", "v2.yml", "--json")
            assertEquals(14, r.exitCode, r.stdout)
            assertEquals("DOCUMENT_VERSION_UNSUPPORTED", r.errorCode())
        }
    }

    @Test
    fun `bundle proxy flags are accepted`() = runTest {
        withWorld {
            write("doc.yml", simpleYaml)
            assertEquals(42, run("bundle", "doc.yml", "--proxyHost", "h").exitCode)
            assertEquals(0, run("bundle", "doc.yml", "--proxyHost", "h", "--proxyPort", "8080").exitCode)
        }
    }
}
