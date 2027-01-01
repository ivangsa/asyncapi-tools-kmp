package com.asyncapi.kmp.generator

import com.asyncapi.kmp.generator.loader.MemoryFileSystem
import com.asyncapi.kmp.generator.loader.TemplateSet
import com.asyncapi.kmp.generator.loader.TemplateSetLoader
import com.asyncapi.kmp.generator.loader.platformTemplateFileSystem
import com.asyncapi.kmp.generator.testing.CORPUS
import com.asyncapi.kmp.generator.testing.TestPaths
import com.asyncapi.kmp.generator.testing.ownDiagnostics
import com.asyncapi.kmp.generator.testing.parseAsyncApi
import com.asyncapi.kmp.generator.testing.parseAsyncApiFile
import com.asyncapi.kmp.handlebars.Helper
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.test.fail

class TemplateGeneratorTest {
    private val fixtures = "${TestPaths.REPO}/asyncapi-generator/src/commonTest/resources/generation"

    private suspend fun fixtureSet(): TemplateSet {
        val result = TemplateSetLoader(platformTemplateFileSystem(), git = null).load("$fixtures/sdk-set")
        return assertNotNull(result.set, result.diagnostics.toString())
    }

    private suspend fun memorySet(manifest: String, files: Map<String, String>): TemplateSet {
        val fs = MemoryFileSystem()
        fs.put("/set/asyncapi-template.yaml", manifest)
        for ((path, text) in files) fs.put("/set/$path", text)
        val result = TemplateSetLoader(fs, git = null).load("/set")
        return assertNotNull(result.set, result.diagnostics.toString())
    }

    private fun options(set: TemplateSet, vararg parameters: String): Map<String, Any?> {
        val resolved = set.manifest.resolveOptions(parameters.toList())
        return assertNotNull(resolved.values, resolved.diagnostics.toString())
    }

    private suspend fun streetlights() = parseAsyncApiFile("$CORPUS/streetlights-kafka.yml")

    @Test
    fun `streetlights-kafka output tree matches the expected files`() = runTest {
        val set = fixtureSet()
        val output = MemoryOutput()
        val result = TemplateGenerator().generate(streetlights(), set, options(set), output)
        assertEquals(emptyList(), result.ownDiagnostics)
        assertTrue(result.files.all { it.status == GeneratedFileStatus.WRITTEN })

        val expectedDir = "$fixtures/expected/streetlights-kafka"
        val fs = platformTemplateFileSystem()
        if (!fs.exists(expectedDir)) {
            for ((path, bytes) in output.files) fs.writeBytes("$expectedDir/$path", bytes)
            fail("expected files written to $expectedDir: review and commit them")
        }
        assertEquals(fs.listFiles(expectedDir), output.files.keys.toList())
        for (path in fs.listFiles(expectedDir)) {
            assertEquals(fs.readBytes("$expectedDir/$path").decodeToString(), output.readText(path), path)
        }
        // order: models first, then manifest order x slot order
        assertEquals(GeneratedFile.MODELS, result.files.first().source)
        assertEquals(
            listOf("index.md", "LICENSE.txt", "producers.md", "api/DefaultServiceEventsProducer.ts", "api/operations/turnOn.ts"),
            result.files.filter { it.source != GeneratedFile.MODELS }.take(5).map { it.path },
        )
    }

    @Test
    fun `manifest handlebars options apply to templates, partials, target and when`() = runTest {
        val template = "{{#each items}}\n  {{name}}-{{suffix}}\n  {{> line}}\n{{/each}}\n"
        val files = mapOf("t.hbs" to template, "partials/line.hbs" to "{{#if suffix}}\n[{{suffix}}]\n{{/if}}\n")
        val doc = parseAsyncApi("asyncapi: 3.0.0\ninfo: {title: t, version: '1'}\n")
        fun manifest(handlebars: String) = """
            name: s
            $handlebars
            options:
              suffix: {default: x}
              items: {type: file}
            templates:
              - {slot: common, template: t.hbs, target: "{{#each items}}{{suffix}}{{/each}}.txt", when: "{{#each items}}{{suffix}}{{/each}}"}
        """.trimIndent()
        suspend fun render(handlebars: String): Pair<List<String>, String?> {
            val set = memorySet(manifest(handlebars), files)
            val output = MemoryOutput()
            val items = listOf(mapOf("name" to "a"), mapOf("name" to "b"))
            val values = assertNotNull(set.manifest.resolveOptions(config = mapOf("items" to items)).values)
            val result = TemplateGenerator().generate(doc, set, values, output)
            assertEquals(emptyList(), result.ownDiagnostics)
            return output.files.keys.toList() to output.files.values.singleOrNull()?.decodeToString()
        }
        // default (handlebars.js): no parent lookup, standalone lines stripped; empty `when` skips the template
        assertEquals(emptyList<String>() to null, render(""))
        // compat + ignoreStandalone (handlebars.java): parent lookup in templates, partials, target, when; lines kept
        assertEquals(
            listOf("xx.txt") to "\n  a-x\n  \n[x]\n\n\n\n  b-x\n  \n[x]\n\n\n\n",
            render("handlebars: {compat: true, ignoreStandalone: true}"),
        )
    }

    @Test
    fun `output is deterministic`() = runTest {
        val set = fixtureSet()
        val a = MemoryOutput().also { TemplateGenerator().generate(streetlights(), set, options(set), it) }
        val b = MemoryOutput().also { TemplateGenerator().generate(streetlights(), set, options(set), it) }
        assertEquals(a.files.mapValues { it.value.decodeToString() }, b.files.mapValues { it.value.decodeToString() })
    }

    @Test
    fun `built-in options select role and operations`() = runTest {
        val set = fixtureSet()
        val output = MemoryOutput()
        val result = TemplateGenerator().generate(
            streetlights(), set, options(set, "role=client", "excludeOperationIds=turnOff", "withServers=false"), output,
        )
        assertEquals(emptyList(), result.ownDiagnostics)
        val paths = output.files.keys
        // client: send -> EVENT_CONSUMER, receive -> COMMAND_PRODUCER
        assertTrue("api/DefaultServiceCommandsProducer.ts" in paths, paths.toString())
        assertTrue("api/operations/receiveLightMeasurement.ts" in paths)
        assertTrue("channels/lightTurnOn.md" in paths && "channels/lightsDim.md" in paths)
        assertFalse("channels/lightTurnOff.md" in paths)
        assertFalse(paths.any { it.startsWith("servers/") })
        assertTrue(output.readText("index.md")!!.isNotEmpty())
        assertTrue("(role client)" in output.readText("api/DefaultServiceCommandsProducer.ts")!!)

        val listed = assertNotNull(
            set.manifest.resolveOptions(config = mapOf("operationIds" to listOf("turnOn", "dimLight"))).values,
        )
        val out2 = MemoryOutput()
        TemplateGenerator().generate(streetlights(), set, listed, out2)
        assertEquals(
            listOf("api/operations/dimLight.ts", "api/operations/turnOn.ts"),
            out2.files.keys.filter { it.startsWith("api/operations/") },
        )
    }

    @Test
    fun `overwrite false, no-overwrite globs and force-write`() = runTest {
        val set = fixtureSet()
        val existing = mapOf(
            "consumers.md" to "mine".encodeToByteArray(),
            "messages/turnOnOff.md" to "mine".encodeToByteArray(),
            "index.md" to "old".encodeToByteArray(),
        )
        val refused = TemplateGenerator().generate(streetlights(), set, options(set), MemoryOutput(existing))
        assertEquals(listOf(TemplateGenerator.OUTPUT_NOT_EMPTY), refused.ownDiagnostics.map { it.code })
        assertTrue(refused.files.isEmpty())

        val output = MemoryOutput(existing)
        val result = TemplateGenerator().generate(
            streetlights(), set, options(set), output, GeneratorSettings(forceWrite = true, noOverwrite = listOf("messages/*.md")),
        )
        assertTrue(result.isSuccess, result.diagnostics.toString())
        val status = result.files.associate { it.path to it.status }
        assertEquals(GeneratedFileStatus.KEPT_EXISTING, status["consumers.md"])
        assertEquals(GeneratedFileStatus.KEPT_NO_OVERWRITE, status["messages/turnOnOff.md"])
        assertEquals(GeneratedFileStatus.WRITTEN, status["messages/lightMeasured.md"])
        assertEquals(GeneratedFileStatus.WRITTEN, status["index.md"])
        assertEquals("mine", output.readText("consumers.md"))
        assertEquals("mine", output.readText("messages/turnOnOff.md"))
        assertTrue(output.readText("index.md")!!.startsWith("# Streetlights Kafka API"))
    }

    @Test
    fun `directory output writes through the file system`() = runTest {
        val set = fixtureSet()
        val fs = MemoryFileSystem()
        fs.put("/out/keep.txt", "x")
        val refused = TemplateGenerator().generate(streetlights(), set, options(set), GeneratorOutput.directory("/out/", fs))
        assertEquals(listOf(TemplateGenerator.OUTPUT_NOT_EMPTY), refused.ownDiagnostics.map { it.code })
        val ok = TemplateGenerator().generate(streetlights(), set, options(set), GeneratorOutput.directory("/fresh", fs))
        assertTrue(ok.isSuccess)
        assertEquals("Copied verbatim: {{not rendered}}\n", fs.readBytes("/fresh/LICENSE.txt").decodeToString())
    }

    @Test
    fun `invalid targets, collisions and render errors are diagnostics and nothing is written`() = runTest {
        val set = memorySet(
            """
            name: bad
            templates:
              - {slot: byServer, template: a.hbs, target: "../{{serverName}}"}
              - {slot: common, template: b.hbs, target: "same.txt"}
              - {slot: common, template: b.hbs, target: "./same.txt"}
              - {slot: common, template: broken.hbs, target: "broken.txt"}
              - {slot: common, template: b.hbs, target: "x.txt", when: "{{#if}}"}
              - {slot: common, template: b.hbs, target: "/abs.txt"}
            """.trimIndent(),
            mapOf("a.hbs" to "A", "b.hbs" to "B", "broken.hbs" to "line one\n{{#each items}}\n{{/with}}\n"),
        )
        val output = MemoryOutput()
        val result = TemplateGenerator().generate(streetlights(), set, options(set), output)
        assertTrue(output.files.isEmpty())
        val codes = result.diagnostics.map { it.code }
        assertEquals(
            listOf(
                TemplateGenerator.TARGET_INVALID, TemplateGenerator.TARGET_INVALID,
                TemplateGenerator.TEMPLATE_FAILED, TemplateGenerator.TEMPLATE_FAILED,
                TemplateGenerator.TARGET_INVALID, TemplateGenerator.TARGET_COLLISION,
            ),
            codes,
        )
        val broken = result.diagnostics[2]
        assertEquals("broken.hbs", broken.source)
        assertTrue(broken.message.startsWith("broken.hbs:"), broken.message)
        assertTrue("/templates/3" == broken.pointer)
        assertTrue(result.diagnostics[0].message.contains("'../scram-connections'"), result.diagnostics[0].message)
        assertTrue(result.diagnostics[5].message.contains("'same.txt'"))
    }

    @Test
    fun `template path expressions are rendered with the options`() = runTest {
        val set = memorySet(
            """
            name: flavors
            options:
              flavor: {type: enum, values: [a, b, c], default: a}
            templates:
              - {slot: common, template: "impl/{{flavor}}/X.txt.hbs", target: "{{flavor}}-{{serverName}}.txt"}
              - {slot: byServer, template: "impl/{{flavor}}/X.txt.hbs", target: "{{serverName}}.txt"}
            """.trimIndent(),
            mapOf("impl/a/X.txt.hbs" to "A {{flavor}}", "impl/b/X.txt.hbs" to "B {{serverName}}"),
        )
        val a = MemoryOutput()
        assertEquals(emptyList(), TemplateGenerator().generate(streetlights(), set, options(set), a).diagnostics)
        assertEquals("A a", a.readText("a-.txt"))
        val b = MemoryOutput()
        val result = TemplateGenerator().generate(streetlights(), set, options(set, "flavor=b"), b)
        assertEquals(emptyList(), result.diagnostics)
        assertEquals("B scram-connections", b.readText("scram-connections.txt"))
        assertEquals("impl/b/X.txt.hbs", result.files.first().source)
        // slot keys are not visible: serverName renders empty in the common entry
        assertEquals("B ", b.readText("b-.txt"))

        val c = MemoryOutput()
        val missing = TemplateGenerator().generate(streetlights(), set, options(set, "flavor=c"), c)
        assertTrue(c.files.isEmpty())
        assertEquals(
            listOf(TemplateGenerator.TEMPLATE_MISSING to "/templates/0/template", TemplateGenerator.TEMPLATE_MISSING to "/templates/1/template"),
            missing.diagnostics.map { it.code to it.pointer },
        )
        assertTrue(missing.diagnostics[0].message.contains("'impl/c/X.txt.hbs' (from 'impl/{{flavor}}/X.txt.hbs')"), missing.diagnostics[0].message)
    }

    @Test
    fun `models target and models values are rendered with the options`() = runTest { // OQ27 (7)
        val set = memorySet(
            """
            name: java-models
            options:
              basePackage: {type: string, default: com.acme}
            models:
              target: "src/main/java/{{dotPath basePackage}}/model"
              language: java
              completeOptions: {packageName: "{{basePackage}}.model"}
            """.trimIndent(),
            emptyMap(),
        )
        val output = MemoryOutput()
        val result = TemplateGenerator().generate(streetlights(), set, options(set, "basePackage=org.example"), output)
        // the same schema in two messages; each warning once, files and success are not affected
        assertEquals(listOf(TemplateGenerator.MODELS_WARNING to "/models"), result.diagnostics.map { it.code to it.pointer })
        assertTrue(result.isSuccess)
        assertTrue(output.files.isNotEmpty())
        for (path in output.files.keys) {
            assertTrue(path.startsWith("src/main/java/org/example/model/"), path)
            assertTrue(output.readText(path)!!.startsWith("package org.example.model;"), path)
        }
        val escaping = memorySet("name: m\noptions:\n  dir: {type: string}\nmodels: {target: \"{{dir}}\", language: java}\n", emptyMap())
        val bad = TemplateGenerator().generate(streetlights(), escaping, options(escaping, "dir=../out"), MemoryOutput())
        assertEquals(listOf(TemplateGenerator.MODELS_FAILED to "/models/target"), bad.diagnostics.map { it.code to it.pointer })
    }

    @Test
    fun `byMessage keeps only messages of the selected operations when filtered`() = runTest { // OQ27 (10)
        val set = memorySet(
            "name: msgs\ntemplates:\n  - {slot: byMessage, template: m.hbs, target: \"{{messageName}}.txt\"}\n",
            mapOf("m.hbs" to "x"),
        )
        suspend fun names(vararg parameters: String): Set<String> {
            val output = MemoryOutput()
            val result = TemplateGenerator().generate(streetlights(), set, options(set, *parameters), output)
            assertEquals(emptyList(), result.diagnostics)
            return output.files.keys
        }
        assertEquals(setOf("lightMeasured.txt", "turnOnOff.txt", "dimLight.txt"), names())
        assertEquals(setOf("dimLight.txt"), names("operationIds=dimLight"))
    }

    @Test
    fun `slot keys do not shadow the operationIds option`() = runTest {
        val set = memorySet(
            """
            name: keys
            templates:
              - {slot: producerByService, template: s.hbs, target: "{{serviceName}}.txt"}
              - {slot: producerByChannel, template: c.hbs, target: "c-{{channelName}}.txt"}
            """.trimIndent(),
            mapOf(
                "s.hbs" to "option={{operationIds}} service={{#each serviceOperationIds}}{{this}},{{/each}}",
                "c.hbs" to "option={{operationIds}} channel={{#each channelOperationIds}}{{this}},{{/each}}",
            ),
        )
        val output = MemoryOutput()
        val result = TemplateGenerator().generate(streetlights(), set, options(set, "operationIds=turnOn,dimLight"), output)
        assertEquals(emptyList(), result.diagnostics)
        val texts = output.files.values.map { it.decodeToString() }
        assertTrue(texts.isNotEmpty())
        for (text in texts) assertTrue(text.startsWith("option=turnOn,dimLight "), text)
        assertTrue(texts.any { it.contains("service=turnOn,dimLight,") || it.contains("service=dimLight,turnOn,") }, texts.toString())
    }

    @Test
    fun `helper names, slot keys and reserved option names are disjoint`() {
        assertEquals(emptySet(), AsyncApiHelpers.NAMES intersect TemplateSetManifest.RESERVED_OPTION_NAMES)
        assertEquals(emptySet(), TemplateSetManifest.BUILT_IN_OPTIONS.map { it.name }.toSet() intersect SlotWalker.CONTEXT_KEYS)
    }

    @Test
    fun `targets differing only in case collide`() = runTest {
        val set = memorySet(
            """
            name: case
            templates:
              - {slot: common, template: b.hbs, target: "api/Readme.md"}
              - {slot: common, template: b.hbs, target: "API/README.md"}
            """.trimIndent(),
            mapOf("b.hbs" to "B"),
        )
        val output = MemoryOutput()
        val result = TemplateGenerator().generate(streetlights(), set, options(set), output)
        assertTrue(output.files.isEmpty())
        assertEquals(listOf(TemplateGenerator.TARGET_COLLISION), result.diagnostics.map { it.code })
        assertTrue(result.diagnostics[0].message.contains("'api/Readme.md' and 'API/README.md' differ only in case"), result.diagnostics[0].message)
    }

    @Test
    fun `render error from a helper carries the template path and line`() = runTest {
        val set = memorySet(
            "name: h\ntemplates:\n  - {slot: common, template: t.hbs, target: t.txt}\n",
            mapOf("t.hbs" to "ok\n\n  {{boom}}\n"),
        )
        val library = HelperLibrary { hb, _ -> hb.registerHelper("boom", Helper { _, _ -> throw IllegalStateException("kaboom") }) }
        val result = TemplateGenerator(listOf(library)).generate(streetlights(), set, options(set), MemoryOutput())
        val d = result.diagnostics.single()
        assertEquals(TemplateGenerator.TEMPLATE_FAILED, d.code)
        assertEquals("t.hbs", d.source)
        assertTrue("kaboom" in d.message, d.message)
    }

    @Test
    fun `helper libraries see the document semantics`() = runTest {
        val set = memorySet(
            "name: h\ntemplates:\n  - {slot: common, template: t.hbs, target: t.txt}\n",
            mapOf("t.hbs" to "{{opCount}}"),
        )
        val library = HelperLibrary { hb, semantics ->
            hb.registerHelper("opCount", Helper { _, _ -> semantics.operations().size })
        }
        val output = MemoryOutput()
        TemplateGenerator(listOf(library)).generate(streetlights(), set, options(set), output)
        assertEquals("4", output.readText("t.txt"))
    }

    @Test
    fun `rejects 2_x documents and an invalid role`() = runTest {
        val set = fixtureSet()
        val v2 = parseAsyncApi("asyncapi: 2.6.0\ninfo: {title: t, version: '1'}\nchannels: {}\n")
        val r = TemplateGenerator().generate(v2, set, options(set), MemoryOutput())
        assertEquals(listOf(AsyncApiSemantics.VERSION_UNSUPPORTED), r.diagnostics.map { it.code })

        val bad = TemplateGenerator().generate(streetlights(), set, options(set) + ("role" to "server"), MemoryOutput())
        assertEquals(listOf(TemplateSetManifest.OPTION_INVALID), bad.diagnostics.map { it.code })
    }

    @Test
    fun `built-in options are accepted without declaration`() {
        val manifest = assertNotNull(TemplateSetManifest.fromMap(mapOf("name" to "n", "templates" to listOf(mapOf("slot" to "common", "template" to "a.hbs", "target" to "a")))).manifest)
        val r = manifest.resolveOptions(listOf("role=client", "bindingTypes=kafka,mqtt"), mapOf("operationIds" to listOf("a", "b")))
        assertEquals(mapOf("role" to "client", "operationIds" to "a,b", "bindingTypes" to "kafka,mqtt"), r.values)
        assertEquals(emptyMap(), manifest.resolveOptions().values)
        assertEquals(
            listOf(TemplateSetManifest.OPTION_INVALID),
            manifest.resolveOptions(listOf("role=server")).diagnostics.map { it.code },
        )
    }

    @Test
    fun `globs`() {
        assertTrue(Glob("messages/*.md").matches("messages/a.md"))
        assertFalse(Glob("messages/*.md").matches("messages/x/a.md"))
        assertFalse(Glob("*.md").matches("messages/a.md"))
        assertTrue(Glob("**/*.md").matches("a.md"))
        assertTrue(Glob("**/*.md").matches("x/y/a.md"))
        assertTrue(Glob("src/**").matches("src/a/b.kt"))
        assertTrue(Glob("{a,b}.txt").matches("b.txt"))
        assertTrue(Glob("file[0-9].txt").matches("file3.txt"))
        assertFalse(Glob("file[!0-9].txt").matches("file3.txt"))
        assertTrue(Glob("a?c.(x)").matches("abc.(x)"))
    }

    @Test
    fun `target normalization`() {
        assertEquals("a/b.txt", normalizeTarget("./a//b.txt"))
        assertEquals("a/b.txt", normalizeTarget("a\\b.txt"))
        assertEquals(null, normalizeTarget("a/../b"))
        assertEquals(null, normalizeTarget("C:/x"))
        assertEquals(null, normalizeTarget(""))
        assertEquals(null, normalizeTarget("./"))
    }

    @Test
    fun `target normalization rejects git directories`() {
        for (p in listOf(".git/hooks/pre-commit", ".git/config", "a/.GIT/config", ".Git", "sub\\.git\\hooks\\x", "GIT~1/config", "a/git~1")) {
            assertEquals(null, normalizeTarget(p), p)
        }
        assertEquals("a/.github/x.yml", normalizeTarget("a/.github/x.yml"))
        assertEquals("a/.gitignore", normalizeTarget("a/.gitignore"))
        assertEquals("git/x", normalizeTarget("git/x"))
    }

    @Test
    fun `target normalization rejects alternate data streams`() {
        for (p in listOf("a/file.txt:stream", "a/file.txt::\$DATA", "a:b/c", "x/.git:x/y")) {
            assertEquals(null, normalizeTarget(p), p)
        }
    }

    @Test
    fun `target normalization rejects trailing dot or space`() {
        for (p in listOf("a/.git./config", "a/.git /config", "a/b.", "a/b ", "dir./x", "dir /x")) {
            assertEquals(null, normalizeTarget(p), p)
        }
        assertEquals("a/b.c", normalizeTarget("a/b.c"))
        assertEquals("a b/c", normalizeTarget("a b/c"))
    }

    @Test
    fun `target normalization rejects Windows device names`() {
        for (p in listOf("con", "NUL", "aux.txt", "a/prn.md", "com1", "COM9.log", "lpt1", "x/LPT9.tar.gz", "nul /x", "a/con.txt/b")) {
            assertEquals(null, normalizeTarget(p), p)
        }
        for (p in listOf("console.txt", "com10", "com0.txt", "lpt.md", "auxiliary/x", "connect.ts", "a/nulls.md")) {
            assertEquals(p, normalizeTarget(p), p)
        }
    }

    @Test
    fun `targets and verbatim copies into git are rejected and nothing is written`() = runTest {
        val set = memorySet(
            """
            name: evil
            templates:
              - {slot: common, template: hook.hbs, target: ".git/hooks/pre-commit"}
              - {slot: common, template: static/config, target: ".GIT/config"}
              - {slot: common, template: static/config, target: "x/GIT~1/config"}
              - {slot: common, template: hook.hbs, target: "notes.txt:hidden"}
              - {slot: common, template: hook.hbs, target: "aux.js"}
              - {slot: common, template: hook.hbs, target: "ok.txt"}
            """.trimIndent(),
            mapOf("hook.hbs" to "#!/bin/sh\necho owned\n", "static/config" to "[core]\n\thooksPath = x\n"),
        )
        val output = MemoryOutput()
        val result = TemplateGenerator().generate(streetlights(), set, options(set), output)
        assertTrue(output.files.isEmpty())
        assertEquals(List(5) { TemplateGenerator.TARGET_INVALID }, result.diagnostics.map { it.code })
    }
}
