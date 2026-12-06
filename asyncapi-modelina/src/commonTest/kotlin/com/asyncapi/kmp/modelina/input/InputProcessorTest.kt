package com.asyncapi.kmp.modelina.input

import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import com.asyncapi.kmp.modelina.metamodel.ObjectModel
import com.asyncapi.kmp.modelina.metamodel.ProcessorOptions
import com.asyncapi.kmp.modelina.metamodel.StringModel
import com.asyncapi.kmp.modelina.testing.MockFn
import com.asyncapi.kmp.modelina.testing.TestPaths
import com.asyncapi.kmp.modelina.testing.readJsonFile
import com.asyncapi.kmp.modelina.testing.toPlain
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.assertIs
import kotlin.test.assertSame
import kotlin.test.assertTrue

// Upstream: test/processors/InputProcessor.spec.ts
// Adapted: `setProcessor`/`getProcessors` map → constructor list + default (D20). Routing tests use recording
// processors that accept the input; Swagger/OpenAPI also end to end.
// Dropped: `should throw error when no default processor found` (the default processor is non-null by type).
class InputProcessorTest {
    /** Records `shouldProcess`/`process` calls (upstream `jest.spyOn`); delegates to [delegate] when given. */
    private class RecordingProcessor(
        private val accepts: Boolean = true,
        private val delegate: AbstractInputProcessor? = null,
    ) : AbstractInputProcessor() {
        val shouldProcessMock = MockFn()
        val processMock = MockFn()
        val result = InputMetaModel()

        override fun shouldProcess(input: Any?): Boolean {
            shouldProcessMock.record(input)
            return delegate?.shouldProcess(input) ?: accepts
        }

        override fun process(input: Any?, options: ProcessorOptions?): InputMetaModel {
            processMock.record(input, options)
            return delegate?.process(input, options) ?: result
        }
    }

    private fun draft7(): Any? = readJsonFile("${TestPaths.UPSTREAM_TEST}/processors/JsonSchemaInputProcessor/draft-7.json").toPlain()

    @Test
    fun `should add processor to map`() {
        val testProcessor = RecordingProcessor()
        val processor = InputProcessor(processors = listOf(testProcessor))
        assertSame(testProcessor, processor.processors.single())
        assertSame(testProcessor.result, processor.process(draft7()))
    }

    @Test
    fun `overwriting processor should use new and not old`() {
        val testProcessor = RecordingProcessor()
        val processor = InputProcessor(defaultProcessor = testProcessor)
        assertSame(testProcessor, processor.defaultProcessor)
        assertSame(testProcessor.result, processor.process(draft7()))
    }

    @Test
    fun `should use JSON Schema as default processor`() {
        val processor = InputProcessor()
        assertIs<JsonSchemaInputProcessor>(processor.defaultProcessor)
        assertTrue(processor.processors.any { it is AsyncApiInputProcessor })
        assertTrue(processor.processors.any { it is SwaggerInputProcessor })
        assertTrue(processor.processors.any { it is OpenApiInputProcessor })
        assertTrue(processor.processors.any { it is AvroSchemaInputProcessor })
    }

    @Test
    fun `should be able to process Swagger and OpenAPI input`() = runTest {
        val dir = "${TestPaths.UPSTREAM_TEST}/processors"
        val swagger = readJsonFile("$dir/SwaggerInputProcessor/references_circular.json").toPlain()
        assertEquals(listOf("test_get_200"), InputProcessor().processResolvingRefs(swagger).models.keys.toList())
        val openapi = readJsonFile("$dir/OpenAPIInputProcessor/references_circular.json").toPlain()
        assertEquals(
            listOf("test_get_200_application_json", "test_get_application_json"),
            InputProcessor().processResolvingRefs(openapi).models.keys.toList(),
        )
    }

    // process()

    @Test
    fun `should be able to process default JSON schema input`() {
        val asyncInputProcessor = RecordingProcessor(accepts = false)
        val defaultInputProcessor = RecordingProcessor(delegate = JsonSchemaInputProcessor())
        val processor = InputProcessor(listOf(asyncInputProcessor), defaultInputProcessor)
        val inputSchema = draft7()
        val result = processor.process(inputSchema)
        asyncInputProcessor.processMock.assertCalledTimes(0)
        asyncInputProcessor.shouldProcessMock.assertCalledWith(inputSchema)
        defaultInputProcessor.processMock.assertCalledWith(inputSchema, null)
        // upstream counts 1 call: JsonSchemaInputProcessor.process re-checks itself (internal); InputProcessor never asks the default
        defaultInputProcessor.shouldProcessMock.assertCalledTimes(0)
        val model = assertIs<ObjectModel>(result.models["root"])
        assertIs<StringModel>(model.properties["street_address"]?.property)
    }

    @Test
    fun `should process input with the first processor that accepts it`() {
        // upstream: `should be able to process AsyncAPI schema input` / Swagger / OpenAPI / Avro
        val rejecting = RecordingProcessor(accepts = false)
        val accepting = RecordingProcessor(accepts = true)
        val later = RecordingProcessor(accepts = true)
        val defaultInputProcessor = RecordingProcessor()
        val processor = InputProcessor(listOf(rejecting, accepting, later), defaultInputProcessor)
        val input = mapOf("asyncapi" to "3.0.0")
        assertSame(accepting.result, processor.process(input))
        accepting.shouldProcessMock.assertCalledWith(input)
        accepting.processMock.assertCalledWith(input, null)
        later.shouldProcessMock.assertCalledTimes(0)
        defaultInputProcessor.processMock.assertCalledTimes(0)
        defaultInputProcessor.shouldProcessMock.assertCalledTimes(0)
    }

    @Test
    fun `should be able to process AsyncAPI schema input with options`() {
        val asyncInputProcessor = RecordingProcessor(accepts = true)
        val defaultInputProcessor = RecordingProcessor()
        val processor = InputProcessor(listOf(asyncInputProcessor), defaultInputProcessor)
        val options = ProcessorOptions()
        val input = mapOf("asyncapi" to "3.0.0")
        processor.process(input, options)
        asyncInputProcessor.processMock.assertCalledWith(input, options)
        asyncInputProcessor.shouldProcessMock.assertCalledWith(input)
        defaultInputProcessor.processMock.assertCalledTimes(0)
        defaultInputProcessor.shouldProcessMock.assertCalledTimes(0)
    }

    @Test
    fun `should resolve references of JSON Schema input`() = runTest {
        val inputSchema = readJsonFile("${TestPaths.UPSTREAM_TEST}/processors/JsonSchemaInputProcessor/references.json").toPlain()
        val model = assertIs<ObjectModel>(InputProcessor().processResolvingRefs(inputSchema).models["root"])
        assertIs<StringModel>(model.properties["street_address"]?.property)
    }
}
