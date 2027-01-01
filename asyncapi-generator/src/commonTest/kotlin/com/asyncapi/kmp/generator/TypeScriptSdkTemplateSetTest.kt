package com.asyncapi.kmp.generator

import com.asyncapi.kmp.generator.loader.TemplateSet
import com.asyncapi.kmp.generator.loader.TemplateSetLoader
import com.asyncapi.kmp.generator.loader.platformTemplateFileSystem
import com.asyncapi.kmp.generator.testing.CORPUS
import com.asyncapi.kmp.generator.testing.TestPaths
import com.asyncapi.kmp.generator.testing.ownDiagnostics
import com.asyncapi.kmp.generator.testing.parseAsyncApiFile
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.test.fail
import kotlin.time.Duration.Companion.minutes

/**
 * G.008: the example `typescript-sdk` set (`resources/template-sets/typescript-sdk`, see its README) end to end through
 * [TemplateGenerator] on AsyncAPI 3 documents, both roles and filters. Each case compares the full output tree with
 * `resources/template-sets/expected/<case>` (written on first run when missing: review, then commit), and checks
 * that every relative import resolves to a generated file and that no `undefined` / `[object` text leaks.
 */
class TypeScriptSdkTemplateSetTest {
    private val root = "${TestPaths.REPO}/asyncapi-generator/src/commonTest/resources/template-sets"
    private val fs = platformTemplateFileSystem()

    private suspend fun sdkSet(): TemplateSet {
        val result = TemplateSetLoader(fs, git = null).load("$root/typescript-sdk")
        return assertNotNull(result.set, result.diagnostics.toString())
    }

    private class Case(val name: String, val document: String, val parameters: List<String>)

    private val cases = listOf(
        Case("streetlights-kafka-provider", "$CORPUS/streetlights-kafka.yml", emptyList()),
        Case("streetlights-kafka-client", "$CORPUS/streetlights-kafka.yml", listOf("role=client", "excludeOperationIds=turnOff")),
        Case("kraken-provider", "$CORPUS/kraken-websocket-request-reply-multiple-channels.yml", emptyList()),
        Case("kraken-client", "$CORPUS/kraken-websocket-request-reply-multiple-channels.yml", listOf("role=client")),
        Case("customer-orders-provider", "$root/inputs/customer-orders.yml", emptyList()),
        Case(
            "customer-orders-client",
            "$root/inputs/customer-orders.yml",
            listOf("role=client", "bindingTypes=kafka", "inMemory=false", "docComments=false", "implStub=log", "sdkName=Orders SDK"),
        ),
        Case("comments-service-provider", "$CORPUS/social-media/comments-service/asyncapi.yaml", emptyList()),
    )

    private suspend fun generate(set: TemplateSet, case: Case): MemoryOutput {
        val options = set.manifest.resolveOptions(case.parameters)
        val output = MemoryOutput()
        val result = TemplateGenerator().generate(parseAsyncApiFile(case.document), set, assertNotNull(options.values, options.diagnostics.toString()), output)
        assertEquals(emptyList(), result.ownDiagnostics, case.name)
        return output
    }

    @Test
    fun `output trees match the expected trees`() = runTest(timeout = 5.minutes) {
        val set = sdkSet()
        val written = mutableListOf<String>()
        for (case in cases) {
            val output = generate(set, case)
            val actual = output.files.keys.sorted().associateWith { output.readText(it)!! }
            checkSensible(case.name, actual)
            val expectedDir = "$root/expected/${case.name}"
            if (!fs.exists(expectedDir)) {
                for ((path, text) in actual) fs.writeBytes("$expectedDir/$path", text.encodeToByteArray())
                written += expectedDir
                continue
            }
            assertEquals(fs.listFiles(expectedDir), actual.keys.toList(), case.name)
            for ((path, text) in actual) assertEquals(fs.readBytes("$expectedDir/$path").decodeToString(), text, "${case.name}: $path")
        }
        if (written.isNotEmpty()) fail("expected trees written: $written: review and commit them")
    }

    @Test
    fun `output is deterministic`() = runTest(timeout = 5.minutes) {
        val set = sdkSet()
        for (case in cases.filter { it.name.startsWith("kraken") || it.name.startsWith("customer") }) {
            val a = generate(set, case).files.mapValues { it.value.decodeToString() }
            val b = generate(set, case).files.mapValues { it.value.decodeToString() }
            assertEquals(a, b, case.name)
        }
    }

    @Test
    fun `role and filters select the services`() = runTest(timeout = 5.minutes) {
        val set = sdkSet()
        val provider = generate(set, cases.first { it.name == "customer-orders-provider" }).files.keys
        // provider: send -> EventsProducer, receive -> CommandsConsumer; one Service per tag
        assertTrue("api/CustomerEventsProducer.ts" in provider, provider.toString())
        assertTrue("api/CustomerOrderEventsProducer.ts" in provider)
        assertTrue("api/CustomerCommandsConsumer.ts" in provider && "src/CustomerCommandsConsumerImpl.ts" in provider)
        // client + bindingTypes=kafka: only onOrderPlaced (kafka binding) -> EventsConsumer; inMemory=false
        val client = generate(set, cases.first { it.name == "customer-orders-client" }).files.keys
        assertEquals(
            listOf("api/CustomerOrderEventsConsumer.ts", "api/CustomerOrderEventsConsumerAdapter.ts", "api/operations/onOrderPlaced.ts"),
            client.filter { it.startsWith("api/") && it != "api/transport.ts" && it != "api/index.ts" && it != "api/consumers.ts" && !it.startsWith("api/headers/") }.sorted(),
        )
        assertTrue(client.none { "InMemory" in it || "Producer" in it }, client.toString())
    }

    @Test
    fun `user-editable implementation is never overwritten`() = runTest(timeout = 5.minutes) {
        val set = sdkSet()
        val case = cases.first { it.name == "customer-orders-provider" }
        val mine = "// my implementation\n"
        val output = MemoryOutput(mapOf("src/CustomerCommandsConsumerImpl.ts" to mine.encodeToByteArray()))
        val options = assertNotNull(set.manifest.resolveOptions(case.parameters).values)
        val result = TemplateGenerator().generate(parseAsyncApiFile(case.document), set, options, output, GeneratorSettings(forceWrite = true))
        assertTrue(result.isSuccess, result.diagnostics.toString())
        val status = result.files.associate { it.path to it.status }
        assertEquals(GeneratedFileStatus.KEPT_EXISTING, status["src/CustomerCommandsConsumerImpl.ts"])
        assertEquals(GeneratedFileStatus.WRITTEN, status["api/CustomerCommandsConsumer.ts"])
        assertEquals(mine, output.readText("src/CustomerCommandsConsumerImpl.ts"))
    }

    /** No leaked `undefined`/`[object`, no HTML entities, LF only, every relative `.ts` import resolves in the tree. */
    private fun checkSensible(case: String, files: Map<String, String>) {
        for ((path, text) in files) {
            for (bad in listOf("undefined", "[object", "&#", "&amp;", "&lt;", "&gt;", "&quot;", "\r")) {
                assertTrue(bad !in text, "$case: $path contains '$bad'")
            }
            if (!path.endsWith(".ts")) continue
            for (match in IMPORT.findAll(text)) {
                val target = resolve(path, match.groupValues[1]) + ".ts"
                assertTrue(target in files, "$case: $path imports '${match.groupValues[1]}' but $target is not generated")
            }
        }
    }

    private fun resolve(from: String, relative: String): String {
        val parts = from.split('/').dropLast(1).toMutableList()
        for (segment in relative.split('/')) {
            when (segment) {
                "." -> Unit
                ".." -> parts.removeAt(parts.lastIndex)
                else -> parts += segment
            }
        }
        return parts.joinToString("/")
    }

    private companion object {
        val IMPORT = Regex("""from '(\.{1,2}/[^']+)'""")
    }
}
