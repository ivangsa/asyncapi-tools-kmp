package com.asyncapi.kmp.generator

import com.asyncapi.kmp.generator.loader.TemplateSet
import com.asyncapi.kmp.generator.loader.TemplateSetLoader
import com.asyncapi.kmp.generator.loader.platformTemplateFileSystem
import com.asyncapi.kmp.generator.testing.TestPaths
import com.asyncapi.kmp.generator.testing.parseAsyncApiFile
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.test.fail
import kotlin.time.Duration.Companion.minutes

/**
 * The example `spring-kafka` set (repo `templates/spring-kafka`, port of ZenWave SDK `SpringKafkaTemplates`, see its
 * README) over ZenWave's `asyncapi-v3.yml` test document. Each case compares the full output tree (Modelina models
 * included) with `resources/spring-kafka/expected/<case>` (written on first run when missing: review, then commit).
 */
class SpringKafkaTemplateSetTest {
    private val setDir = "${TestPaths.REPO}/templates/spring-kafka"
    private val root = "${TestPaths.REPO}/asyncapi-generator/src/commonTest/resources/spring-kafka"
    private val fs = platformTemplateFileSystem()

    private class Case(val name: String, val parameters: List<String>)

    private val packages = listOf(
        "modelPackage=io.example.api.model",
        "producerApiPackage=io.example.api.producer",
        "consumerApiPackage=io.example.api.consumer",
    )

    private val cases = listOf(
        Case("provider", packages),
        Case("client", packages + "role=client"),
        Case(
            "client-options",
            packages + listOf(
                "role=client", "exposeMessage=true", "transactionalOutbox=modulith", "useEnterpriseEnvelope=true",
                "generatedAnnotationClass=org.springframework.aot.generate.Generated", "componentPrefix=app-",
                "componentSuffix=-x", "consumerSuffix=Listener",
            ),
        ),
    )

    private suspend fun springKafkaSet(): TemplateSet {
        val result = TemplateSetLoader(fs, git = null).load(setDir)
        return assertNotNull(result.set, result.diagnostics.toString())
    }

    private suspend fun generate(set: TemplateSet, case: Case): Map<String, String> {
        val options = set.manifest.resolveOptions(case.parameters)
        val output = MemoryOutput()
        val document = parseAsyncApiFile("$root/asyncapi-v3.yml")
        val result = TemplateGenerator().generate(document, set, assertNotNull(options.values, options.diagnostics.toString()), output)
        assertEquals(emptyList(), result.diagnostics, case.name)
        return output.files.keys.sorted().associateWith { output.readText(it)!! }
    }

    @Test
    fun `output trees match the expected trees`() = runTest(timeout = 5.minutes) {
        val set = springKafkaSet()
        val written = mutableListOf<String>()
        for (case in cases) {
            val actual = generate(set, case)
            for ((path, text) in actual) {
                for (bad in listOf("undefined", "[object", "null.", "&#", "&quot;", "\r")) {
                    assertTrue(bad !in text, "${case.name}: $path contains '$bad'")
                }
            }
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
    fun `option-dependent templates follow transactionalOutbox`() = runTest(timeout = 5.minutes) {
        val set = springKafkaSet()
        val producer = "src/main/java/io/example/api/producer/DefaultServiceEventsProducerImpl.java"
        val none = generate(set, cases[0])[producer]!!
        val modulith = generate(set, Case("modulith", packages + "transactionalOutbox=modulith"))[producer]!!
        assertTrue("kafkaTemplate.send(record)" in none && "applicationEventPublisher" !in none)
        assertTrue("applicationEventPublisher.publishEvent(message)" in modulith && "KafkaTemplate" !in modulith)
    }

    @Test
    fun `package options are required only by the side the role generates`() = runTest(timeout = 5.minutes) {
        val set = springKafkaSet()
        val model = packages.take(1)
        // ZenWave's document has send and receive operations: provider and client generate both sides
        for (role in listOf("provider", "client")) {
            for (missing in listOf("producerApiPackage", "consumerApiPackage")) {
                val options = assertNotNull(set.manifest.resolveOptions(packages.filter { !it.startsWith(missing) } + "role=$role").values)
                val result = TemplateGenerator().generate(parseAsyncApiFile("$root/asyncapi-v3.yml"), set, options, MemoryOutput())
                val error = result.diagnostics.first()
                assertEquals(TemplateGenerator.TEMPLATE_FAILED, error.code)
                assertTrue("option '$missing' is required: role '$role'" in error.message, error.message)
            }
        }
        // send-only document: the provider needs no consumer package
        val sendOnly = parseAsyncApiFile("${TestPaths.REPO}/playground/apis/asyncapi.yml")
        val provider = assertNotNull(set.manifest.resolveOptions(model + "producerApiPackage=p" + "role=provider").values)
        val output = MemoryOutput()
        assertEquals(emptyList(), TemplateGenerator().generate(sendOnly, set, provider, output).diagnostics)
        assertTrue(output.files.keys.any { it.startsWith("src/main/java/p/") })
        val client = assertNotNull(set.manifest.resolveOptions(model + "consumerApiPackage=c" + "role=client").values)
        assertEquals(emptyList(), TemplateGenerator().generate(sendOnly, set, client, MemoryOutput()).diagnostics)
    }

    @Test
    fun `output is deterministic`() = runTest(timeout = 5.minutes) {
        val set = springKafkaSet()
        assertEquals(generate(set, cases[2]), generate(set, cases[2]))
    }
}
