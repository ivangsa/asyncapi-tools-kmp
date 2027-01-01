package com.asyncapi.kmp.cli.commands

import com.asyncapi.kmp.engine.listTree
import com.asyncapi.kmp.engine.config.AuthEntry
import com.asyncapi.kmp.engine.io.ProcessResult
import com.asyncapi.kmp.engine.io.TransportResponse
import com.asyncapi.kmp.cli.testing.CliResult
import com.asyncapi.kmp.cli.testing.TestPaths
import com.asyncapi.kmp.cli.testing.TestWorld
import com.asyncapi.kmp.cli.testing.readTextFile
import com.asyncapi.kmp.cli.testing.storedZip
import com.asyncapi.kmp.cli.testing.withWorld
import com.asyncapi.kmp.generator.loader.platformTemplateFileSystem
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

/**
 * `generate fromTemplate` and `new template` (G.007): end to end over the G.004 fixture set
 * (`asyncapi-generator/src/commonTest/resources/generation/sdk-set`) and the streetlights corpus document.
 */
class TemplateCommandsTest {
    private val generation = "${TestPaths.REPO}/asyncapi-generator/src/commonTest/resources/generation"
    private val streetlights = readTextFile("${TestPaths.REPO}/testing/oracle/inputs/asyncapi/streetlights-kafka.yml")
    private val v2 = "asyncapi: 2.6.0\ninfo: {title: t, version: '1'}\nchannels: {}\n"

    private fun CliResult.errorCode() = json.getValue("errors").jsonArray.single().jsonObject.getValue("code").jsonPrimitive.content
    private fun CliResult.data(): JsonObject = json.getValue("data").jsonObject

    /** The fixture set copied into cwd (`sdk`) so the tests use a relative path. */
    private fun TestWorld.fixture() {
        val fs = platformTemplateFileSystem()
        for (rel in fs.listFiles("$generation/sdk-set")) write("sdk/$rel", fs.readBytes("$generation/sdk-set/$rel").decodeToString())
        write("doc.yml", streetlights)
    }

    private fun TestWorld.tree(dir: String): Map<String, String> =
        services.listTree(path("work/$dir")).associate { it.removePrefix(path("work/$dir")).trimStart('/', '\\').replace('\\', '/') to read(it) }

    // --- generate fromTemplate ---

    @Test
    fun `generates the fixture set tree like the engine tests`() = runTest(timeout = 3.minutes) {
        withWorld {
            fixture()
            val r = run("generate", "fromTemplate", "doc.yml", "sdk", "-o", "out")
            assertEquals(0, r.exitCode, r.stderr)
            assertEquals("Check out your shiny new generated files at out.\n", r.stdout)
            val expected = "$generation/expected/streetlights-kafka"
            val fs = platformTemplateFileSystem()
            val actual = tree("out")
            assertEquals(fs.listFiles(expected), actual.keys.toList())
            for (path in actual.keys) assertEquals(fs.readBytes("$expected/$path").decodeToString(), actual.getValue(path), path)
        }
    }

    @Test
    fun `warnings about the models go to stderr`() = runTest(timeout = 3.minutes) {
        withWorld {
            // the helper typeName runs Modelina again: the warning is still printed once
            write("set/asyncapi-template.yaml", "name: m\nmodels: {language: java}\ntemplates:\n  - {slot: bySchema, template: templates/s.hbs, target: \"{{schemaName}}.txt\"}\n")
            write("set/templates/s.hbs", "{{typeName schema}}")
            write("doc.yml", streetlights)
            write("simple.yml", readTextFile("${TestPaths.REPO}/testing/oracle/inputs/asyncapi/simple.yml"))
            val r = run("generate", "fromTemplate", "doc.yml", "set", "-o", "out")
            assertEquals(0, r.exitCode, r.stderr)
            assertEquals(
                "Warning: Overwriting existing model with name turnOnOffPayload, are there two models with the same name present? Overwriting the old model.\n",
                r.stderr,
            )
            assertEquals("", run("generate", "fromTemplate", "simple.yml", "set", "-o", "quiet").stderr)
        }
    }

    @Test
    fun `json envelope`() = runTest(timeout = 3.minutes) {
        withWorld {
            fixture()
            val r = run("generate", "fromTemplate", "doc.yml", "sdk", "-o", "out", "-p", "withServers=false", "--json")
            assertEquals(0, r.exitCode, r.stderr)
            assertEquals("success", r.json.getValue("status").jsonPrimitive.content)
            assertEquals("Files generated successfully.", r.json.getValue("message").jsonPrimitive.content)
            val data = r.data()
            assertEquals("sdk", data.getValue("template").jsonPrimitive.content)
            assertEquals(JsonPrimitive(false), data.getValue("watching"))
            assertEquals(path("work/out"), data.getValue("outputDirectory").jsonPrimitive.content)
            val files = data.getValue("generatedFiles").jsonArray.map { it.jsonPrimitive.content }
            assertTrue(files.any { it.endsWith("index.md") }, files.toString())
            assertEquals(files.sorted(), files)
            assertTrue(data.getValue("source").jsonObject.isNotEmpty())
            assertTrue(tree("out").keys.none { it.startsWith("servers/") }, "withServers=false")
        }
    }

    @Test
    fun `json generatedFiles lists only the files this run wrote`() = runTest(timeout = 3.minutes) {
        withWorld {
            fixture()
            write("out/unrelated.txt", "not generated")
            val r = run("generate", "fromTemplate", "doc.yml", "sdk", "-o", "out", "--force-write", "-n", "index.md", "--json")
            assertEquals(0, r.exitCode, r.stdout)
            val files = r.data().getValue("generatedFiles").jsonArray.map { it.jsonPrimitive.content }
            assertTrue(files.none { it.endsWith("unrelated.txt") }, files.toString())
            assertTrue(files.any { it.endsWith("consumers.md") }, files.toString())
            assertEquals(files.size, tree("out").size - 1)
            val again = run("generate", "fromTemplate", "doc.yml", "sdk", "-o", "out", "--force-write", "-n", "index.md", "--json")
            val written = again.data().getValue("generatedFiles").jsonArray.map { it.jsonPrimitive.content }
            assertTrue(written.none { it.endsWith("index.md") }, written.toString())
            val kept = again.data().getValue("keptFiles").jsonArray.map { it.jsonObject }
            val status = kept.associate { it.getValue("path").jsonPrimitive.content to it.getValue("status").jsonPrimitive.content }
            assertEquals("kept_no_overwrite", status[path("work/out/index.md")], status.toString())
            // consumers.md is an `overwrite: false` entry of the fixture
            assertEquals("kept_existing", status[path("work/out/consumers.md")], status.toString())
        }
    }

    @Test
    fun `write failure exits 35`() = runTest(timeout = 3.minutes) {
        withWorld {
            fixture()
            // a file where the generator needs a directory
            write("out/channels", "in the way")
            val r = run("generate", "fromTemplate", "doc.yml", "sdk", "-o", "out", "--force-write", "--json")
            assertEquals(35, r.exitCode, r.stdout)
            assertEquals("FILE_WRITE_FAILED", r.errorCode())
        }
    }

    @Test
    fun `output defaults to the current directory`() = runTest(timeout = 3.minutes) {
        withWorld {
            fixture()
            val r = run("generate", "fromTemplate", "doc.yml", "sdk", "--force-write")
            assertEquals(0, r.exitCode, r.stderr)
            assertTrue(fs.isFile(path("work/index.md")))
        }
    }

    @Test
    fun `config file and -p options`() = runTest(timeout = 3.minutes) {
        withWorld {
            fixture()
            write("opts.yaml", "packageName: from.config\nwithServers: false\n")
            val r = run("generate", "fromTemplate", "doc.yml", "sdk", "-o", "out", "--config", "opts.yaml", "-p", "withServers=true")
            assertEquals(0, r.exitCode, r.stderr)
            assertTrue(tree("out").keys.any { it.startsWith("servers/") })
            val bad = run("generate", "fromTemplate", "doc.yml", "sdk", "-o", "out2", "--config", "missing.yaml", "--json")
            assertEquals(30, bad.exitCode, bad.stdout)
            assertEquals("FILE_NOT_FOUND", bad.errorCode())
            // same codes as generate models --config
            write("bad.yaml", "a: [1\n")
            val invalid = run("generate", "fromTemplate", "doc.yml", "sdk", "-o", "out2", "--config", "bad.yaml", "--json")
            assertEquals(51, invalid.exitCode, invalid.stdout)
            assertEquals("CLI_FLAG_VALUE_INVALID", invalid.errorCode())
            write("list.yaml", "- a\n")
            val notObject = run("generate", "fromTemplate", "doc.yml", "sdk", "-o", "out2", "--config", "list.yaml", "--json")
            assertEquals(51, notObject.exitCode, notObject.stdout)
            assertEquals("CLI_FLAG_VALUE_INVALID", notObject.errorCode())
        }
    }

    // --- built-in markdown set (G.010): testing/oracle/markdown goldens ---

    private val markdownGoldens = "${TestPaths.REPO}/testing/oracle/markdown/goldens"

    private fun markdownGolden(case: String) = readTextFile("$markdownGoldens/$case.md").replace("\r\n", "\n")

    @Test
    fun `built-in markdown set generates the golden`() = runTest(timeout = 3.minutes) {
        withWorld {
            write("doc.yml", streetlights)
            val r = run("generate", "fromTemplate", "doc.yml", "markdown", "-o", "out")
            assertEquals(0, r.exitCode, r.stderr)
            assertEquals(listOf("asyncapi.md"), tree("out").keys.toList())
            assertEquals(markdownGolden("streetlights-kafka"), tree("out").getValue("asyncapi.md"))
        }
    }

    @Test
    fun `markdown set params outFilename toc and frontMatter file`() = runTest(timeout = 3.minutes) {
        withWorld {
            write("doc.yml", streetlights)
            write("fm.yaml", readTextFile("${TestPaths.REPO}/testing/oracle/markdown/frontmatter.yaml"))
            val renamed = run("generate", "fromTemplate", "doc.yml", "markdown", "-o", "a", "-p", "outFilename=streetlights.md")
            assertEquals(0, renamed.exitCode, renamed.stderr)
            assertEquals(markdownGolden("streetlights-kafka--out-filename"), tree("a").getValue("streetlights.md"))
            val noToc = run("generate", "fromTemplate", "doc.yml", "markdown", "-o", "b", "-p", "toc=false")
            assertEquals(0, noToc.exitCode, noToc.stderr)
            assertEquals(markdownGolden("streetlights-kafka--toc-false"), tree("b").getValue("asyncapi.md"))
            val front = run("generate", "fromTemplate", "doc.yml", "markdown", "-o", "c", "-p", "frontMatter=fm.yaml", "-p", "version=9.9.9")
            assertEquals(0, front.exitCode, front.stderr)
            assertEquals(markdownGolden("streetlights-kafka--front-matter-version"), tree("c").getValue("asyncapi.md"))
            val missing = run("generate", "fromTemplate", "doc.yml", "markdown", "-o", "d", "-p", "frontMatter=nope.yaml", "--json")
            assertEquals(30, missing.exitCode, missing.stdout)
            assertEquals("FILE_NOT_FOUND", missing.errorCode())
        }
    }

    @Test
    fun `missing document or set exits 50`() = runTest {
        withWorld {
            val r = run("generate", "fromTemplate")
            assertEquals(50, r.exitCode)
            assertEquals("CLI_ARGUMENT_REQUIRED", run("generate", "fromTemplate", "doc.yml", "--json").errorCode())
        }
    }

    @Test
    fun `unknown set exits 20`() = runTest {
        withWorld {
            fixture()
            val r = run("generate", "fromTemplate", "doc.yml", "nope", "--json")
            assertEquals(20, r.exitCode, r.stdout)
            assertEquals("TEMPLATE_NOT_FOUND", r.errorCode())
        }
    }

    @Test
    fun `unknown option and bad value exit 24`() = runTest(timeout = 3.minutes) {
        withWorld {
            fixture()
            val unknown = run("generate", "fromTemplate", "doc.yml", "sdk", "-p", "bogus=1", "--json")
            assertEquals(24, unknown.exitCode, unknown.stdout)
            assertEquals("GENERATOR_PARAMETER_INVALID", unknown.errorCode())
            val bad = run("generate", "fromTemplate", "doc.yml", "sdk", "-p", "withServers=maybe", "--json")
            assertEquals(24, bad.exitCode, bad.stdout)
            assertFalse(fs.isDirectory(path("work/out")))
        }
    }

    @Test
    fun `example typescript-sdk set as client matches the engine expected tree`() = runTest(timeout = 3.minutes) {
        // G.008 example set + expected tree (asyncapi-generator TypeScriptSdkTemplateSetTest, case kraken-client)
        withWorld {
            val sets = "${TestPaths.REPO}/asyncapi-generator/src/commonTest/resources/template-sets"
            val fs = platformTemplateFileSystem()
            for (rel in fs.listFiles("$sets/typescript-sdk")) write("ts-sdk/$rel", fs.readBytes("$sets/typescript-sdk/$rel").decodeToString())
            write("kraken.yml", readTextFile("${TestPaths.REPO}/testing/oracle/inputs/asyncapi/kraken-websocket-request-reply-multiple-channels.yml"))
            val r = run("generate", "fromTemplate", "kraken.yml", "ts-sdk", "-o", "out", "-p", "role=client")
            assertEquals(0, r.exitCode, r.stderr)
            val expected = "$sets/expected/kraken-client"
            val actual = tree("out")
            assertEquals(fs.listFiles(expected), actual.keys.sorted())
            for (path in actual.keys) assertEquals(fs.readBytes("$expected/$path").decodeToString(), actual.getValue(path), path)
        }
    }

    @Test
    fun `asyncapi 2 document exits 23`() = runTest {
        withWorld {
            fixture()
            write("v2.yml", v2)
            val r = run("generate", "fromTemplate", "v2.yml", "sdk", "-o", "out", "--json")
            assertEquals(23, r.exitCode, r.stdout)
            assertEquals("TEMPLATE_DOCUMENT_VERSION_UNSUPPORTED", r.errorCode())
        }
    }

    @Test
    fun `invalid and missing documents`() = runTest {
        withWorld {
            fixture()
            write("bad.yml", "asyncapi: [unclosed\n")
            val bad = run("generate", "fromTemplate", "bad.yml", "sdk", "-o", "out", "--json")
            assertEquals(10, bad.exitCode, bad.stdout)
            assertEquals("DOCUMENT_PARSE_FAILED", bad.errorCode())
            val missing = run("generate", "fromTemplate", "none.yml", "sdk", "-o", "out", "--json")
            assertEquals(30, missing.exitCode, missing.stdout)
            assertEquals("SPEC_FILE_NOT_FOUND", missing.errorCode())
        }
    }

    @Test
    fun `npm flags are rejected with exit 51`() = runTest {
        withWorld {
            fixture()
            for (flag in listOf(listOf("--install"), listOf("-i"), listOf("--debug"), listOf("--watch"), listOf("-d", "generate:before"),
                listOf("--map-base-url", "http://x:y"), listOf("--registry-url", "http://r"), listOf("--registry-auth", "a"), listOf("--registry-token", "t"))) {
                val r = run("generate", "fromTemplate", "doc.yml", "sdk", "-o", "out", *flag.toTypedArray(), "--json")
                assertEquals(51, r.exitCode, "$flag ${r.stdout}")
                assertEquals("CLI_FLAG_INVALID", r.errorCode())
                assertTrue("D40" in r.json.getValue("message").jsonPrimitive.content)
            }
            assertFalse(fs.isDirectory(path("work/out")))
        }
    }

    @Test
    fun `trust-template-scripts no-cache and no-interactive are accepted`() = runTest(timeout = 3.minutes) {
        withWorld {
            fixture()
            val r = run("generate", "fromTemplate", "doc.yml", "sdk", "-o", "out", "--trust-template-scripts", "--no-cache", "--no-interactive")
            assertEquals(0, r.exitCode, r.stderr)
        }
    }

    @Test
    fun `non-empty output without git is refused exit 25 and force-write allows it`() = runTest(timeout = 3.minutes) {
        withWorld {
            fixture()
            write("out/keep.txt", "mine")
            val refused = run("generate", "fromTemplate", "doc.yml", "sdk", "-o", "out", "--json")
            assertEquals(25, refused.exitCode, refused.stdout)
            assertEquals("GENERATION_OUTPUT_UNSAFE", refused.errorCode())
            assertFalse(fs.isFile(path("work/out/index.md")))
            val forced = run("generate", "fromTemplate", "doc.yml", "sdk", "-o", "out", "--force-write")
            assertEquals(0, forced.exitCode, forced.stderr)
            assertEquals("mine", read(path("work/out/keep.txt")))
            assertTrue(fs.isFile(path("work/out/index.md")))
        }
    }

    private fun TestWorld.git(vararg answers: Pair<String, ProcessResult>) {
        processes.answers["rev-parse --is-inside-work-tree"] = ProcessResult(0, "true\n", "")
        for ((k, v) in answers) processes.answers[k] = v
    }

    @Test
    fun `OQ27(8) clean git work tree allows a non-empty output`() = runTest(timeout = 3.minutes) {
        withWorld {
            fixture()
            write("out/keep.txt", "mine")
            git("status --porcelain=v1 --untracked-files=normal" to ProcessResult(0, "M  out/keep.txt\n", ""))
            val r = run("generate", "fromTemplate", "doc.yml", "sdk", "-o", "out")
            assertEquals(0, r.exitCode, r.stderr)
            assertTrue(fs.isFile(path("work/out/index.md")))
        }
    }

    @Test
    fun `git is run on the output with -C, hardened config and a neutral cwd`() = runTest(timeout = 3.minutes) {
        withWorld {
            fixture()
            write("out/keep.txt", "mine")
            git("status --porcelain=v1 --untracked-files=normal" to ProcessResult(0, "", ""))
            assertEquals(0, run("generate", "fromTemplate", "doc.yml", "sdk", "-o", "out").exitCode)
            assertTrue(processes.calls.isNotEmpty())
            val out = path("work/out")
            for (call in processes.calls) {
                assertEquals(listOf("git", "-C", out, "-c", "core.fsmonitor=false", "-c", "core.hooksPath=/dev/null"), call.take(7))
            }
            assertEquals(setOf(home), processes.cwds.toSet())
        }
    }

    @Test
    fun `OQ27(8) unstaged changes in a git work tree exit 25`() = runTest {
        withWorld {
            fixture()
            write("out/keep.txt", "mine")
            git("status --porcelain=v1 --untracked-files=normal" to ProcessResult(0, " M out/keep.txt\n?? out/new.txt\n", ""))
            val r = run("generate", "fromTemplate", "doc.yml", "sdk", "-o", "out", "--json")
            assertEquals(25, r.exitCode, r.stdout)
            assertTrue("unstaged" in r.json.getValue("message").jsonPrimitive.content)
            val forced = run("generate", "fromTemplate", "doc.yml", "sdk", "-o", "out", "--force-write")
            assertEquals(0, forced.exitCode, forced.stderr)
        }
    }

    @Test
    fun `no-overwrite keeps existing files and overwrite false entries keep too`() = runTest(timeout = 3.minutes) {
        withWorld {
            fixture()
            assertEquals(0, run("generate", "fromTemplate", "doc.yml", "sdk", "-o", "out").exitCode)
            write("out/index.md", "edited")
            write("out/consumers.md", "edited too")
            write("out/producers.md", "edited three")
            val r = run("generate", "fromTemplate", "doc.yml", "sdk", "-o", "out", "--force-write", "-n", "index.md")
            assertEquals(0, r.exitCode, r.stderr)
            assertEquals("edited", read(path("work/out/index.md")))
            assertEquals("edited too", read(path("work/out/consumers.md")))
            assertTrue(read(path("work/out/producers.md")) != "edited three")
        }
    }

    // --- OQ28: proxy + auth on template downloads ---

    @Test
    fun `remote set download carries auth headers and proxy and failure exits 43`() = runTest {
        withWorld {
            fixture()
            env.variables["HTTPS_PROXY"] = "http://proxy.local:3128"
            services.auth.add(AuthEntry("https://templates.example.com/**", "tok", authType = "Token"))
            val url = "https://templates.example.com/sdk.zip"
            val r = run("generate", "fromTemplate", "doc.yml", url, "-o", "out", "--json")
            assertEquals(43, r.exitCode, r.stdout)
            assertEquals("HTTP_RESPONSE_ERROR", r.errorCode())
            val call = transport.calls.single()
            assertEquals(url, call.url)
            assertEquals("Token tok", call.headers["Authorization"])
            assertEquals("proxy.local", call.proxy?.host)
            assertEquals(listOf(url), proxyRouting.routed.map { it.first })
        }
    }

    @Test
    fun `redirects are followed with auth and proxy per hop and https to http is refused`() = runTest {
        withWorld {
            fixture()
            env.variables["HTTPS_PROXY"] = "http://proxy.local:3128"
            services.auth.add(AuthEntry("https://cdn.example.com/**", "cdn", authType = "Token"))
            val first = "https://templates.example.com/sdk.zip"
            val second = "https://cdn.example.com/sdk.zip"
            transport.responses[first] = TransportResponse(302, ByteArray(0), second)
            val r = run("generate", "fromTemplate", "doc.yml", first, "-o", "out", "--json")
            assertEquals(43, r.exitCode, r.stdout)
            assertEquals(listOf(first, second), transport.calls.map { it.url })
            assertEquals(null, transport.calls[0].headers["Authorization"])
            assertEquals("Token cdn", transport.calls[1].headers["Authorization"])
            assertEquals(listOf(first, second), proxyRouting.routed.map { it.first })

            transport.calls.clear()
            transport.responses[first] = TransportResponse(302, ByteArray(0), "http://evil.example.com/x.zip")
            val refused = run("generate", "fromTemplate", "doc.yml", first, "-o", "out", "--json")
            assertEquals(43, refused.exitCode, refused.stdout)
            assertEquals("HTTP_RESPONSE_ERROR", refused.errorCode())
            assertEquals(1, transport.calls.size)
        }
    }

    @Test
    fun `too many redirects exit 43`() = runTest {
        withWorld {
            fixture()
            val loop = "https://templates.example.com/loop.zip"
            transport.responses[loop] = TransportResponse(302, ByteArray(0), loop)
            val r = run("generate", "fromTemplate", "doc.yml", loop, "-o", "out", "--json")
            assertEquals(43, r.exitCode, r.stdout)
            assertEquals("HTTP_RESPONSE_ERROR", r.errorCode())
            assertEquals(11, transport.calls.size)
        }
    }

    @Test
    fun `auth for host A is not sent after a redirect to host B`() = runTest {
        withWorld {
            fixture()
            services.auth.add(AuthEntry("https://a.example.com/**", "secret-a", authType = "Token"))
            val first = "https://a.example.com/sdk.zip"
            val second = "https://b.example.com/sdk.zip"
            transport.responses[first] = TransportResponse(302, ByteArray(0), second)
            run("generate", "fromTemplate", "doc.yml", first, "-o", "out", "--json")
            assertEquals(listOf(first, second), transport.calls.map { it.url })
            assertEquals("Token secret-a", transport.calls[0].headers["Authorization"])
            assertTrue(transport.calls[1].headers.values.none { "secret-a" in it }, transport.calls[1].headers.toString())
            assertEquals(null, transport.calls[1].headers["Authorization"])
        }
    }

    @Test
    fun `http set url is rejected`() = runTest {
        withWorld {
            fixture()
            val r = run("generate", "fromTemplate", "doc.yml", "http://example.com/sdk.zip", "--json")
            assertEquals(40, r.exitCode, r.stdout)
            assertEquals("URL_FETCH_FAILED", r.errorCode())
            assertTrue(transport.calls.isEmpty())
        }
    }

    @Test
    fun `remote set scripts run only with trust-template-scripts`() = runTest(timeout = 3.minutes) {
        withWorld {
            write("doc.yml", streetlights)
            val url = "https://templates.example.com/scripted.zip"
            transport.responses[url] = TransportResponse(
                200,
                storedZip(
                    mapOf(
                        "asyncapi-template.yaml" to "name: scripted\ntemplates:\n  - {slot: common, template: t.hbs, target: t.txt}\n",
                        "t.hbs" to "{{hi asyncapi.info.title}}",
                        "helpers/hi.js" to "function hi(title) { return 'Hi ' + title; }",
                    ),
                ),
            )
            val refused = run("generate", "fromTemplate", "doc.yml", url, "-o", "out", "--json")
            assertEquals(21, refused.exitCode, refused.stdout)
            assertEquals("GENERATION_FAILED", refused.errorCode())
            assertTrue("--trust-template-scripts" in refused.stdout, refused.stdout)
            assertFalse(fs.isFile(path("work/out/t.txt")))

            val trusted = run("generate", "fromTemplate", "doc.yml", url, "-o", "out", "--trust-template-scripts")
            assertEquals(0, trusted.exitCode, trusted.stderr)
            assertEquals("Hi Streetlights Kafka API", read(path("work/out/t.txt")))
            // the second run used the cache: trust is per run, not cached
            assertEquals(1, transport.calls.size)
        }
    }

    // --- generate client (D40) ---

    @Test
    fun `generate client fails and points to fromTemplate`() = runTest {
        val r = com.asyncapi.kmp.cli.testing.cli("generate", "client", "java", "doc.yml")
        assertEquals(127, r.exitCode)
        assertTrue("asyncapi generate fromTemplate" in r.stderr, r.stderr)
        assertTrue("D40" in r.stderr, r.stderr)
    }

    // --- new template ---

    @Test
    fun `new template scaffolds a valid set that generates`() = runTest(timeout = 3.minutes) {
        withWorld {
            val r = run("new", "template", "-n", "my-set", "--json")
            assertEquals(0, r.exitCode, r.stdout)
            assertEquals("The template has been successfully created.", r.json.getValue("message").jsonPrimitive.content)
            val files = r.data().getValue("createdFiles").jsonArray.map { it.jsonPrimitive.content }
            assertEquals(
                listOf("asyncapi-template.yaml", "helpers/greeting.js", "partials/header.hbs", "templates/index.md.hbs"),
                files,
            )
            assertEquals("my-set", r.data().getValue("template").jsonPrimitive.content)
            assertTrue(read(path("work/my-set/asyncapi-template.yaml")).contains("name: \"my-set\""))
            write("doc.yml", streetlights)
            val gen = run("generate", "fromTemplate", "doc.yml", "my-set", "-o", "out")
            assertEquals(0, gen.exitCode, gen.stderr)
            assertEquals(listOf("index.md"), tree("out").keys.toList())
            assertTrue(read(path("work/out/index.md")).contains("# Streetlights Kafka API"))
            // the sample script helper runs (local sets are trusted)
            assertTrue(read(path("work/out/index.md")).contains("Hello Streetlights Kafka API"))
        }
    }

    @Test
    fun `new template existing directory exits 32 and force-write overwrites (Q351)`() = runTest {
        withWorld {
            assertEquals(0, run("new", "template").exitCode)
            val again = run("new", "template", "--json")
            assertEquals("DIRECTORY_ALREADY_EXISTS", again.errorCode())
            assertEquals(32, again.exitCode)
            write("project/templates/index.md.hbs", "changed")
            val forced = run("new", "template", "--force-write")
            assertEquals(0, forced.exitCode, forced.stderr)
            assertTrue(read(path("work/project/templates/index.md.hbs")).contains("{{asyncapi.info.title}}"))
        }
    }

    @Test
    fun `new template file option copies the document (Q350)`() = runTest {
        withWorld {
            write("doc.yml", streetlights)
            val r = run("new", "template", "-n", "withdoc", "-t", "Named", "-f", "doc.yml")
            assertEquals(0, r.exitCode, r.stderr)
            assertEquals(streetlights.replace("\r\n", "\n"), read(path("work/withdoc/asyncapi.yaml")))
            assertTrue(read(path("work/withdoc/asyncapi-template.yaml")).contains("name: \"Named\""))
        }
    }

    @Test
    fun `new template keeps the code of a write failure`() = runTest {
        withWorld {
            // the manifest path is a directory: the write fails with 31 or 35 depending on the platform, never 21
            fs.createDirectories(path("work/project/asyncapi-template.yaml"))
            val r = run("new", "template", "--force-write", "--json")
            assertTrue(r.exitCode == 31 || r.exitCode == 35, r.stdout)
            assertTrue(r.errorCode() == "FILE_PERMISSION_DENIED" || r.errorCode() == "FILE_WRITE_FAILED", r.stdout)
        }
    }

    @Test
    fun `new template over a file exits 32`() = runTest {
        withWorld {
            write("project", "x")
            val r = run("new", "template", "--json")
            assertEquals(32, r.exitCode)
            assertEquals("FILE_ALREADY_EXISTS", r.errorCode())
        }
    }
}
