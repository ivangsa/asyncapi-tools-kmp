package com.asyncapi.kmp.cli.commands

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

/** `new file` (C.008): own tests, no goldens (D31). */
class NewFileTest {
    private fun CliResult.data(): JsonObject = json.getValue("data").jsonObject
    private fun CliResult.errorCode() = json.getValue("errors").jsonArray.single().jsonObject.getValue("code").jsonPrimitive.content
    private val yamlExample = NewFileExamples.all.getValue("default-example.yaml")
    private val jsonExample = NewFileExamples.all.getValue("default-example.json")

    @Test
    fun `embedded examples are valid documents`() = runTest {
        assertEquals(setOf("default-example.yaml", "default-example.json", "tutorial.yml"), NewFileExamples.all.keys)
        assertSameDocument(yamlExample, jsonExample.replace("3.1.0", "3.1.0")) // same content in both syntaxes
        assertTrue(yamlExample.startsWith("asyncapi: 3.1.0\n"))
    }

    @Test
    fun `defaults to asyncapi yaml with the yaml example`() = runTest {
        withWorld {
            val r = run("new", "file")
            assertEquals(0, r.exitCode, r.stderr)
            assertEquals("The asyncapi.yaml has been successfully created.\n", r.stdout)
            assertEquals(yamlExample, read(path("work/asyncapi.yaml")))
        }
    }

    @Test
    fun `json name picks the json example and extension-less names get yaml`() = runTest {
        withWorld {
            assertEquals(0, run("new", "file", "-n", "api.json").exitCode)
            assertEquals(jsonExample, read(path("work/api.json")))
            assertEquals(0, run("new", "file", "--file-name", "plain").exitCode)
            assertEquals(yamlExample, read(path("work/plain.yaml")))
            assertEquals(0, run("new", "file", "-n", "sub.YML").exitCode)
            assertEquals(yamlExample, read(path("work/sub.YML")))
        }
    }

    @Test
    fun `example flag selects the template`() = runTest {
        withWorld {
            val r = run("new", "file", "-n", "t.yml", "-e", "tutorial.yml", "--no-tty")
            assertEquals(0, r.exitCode, r.stderr)
            assertEquals(NewFileExamples.all.getValue("tutorial.yml"), read(path("work/t.yml")))
            val u = run("new", "file", "-e", "nope.yaml", "-n", "x.yaml")
            assertEquals(30, u.exitCode)
            assertTrue("tutorial.yml" in u.stderr, u.stderr)
            assertEquals(false, fs.isFile(path("work/x.yaml")))
        }
    }

    @Test
    fun `never overwrites an existing file`() = runTest {
        withWorld {
            write("asyncapi.yaml", "mine")
            val r = run("new", "file")
            assertEquals(32, r.exitCode)
            assertEquals("ApplicationError: A file named asyncapi.yaml already exists. Please choose a different name.\n", r.stderr)
            assertEquals("mine", read(path("work/asyncapi.yaml")))
            val j = run("new", "file", "--json")
            assertEquals("FILE_ALREADY_EXISTS", j.errorCode())
            assertEquals(fs.resolve(cwd, "asyncapi.yaml"), j.data().getValue("path").jsonPrimitive.content)
            // extension-less names are checked as name.yaml
            write("other.yaml", "mine")
            assertEquals(32, run("new", "file", "-n", "other").exitCode)
            // directories too
            fs.createDirectories(path("work/dir.yaml"))
            assertEquals(32, run("new", "file", "-n", "dir.yaml").exitCode)
        }
    }

    @Test
    fun `unsupported extensions exit 33`() = runTest {
        withWorld {
            for (name in listOf("api.txt", "api.", ".yaml", "dir.d/api")) {
                val r = run("new", "file", "-n", name, "--json")
                assertEquals(33, r.exitCode, name)
                assertEquals("FILE_EXTENSION_UNSUPPORTED", r.errorCode())
            }
            assertEquals("CLI Support only yml, yaml and json extension for file", run("new", "file", "-n", "a.txt", "--json").json.getValue("message").jsonPrimitive.content)
        }
    }

    @Test
    fun `json envelope`() = runTest {
        withWorld {
            val r = run("new", "file", "-n", "a.json", "--json")
            assertEquals(0, r.exitCode, r.stderr)
            assertEquals("The AsyncAPI file has been successfully created.", r.json.getValue("message").jsonPrimitive.content)
            val d = r.data()
            assertEquals(listOf("path", "format", "example", "studioStarted", "studio", "warnings"), d.keys.toList())
            assertEquals(fs.resolve(cwd, "a.json"), d.getValue("path").jsonPrimitive.content)
            assertEquals("json", d.getValue("format").jsonPrimitive.content)
            assertEquals("default-example.json", d.getValue("example").jsonPrimitive.content)
            assertEquals(JsonPrimitive(false), d["studioStarted"])
            assertEquals(JsonNull, d["studio"])
            assertEquals("yaml", run("new", "file", "-n", "b.yaml", "--json").data().getValue("format").jsonPrimitive.content)
        }
    }

    @Test
    fun `studio flags are rejected`() = runTest {
        withWorld {
            for (flags in listOf(listOf("--studio"), listOf("-s"), listOf("-y"), listOf("--yes"), listOf("-p", "3000"), listOf("--port", "3000", "-s"))) {
                val r = run("new", "file", *flags.toTypedArray(), "--json")
                assertEquals(51, r.exitCode, "$flags")
                assertEquals("CLI_FLAG_INVALID", r.errorCode())
                assertTrue("Studio" in r.json.getValue("message").jsonPrimitive.content)
            }
            assertEquals(false, fs.isFile(path("work/asyncapi.yaml")))
            assertEquals(51, run("new", "file", "-p", "abc").exitCode)
        }
    }

    @Test
    fun `missing parent directory exits 30`() = runTest {
        withWorld {
            assertEquals(30, run("new", "file", "-n", "nope/api.yaml").exitCode)
        }
    }
}
