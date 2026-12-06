package com.asyncapi.kmp.modelina.input

import com.asyncapi.kmp.modelina.interpreter.arr
import com.asyncapi.kmp.modelina.interpreter.obj
import com.asyncapi.kmp.modelina.metamodel.ObjectModel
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

// Upstream: test/processors/SwaggerInputProcessor.spec.ts (+ test/models/SwaggerV2Schema.spec.ts, dropped: D21).
// process() tests: mocked meta models + InputMetaModel snapshot (internal structure, D20) → real models named like
// the `convertToInternalSchema` spy calls (names read from the .snap). Dropped: SwaggerV2Schema.spec.ts (9 tests of
// the `toSchema` class copy; no schema classes, D21).
class SwaggerInputProcessorTest {
    private val processor = SwaggerInputProcessor()

    private fun fixture(name: String): Any? =
        readJsonFile("${TestPaths.UPSTREAM_TEST}/processors/SwaggerInputProcessor/$name").toPlain()

    private fun calledNames(key: String): List<String> = schemaNamesOf(
        SnapFile.upstream("processors/__snapshots__/SwaggerInputProcessor.spec.ts.snap")["SwaggerInputProcessor process() $key 2"],
    )

    // shouldProcess()

    @Test
    fun `should be able to process Swagger 2_0`() {
        assertTrue(processor.shouldProcess(obj("swagger" to "2.0")))
    }

    @Test
    fun `should not be able to process other swagger docs`() {
        assertFalse(processor.shouldProcess(obj("swagger" to "1.0")))
    }

    @Test
    fun `should not be able to process document without swagger version`() {
        assertFalse(processor.shouldProcess(obj()))
    }

    // tryGetVersionOfDocument()

    @Test
    fun `should be able to find Swagger version from object`() {
        assertEquals("2.0", processor.tryGetVersionOfDocument(fixture("basic.json")))
    }

    @Test
    fun `should not be able to find Swagger version if not present`() {
        assertNull(processor.tryGetVersionOfDocument(obj()))
    }

    // process()

    @Test
    fun `should throw error when trying to process wrong schema`() = runTest {
        val e = assertFailsWith<IllegalArgumentException> { processor.processResolvingRefs(obj()) }
        assertEquals("Input is not a Swagger document so it cannot be processed.", e.message)
        assertFailsWith<IllegalArgumentException> { processor.process(obj()) }
    }

    @Test
    fun `should process the swagger document accurately`() = runTest {
        val doc = fixture("basic.json")
        val logger = MockLogger()
        val inputModel = processor.processResolvingRefs(doc, ProcessorOptions(logger = logger))
        assertSame(doc, inputModel.originalInput)
        assertEquals(calledNames("should process the swagger document accurately"), inputModel.models.keys.toList())
        logger.debugMock.assertCalledWith("Processing input as a Swagger document")
    }

    @Test
    fun `should be able to use $ref when circular`() = runTest {
        val inputModel = processor.processResolvingRefs(fixture("references_circular.json"))
        assertEquals(calledNames("should be able to use \$ref when circular"), inputModel.models.keys.toList())
        val model = assertIs<ObjectModel>(inputModel.models.values.single())
        // the root is a named copy; `loop` refers to the original schema (reflectSchemaNames short-circuit), which loops onto itself
        val loop = assertIs<ObjectModel>(model.properties["loop"]?.property)
        assertSame(loop, loop.properties["loop"]?.property)
    }

    // Port-specific

    @Test
    fun `should include delete operations`() {
        // QUIRK Q40 (fixed): upstream skips `delete`
        fun operation(type: String) = obj(
            "parameters" to arr(obj("in" to "body", "name" to "body", "schema" to obj("type" to type))),
            "responses" to obj("200" to obj("schema" to obj("type" to type))),
        )
        val doc = obj("swagger" to "2.0", "paths" to obj("/test" to obj("delete" to operation("string"), "get" to operation("string"))))
        val models = processor.process(doc).models
        assertEquals(listOf("test_get_200", "test_get_body", "test_delete_200", "test_delete_body"), models.keys.toList())
        models.values.forEach { assertIs<StringModel>(it) }
    }

    @Test
    fun `sync process throws on unresolved refs`() {
        val e = assertFailsWith<UnresolvedRefException> { processor.process(fixture("references_circular.json")) }
        assertTrue(e.ref.startsWith("#/definitions/"), e.ref)
    }
}
