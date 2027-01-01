package com.asyncapi.kmp.generator

import com.asyncapi.kmp.generator.loader.TemplateSet
import com.asyncapi.kmp.generator.loader.TemplateSetLoader
import com.asyncapi.kmp.generator.loader.platformTemplateFileSystem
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
 * The example `spring` set (repo `asyncapi-generator-templates/spring`, port of ZenWave SDK `SpringKafkaTemplates` /
 * `SpringCloudStreamTemplates`, see its README) over ZenWave's `asyncapi-v3.yml` test document. Each case compares the
 * full output tree (Modelina models included) with `resources/spring/expected/<flavor>/<case>` (written on first run
 * when missing: review, then commit).
 */
class SpringTemplateSetTest {
    private val setDir = "${TestPaths.REPO}/asyncapi-generator-templates/spring"
    private val root = "${TestPaths.REPO}/asyncapi-generator/src/commonTest/resources/spring"
    private val fs = platformTemplateFileSystem()

    private class Case(
        val name: String,
        val parameters: List<String>,
        val flavor: String = "spring-kafka",
        val document: String = "asyncapi-v3.yml",
    ) {
        val dir: String get() = "$flavor/$name"
    }

    private val packages = listOf(
        "modelPackage=io.example.api.model",
        "producerApiPackage=io.example.api.producer",
        "consumerApiPackage=io.example.api.consumer",
    )

    private val clientOptions = packages + listOf(
        "role=client", "exposeMessage=true", "transactionalOutbox=modulith", "useEnterpriseEnvelope=true",
        "generatedAnnotationClass=org.springframework.aot.generate.Generated", "componentPrefix=app-",
        "componentSuffix=-x", "consumerSuffix=Listener",
    )

    private val cases = listOf("spring-kafka", "spring-cloud-stream").flatMap { flavor ->
        listOf(
            Case("provider", packages, flavor),
            Case("client", packages + "role=client", flavor),
            Case("client-options", clientOptions, flavor),
            // no modelPackage: the Avro tooling generates the classes
            Case("avro", packages.drop(1), flavor, "asyncapi-avro.yml"),
        )
    }

    private suspend fun javaSet(): TemplateSet {
        val result = TemplateSetLoader(fs, git = null).load(setDir)
        return assertNotNull(result.set, result.diagnostics.toString())
    }

    private suspend fun generate(set: TemplateSet, case: Case): Map<String, String> {
        val options = set.manifest.resolveOptions(case.parameters + "flavor=${case.flavor}")
        val output = MemoryOutput()
        val document = parseAsyncApiFile("$root/${case.document}")
        val result = TemplateGenerator().generate(document, set, assertNotNull(options.values, options.diagnostics.toString()), output)
        assertEquals(emptyList(), result.ownDiagnostics, case.dir)
        return output.files.keys.sorted().associateWith { output.readText(it)!! }
    }

    @Test
    fun `output trees match the expected trees`() = runTest(timeout = 5.minutes) {
        val set = javaSet()
        val written = mutableListOf<String>()
        for (case in cases) {
            val actual = generate(set, case)
            for ((path, text) in actual) {
                for (bad in listOf("undefined", "[object", "null.", "&#", "&quot;", "\r")) {
                    assertTrue(bad !in text, "${case.dir}: $path contains '$bad'")
                }
            }
            val expectedDir = "$root/expected/${case.dir}"
            if (!fs.exists(expectedDir)) {
                for ((path, text) in actual) fs.writeBytes("$expectedDir/$path", text.encodeToByteArray())
                written += expectedDir
                continue
            }
            assertEquals(fs.listFiles(expectedDir), actual.keys.toList(), case.dir)
            for ((path, text) in actual) assertEquals(fs.readBytes("$expectedDir/$path").decodeToString(), text, "${case.dir}: $path")
        }
        if (written.isNotEmpty()) fail("expected trees written: $written: review and commit them")
    }

    @Test
    fun `option-dependent templates follow flavor and transactionalOutbox`() = runTest(timeout = 5.minutes) {
        val set = javaSet()
        val producer = "src/main/java/io/example/api/producer/DefaultServiceEventsProducerImpl.java"
        val none = generate(set, cases[0])[producer]!!
        val scs = generate(set, Case("provider", packages, "spring-cloud-stream"))[producer]!!
        val modulith = generate(set, Case("modulith", packages + "transactionalOutbox=modulith"))[producer]!!
        val scsModulith = generate(set, Case("modulith", packages + "transactionalOutbox=modulith", "spring-cloud-stream"))[producer]!!
        assertTrue("kafkaTemplate.send(record)" in none && "applicationEventPublisher" !in none)
        assertTrue("streamBridge.send(" in scs && "KafkaTemplate" !in scs)
        assertTrue("applicationEventPublisher.publishEvent(message)" in modulith && "KafkaTemplate" !in modulith)
        assertEquals(modulith, scsModulith)
    }

    @Test
    fun `package options are required only by the side the role generates`() = runTest(timeout = 5.minutes) {
        val set = javaSet()
        val model = packages.take(1)
        // ZenWave's document has send and receive operations: provider and client generate both sides
        for (role in listOf("provider", "client")) {
            for (missing in listOf("producerApiPackage", "consumerApiPackage")) {
                val options = assertNotNull(set.manifest.resolveOptions(packages.filter { !it.startsWith(missing) } + "role=$role").values)
                val result = TemplateGenerator().generate(parseAsyncApiFile("$root/asyncapi-v3.yml"), set, options, MemoryOutput())
                val error = result.ownDiagnostics.first()
                assertEquals(TemplateGenerator.TEMPLATE_FAILED, error.code)
                assertTrue("option '$missing' is required: role '$role'" in error.message, error.message)
            }
        }
        // send-only document: the provider needs no consumer package
        val sendOnly = parseAsyncApiFile("${TestPaths.REPO}/playground/spring/apis/asyncapi.yml")
        val provider = assertNotNull(set.manifest.resolveOptions(model + "producerApiPackage=p" + "role=provider").values)
        val output = MemoryOutput()
        assertEquals(emptyList(), TemplateGenerator().generate(sendOnly, set, provider, output).ownDiagnostics)
        assertTrue(output.files.keys.any { it.startsWith("src/main/java/p/") })
        val client = assertNotNull(set.manifest.resolveOptions(model + "consumerApiPackage=c" + "role=client").values)
        assertEquals(emptyList(), TemplateGenerator().generate(sendOnly, set, client, MemoryOutput()).ownDiagnostics)
    }

    @Test
    fun `Avro payloads use the classes of the Avro tooling, next to Modelina models`() = runTest(timeout = 5.minutes) {
        val files = generate(javaSet(), Case("mixed", packages, document = "asyncapi-avro-and-json.yml"))
        val producer = files["src/main/java/io/example/api/producer/DefaultServiceEventsProducer.java"]!!
        assertTrue("import io.example.api.model.*;\nimport io.example.orders.avro.OrderPlaced;\n" in producer, producer)
        assertTrue("(OrderPlaced payload" in producer && "(OrderNoted payload" in producer, producer)
        val models = files.keys.filter { "/model/" in it }
        assertTrue(models.any { it.endsWith("/OrderNoted.java") } && models.none { "OrderPlaced" in it }, models.toString())
    }

    @Test
    fun `modelPackage is required when Modelina generates a payload`() = runTest(timeout = 5.minutes) {
        val set = javaSet()
        val options = assertNotNull(set.manifest.resolveOptions(packages.drop(1)).values)
        val document = parseAsyncApiFile("$root/asyncapi-avro-and-json.yml")
        val result = TemplateGenerator().generate(document, set, options, MemoryOutput())
        assertTrue(result.diagnostics.any { "option 'modelPackage' is required" in it.message }, result.diagnostics.toString())
    }

    @Test
    fun `output is deterministic`() = runTest(timeout = 5.minutes) {
        val set = javaSet()
        assertEquals(generate(set, cases[6]), generate(set, cases[6]))
    }
}
