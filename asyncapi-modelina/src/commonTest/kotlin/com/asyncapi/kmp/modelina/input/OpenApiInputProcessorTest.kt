package com.asyncapi.kmp.modelina.input

import com.asyncapi.kmp.modelina.interpreter.arr
import com.asyncapi.kmp.modelina.interpreter.obj
import com.asyncapi.kmp.modelina.metamodel.ObjectModel
import com.asyncapi.kmp.modelina.metamodel.OpenApiOptions
import com.asyncapi.kmp.modelina.metamodel.ProcessorOptions
import com.asyncapi.kmp.modelina.metamodel.StringModel
import com.asyncapi.kmp.modelina.testing.MockLogger
import com.asyncapi.kmp.modelina.testing.SnapFile
import com.asyncapi.kmp.modelina.testing.TestPaths
import com.asyncapi.kmp.modelina.testing.readJsonFile
import com.asyncapi.kmp.modelina.testing.toPlain
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

// Upstream: test/processors/OpenAPIInputProcessor.spec.ts (+ test/models/OpenAPIV3Schema.spec.ts, dropped: D21).
// The upstream process() tests mock the interpreter and snapshot the InputMetaModel of mocks (internal structure,
// D20) and the `convertToInternalSchema` spy calls: ported as "the real models are named like the spy calls"
// (names read from the .snap). Dropped: OpenAPIV3Schema.spec.ts (11 tests of the `toSchema` class copy; no schema
// classes, D21).
class OpenApiInputProcessorTest {
    private val processor = OpenApiInputProcessor()

    private fun fixture(name: String): Any? =
        readJsonFile("${TestPaths.UPSTREAM_TEST}/processors/OpenAPIInputProcessor/$name").toPlain()

    private fun calledNames(key: String): List<String> = schemaNamesOf(
        SnapFile.upstream("processors/__snapshots__/OpenAPIInputProcessor.spec.ts.snap")["OpenAPIInputProcessor process() $key 2"],
    )

    // shouldProcess()

    @Test
    fun `should be able to process OpenAPI 3_0_x and 3_1_0 documents`() {
        // upstream: one test per version 3.0.0, 3.0.1, 3.0.2, 3.0.3, 3.1.0
        for (version in listOf("3.0.0", "3.0.1", "3.0.2", "3.0.3", "3.1.0")) {
            assertTrue(processor.shouldProcess(obj("openapi" to version)), version)
        }
    }

    @Test
    fun `should not be able to process other OpenAPI docs`() {
        assertFalse(processor.shouldProcess(obj("openapi" to "1.0")))
    }

    @Test
    fun `should not be able to process document without OpenAPI version`() {
        assertFalse(processor.shouldProcess(obj()))
    }

    // tryGetVersionOfDocument()

    @Test
    fun `should be able to find OpenAPI version from object`() {
        assertEquals("3.0.3", processor.tryGetVersionOfDocument(fixture("basic.json")))
    }

    @Test
    fun `should not be able to find OpenAPI version if not present`() {
        assertNull(processor.tryGetVersionOfDocument(obj()))
    }

    // process()

    @Test
    fun `should throw error when trying to process wrong schema`() = runTest {
        val e = assertFailsWith<IllegalArgumentException> { processor.processResolvingRefs(obj()) }
        assertEquals("Input is not a OpenAPI document so it cannot be processed.", e.message)
        assertFailsWith<IllegalArgumentException> { processor.process(obj()) }
    }

    @Test
    fun `should process the OpenAPI document accurately`() = runTest {
        val doc = fixture("basic.json")
        val logger = MockLogger()
        val inputModel = processor.processResolvingRefs(doc, ProcessorOptions(logger = logger))
        assertSame(doc, inputModel.originalInput)
        assertEquals(calledNames("should process the OpenAPI document accurately").distinct(), inputModel.models.keys.toList())
        logger.debugMock.assertCalledWith("Processing input as an OpenAPI document")
    }

    @Test
    fun `should process the OpenAPI document with no paths`() = runTest {
        val inputModel = processor.processResolvingRefs(
            fixture("no_paths.json"),
            ProcessorOptions(openapi = OpenApiOptions(includeComponentSchemas = true)),
        )
        assertEquals(calledNames("should process the OpenAPI document with no paths"), inputModel.models.keys.toList())
        // without the option, no model
        assertTrue(processor.processResolvingRefs(fixture("no_paths.json")).models.isEmpty())
    }

    @Test
    fun `should include schema for parameters`() {
        val doc = obj(
            "openapi" to "3.0.3",
            "info" to obj(),
            "paths" to obj(
                "/test" to obj(
                    "parameters" to arr(obj("name" to "path_parameter", "in" to "header", "schema" to obj("type" to "string"))),
                    "get" to obj(
                        "parameters" to arr(obj("name" to "operation_parameter", "in" to "query", "schema" to obj("type" to "string"))),
                        "responses" to obj("204" to obj()),
                    ),
                ),
            ),
        )
        val models = processor.process(doc).models
        assertEquals(listOf("test_get_parameters_query_operation_parameter", "test_parameters_header_path_parameter"), models.keys.toList())
        models.values.forEach { assertIs<StringModel>(it) }
    }

    @Test
    fun `should be able to use $ref when circular`() = runTest {
        val inputModel = processor.processResolvingRefs(fixture("references_circular.json"))
        assertEquals(calledNames("should be able to use \$ref when circular"), inputModel.models.keys.toList())
        for (model in inputModel.models.values) {
            val objectModel = assertIs<ObjectModel>(model)
            // the root is a named copy; `loop` refers to the original schema (reflectSchemaNames short-circuit), which loops onto itself
            val loop = assertIs<ObjectModel>(objectModel.properties["loop"]?.property)
            assertSame(loop, loop.properties["loop"]?.property)
        }
    }

    // Port-specific (D5, D8): sync process takes dereferenced documents only.

    @Test
    fun `sync process throws on unresolved refs`() {
        val e = assertFailsWith<UnresolvedRefException> { processor.process(fixture("references_circular.json")) }
        assertEquals("#/components/ApiResponse", e.ref)
    }

    @Test
    fun `should warn when overwriting a model with the same name`() {
        fun pathItem() = obj(
            "get" to obj(
                "responses" to obj(
                    "200" to obj("content" to obj("application/json" to obj("schema" to obj("title" to "Same", "type" to "string")))),
                ),
            ),
        )
        val logger = MockLogger()
        val models = processor.process(obj("openapi" to "3.0.3", "paths" to obj("/a" to pathItem(), "/b" to pathItem())), ProcessorOptions(logger = logger)).models
        assertEquals(listOf("Same"), models.keys.toList())
        logger.warnMock.assertCalledTimes(1)
        logger.warnMock.assertCalledWith(
            "Overwriting existing model with name Same, are there two models with the same name present? Overwriting the old model.",
            "Same",
        )
    }
}

/** Schema names passed to upstream `convertToInternalSchema` (second element of each recorded call). */
internal fun schemaNamesOf(snapshot: String): List<String> =
    Regex("^ {4}\"(.*)\",$", RegexOption.MULTILINE).findAll(snapshot).map { it.groupValues[1] }.toList()
