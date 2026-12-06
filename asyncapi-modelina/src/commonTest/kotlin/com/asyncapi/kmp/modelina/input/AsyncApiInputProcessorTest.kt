package com.asyncapi.kmp.modelina.input

import com.asyncapi.kmp.modelina.jscompat.jsonStringify
import com.asyncapi.kmp.modelina.metamodel.AnyModel
import com.asyncapi.kmp.modelina.metamodel.DictionaryModel
import com.asyncapi.kmp.modelina.metamodel.DictionarySerialization
import com.asyncapi.kmp.modelina.metamodel.ObjectModel
import com.asyncapi.kmp.modelina.metamodel.ProcessorOptions
import com.asyncapi.kmp.modelina.metamodel.StringModel
import com.asyncapi.kmp.modelina.metamodel.UnionModel
import com.asyncapi.kmp.modelina.testing.MockLogger
import com.asyncapi.kmp.modelina.testing.SnapFile
import com.asyncapi.kmp.modelina.testing.TestPaths
import com.asyncapi.kmp.modelina.testing.assertMatchesSnapshot
import com.asyncapi.kmp.modelina.testing.parseAsyncApi
import com.asyncapi.kmp.modelina.testing.parseJson
import com.asyncapi.kmp.modelina.testing.readTextFileLf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/**
 * Port of test/processors/AsyncAPIInputProcessor.spec.ts (D20). Input = map contract from the KMP parser.
 *
 * Dropped: AsyncAPI 2.x inputs (D3: `should be able to process pure object`, `... parsed objects`, `... YAML file`,
 * `... file`, `... operation with oneOf #1/#2`, `should throw error when trying to process wrong schema`,
 * `should be able to process AsyncAPI 2.0.0`..`2.6.0` become "2.x is not processed"); parser-js document, text and
 * `file://` inputs (D1: parsing is the parser's job: `should be able to detect parsed object`/`file input`/`work with
 * yaml input`, `should throw error when file does not exists`, `isFromParser()`,
 * `tryGetVersionOfDocument ... from parsed document`). Internal-structure snapshots (InputMetaModel) become explicit
 * asserts. `convertToInternalSchema()` fixtures are 2.x: converted to 3.0.0 in the test.
 */
class AsyncApiInputProcessorTest {
    private val processor = AsyncApiInputProcessor()
    private val snap = SnapFile.upstream("processors/__snapshots__/AsyncAPIInputProcessor.spec.ts.snap")

    private fun fixture(name: String) = readTextFileLf("${TestPaths.UPSTREAM_TEST}/processors/AsyncAPIInputProcessor/$name")

    // shouldProcess()
    @Test
    fun `should be able to detect pure object`() {
        assertTrue(processor.shouldProcess(parseJson(fixture("basic_v3.json"))))
    }

    @Test
    fun `should be able to detect parser output`() = runTest {
        assertTrue(processor.shouldProcess(parseAsyncApi(fixture("basic_v3.json"))))
    }

    @Test
    fun `should be able to process AsyncAPI 3x`() {
        assertTrue(processor.shouldProcess(mapOf("asyncapi" to "3.0.0")))
        // D12: any 3.x
        assertTrue(processor.shouldProcess(mapOf("asyncapi" to "3.1.0")))
    }

    @Test
    fun `should not process AsyncAPI 2x`() {
        for (version in listOf("2.0.0", "2.1.0", "2.2.0", "2.3.0", "2.4.0", "2.5.0", "2.6.0")) {
            assertFalse(processor.shouldProcess(mapOf("asyncapi" to version)), version)
        }
    }

    @Test
    fun `should not be able to process unsupported AsyncAPI 2x`() {
        assertFalse(processor.shouldProcess(mapOf("asyncapi" to "2.123.0")))
    }

    @Test
    fun `should not process other input`() {
        assertFalse(processor.shouldProcess(null))
        assertFalse(processor.shouldProcess(mapOf("type" to "object")))
        assertFalse(processor.shouldProcess("asyncapi: 3.0.0"))
    }

    // tryGetVersionOfDocument()
    @Test
    fun `should be able to find AsyncAPI version from object`() {
        assertEquals("2.0.0", AsyncApiInputProcessor.asyncApiVersion(parseJson(fixture("basic.json"))))
    }

    @Test
    fun `should not be able to find AsyncAPI version if not present`() {
        assertNull(AsyncApiInputProcessor.asyncApiVersion(emptyMap<String, Any?>()))
    }

    @Test
    fun `should be able to find AsyncAPI version for v3`() {
        assertEquals("3.0.0", AsyncApiInputProcessor.asyncApiVersion(parseJson(fixture("basic_v3.json"))))
    }

    // process()
    @Test
    fun `should throw error when trying to process empty schema`() {
        val e = assertFailsWith<IllegalArgumentException> { processor.process(emptyMap<String, Any?>()) }
        assertEquals("Input is not an AsyncAPI document so it cannot be processed.", e.message)
    }

    @Test
    fun `should throw error when input is not processed by the parser`() {
        // D13: map contract (parser ids, resolved channels) is required
        val e = assertFailsWith<IllegalArgumentException> { processor.process(parseJson(fixture("basic_v3.json"))) }
        assertTrue(e.message!!.startsWith("AsyncAPI input must be resolved by asyncapi-parser"), e.message)
    }

    @Test
    fun `should be able to process pure object for v3`() = runTest {
        val input = parseAsyncApi(fixture("basic_v3.json"))
        val inputModel = processor.process(input)
        assertSame(input, inputModel.originalInput)
        assertEquals(listOf("anonymous_schema_1"), inputModel.models.keys.toList())
        val model = assertIs<ObjectModel>(inputModel.models["anonymous_schema_1"])
        assertEquals(listOf("email", "additionalProperties"), model.properties.keys.toList())
        val email = assertIs<StringModel>(model.properties["email"]!!.property)
        assertEquals("anonymous_schema_2", email.name)
        assertEquals("email", email.options.format)
        assertFalse(model.properties["email"]!!.required)
        val additional = assertIs<DictionaryModel>(model.properties["additionalProperties"]!!.property)
        assertEquals(DictionarySerialization.UNWRAP, additional.serializationType)
        assertIs<AnyModel>(additional.value)
        // originalInput = the parser schema copy, named by its id
        val original = model.originalInput as Map<*, *>
        assertEquals("anonymous_schema_1", original[AbstractInputProcessor.MODELGEN_INFFERED_NAME])
        assertEquals("<anonymous-schema-1>", original["x-parser-schema-id"])
        assertEquals("object", original["type"])
    }

    @Test
    fun `should be able to process operation with reply`() = runTest {
        val inputModel = processor.process(parseAsyncApi(fixture("operation_with_reply.json")))
        // snapshot keys (internal-structure snapshot, D20): reply channel payload first, then the operation's
        assertEquals(listOf("setParamResult", "setParam"), inputModel.models.keys.toList())
        assertIs<ObjectModel>(inputModel.models["setParam"])
        assertIs<ObjectModel>(inputModel.models["setParamResult"])
    }

    @Test
    fun `should be able to process operation with multiple messages (AsyncAPI v3)`() = runTest {
        val inputModel = processor.process(parseAsyncApi(fixture("multiple_messages_in_operation.json")))
        assertTrue(inputModel.models.isNotEmpty())
        // Check that message payload models are generated
        assertTrue("WorkersCreatedEvent" in inputModel.models)
        assertTrue("WorkersChangedEvent" in inputModel.models)
        // Check that the oneOf wrapper is generated
        val workers = assertIs<UnionModel>(inputModel.models["workers"])
        assertEquals(2, workers.union.size)
        // Snapshot the model names
        assertMatchesSnapshot(
            snap,
            "AsyncAPIInputProcessor process() should be able to process operation with multiple messages (AsyncAPI v3) 1",
            inputModel.models.keys.sorted(),
        )
    }

    @Test
    fun `should warn when overwriting a model with the same name`() = runTest {
        val logger = MockLogger()
        val doc = """
            asyncapi: 3.0.0
            info: {title: t, version: '1'}
            channels:
              a: {address: a, messages: {m: {payload: {${'$'}id: Same, type: string}}}}
              b: {address: b, messages: {m: {payload: {${'$'}id: Same, type: integer}}}}
            operations:
              opA: {action: send, channel: {${'$'}ref: '#/channels/a'}}
              opB: {action: send, channel: {${'$'}ref: '#/channels/b'}}
        """.trimIndent()
        val inputModel = processor.process(parseAsyncApi(doc), ProcessorOptions(logger = logger))
        assertEquals(listOf("Same"), inputModel.models.keys.toList())
        logger.warnMock.assertCalledTimes(1)
    }

    @Test
    fun `should use all messages when there are no channels`() = runTest {
        val doc = """
            asyncapi: 3.0.0
            info: {title: t, version: '1'}
            components:
              messages:
                m1: {payload: {${'$'}id: First, type: string}}
                m2: {payload: {${'$'}id: Second, type: object}}
        """.trimIndent()
        assertEquals(listOf("First", "Second"), processor.process(parseAsyncApi(doc)).models.keys.toList())
    }

    @Test
    fun `should skip Avro payloads unless opted in`() = runTest {
        val doc = """
            asyncapi: 3.0.0
            info: {title: t, version: '1'}
            channels:
              c:
                address: c
                messages:
                  m:
                    payload:
                      schemaFormat: application/vnd.apache.avro;version=1.9.0
                      schema: {type: record, name: User, namespace: com.example, fields: [{name: id, type: string}]}
            operations:
              op: {action: send, channel: {${'$'}ref: '#/channels/c'}}
        """.trimIndent()
        val input = parseAsyncApi(doc)
        assertTrue(processor.process(input).models.isEmpty())
        val included = processor.process(input, ProcessorOptions(asyncapi = AsyncApiOptions(includeAvroPayloads = true)))
        assertEquals(listOf("com.example.User"), included.models.keys.toList())
    }

    @Test
    fun `should interpret the inner schema of a multi-format payload`() = runTest {
        // QUIRK Q30 (fixed): upstream keeps only subschema keywords of `{schemaFormat, schema}` (no type/required)
        val doc = """
            asyncapi: 3.0.0
            info: {title: t, version: '1'}
            channels:
              c:
                address: c
                messages:
                  m:
                    payload:
                      schemaFormat: application/vnd.aai.asyncapi+json;version=3.0.0
                      schema: {type: object, required: [a], properties: {a: {type: string}}}
            operations:
              op: {action: send, channel: {${'$'}ref: '#/channels/c'}}
        """.trimIndent()
        val model = assertIs<ObjectModel>(processor.process(parseAsyncApi(doc)).models.values.single())
        assertEquals(listOf("a", "additionalProperties"), model.properties.keys.toList())
        assertTrue(model.properties["a"]!!.required)
    }

    // convertToInternalSchema()
    @Test
    fun `should work`() = runTest {
        val doc = parseAsyncApi(v3Document(fixture("schema_name_reflection.json")))
        val expected = payload(doc)

        // root
        assertEquals("MainSchema", expected.inferredName)

        // properties
        val properties = expected.map("properties")
        assertEquals("anonymous_schema_2", properties.map("prop").inferredName)
        assertEquals("anonymous_schema_3", properties.map("allOfCase").inferredName)
        assertEquals("anonymous_schema_4", properties.map("allOfCase").list("allOf")[0].inferredName)
        assertEquals("anonymous_schema_5", properties.map("allOfCase").list("allOf")[1].inferredName)
        assertEquals("anonymous_schema_6", properties.map("object").inferredName)
        assertEquals("anonymous_schema_7", properties.map("object").map("properties").map("prop").inferredName)
        assertEquals("anonymous_schema_8", properties.map("propWithObject").inferredName)
        assertEquals(
            "anonymous_schema_9",
            properties.map("propWithObject").map("properties").map("propWithObject").inferredName,
        )
        // recursive property: same copy
        assertSame(expected, properties.map("recursiveProp"))

        // patternProperties
        assertEquals("anonymous_schema_10", expected.map("patternProperties").map("patternProp").inferredName)

        // dependencies
        assertEquals("anonymous_schema_11", expected.map("dependencies").map("dep").inferredName)

        // definitions
        val definitions = expected.map("definitions")
        assertEquals("anonymous_schema_12", definitions.map("def").inferredName)
        assertEquals("anonymous_schema_13", definitions.map("oneOfCase").inferredName)
        assertEquals("anonymous_schema_14", definitions.map("oneOfCase").list("oneOf")[0].inferredName)
        assertEquals("anonymous_schema_15", definitions.map("oneOfCase").list("oneOf")[1].inferredName)

        // anyOf
        assertEquals("anonymous_schema_16", expected.list("anyOf")[0].inferredName)
        assertEquals("anonymous_schema_17", expected.list("anyOf")[1].inferredName)
        assertEquals("anonymous_schema_18", expected.list("anyOf")[1].map("properties").map("prop").inferredName)
    }

    @Test
    fun `should correctly convert when schema has more than one properties referencing one other schema`() = runTest {
        val doc = parseAsyncApi(v3Document(fixture("schema_with_2_properties_referencing_one_schema.json")))
        val result = payload(doc)
        val lastName = result.map("properties").map("lastName")
        assertTrue(lastName.isNotEmpty())
        assertSame(result.map("properties").map("firstName"), lastName)
    }

    @Test
    fun `should copy schemas without ids separately`() {
        // QUIRK Q31 (fixed): upstream caches id-less schemas under `undefined`: `b` would become a copy of `a`
        val a = mapOf("type" to "string")
        val b = mapOf("type" to "integer")
        val schema = mapOf("x-parser-schema-id" to "Root", "properties" to mapOf("a" to a, "b" to b, "c" to a))
        val converted = AsyncApiInputProcessor.convertToInternalSchema(schema).map("properties")
        assertEquals("string", converted.map("a")["type"])
        assertEquals("integer", converted.map("b")["type"])
        assertSame(converted.map("a"), converted.map("c"))
        assertNull(converted.map("a")[AbstractInputProcessor.MODELGEN_INFFERED_NAME])
    }

    @Test
    fun `should share the cache with tuple items`() {
        // QUIRK Q32 (fixed): upstream converts each tuple item with an empty cache (recursion never ends on a cycle)
        val root = LinkedHashMap<String, Any?>()
        root["x-parser-schema-id"] = "Root"
        root["type"] = "array"
        root["items"] = listOf(root, mapOf("x-parser-schema-id" to "Item", "type" to "string"))
        val converted = AsyncApiInputProcessor.convertToInternalSchema(root) as Map<*, *>
        assertSame(converted, converted.list("items")[0])
        assertEquals("Item", converted.list("items")[1].inferredName)
    }

    private companion object {
        /** A 2.x fixture with one `subscribe` message on `/user/signedup`, as a 3.0.0 document (D3). */
        fun v3Document(fixture: String): String {
            @Suppress("UNCHECKED_CAST")
            val doc = parseJson(fixture) as MutableMap<String, Any?>
            val message = (doc["channels"].map("/user/signedup").map("subscribe"))["message"]
            return jsonStringify(
                linkedMapOf(
                    "asyncapi" to "3.0.0",
                    "info" to doc["info"],
                    "channels" to mapOf("userSignedup" to mapOf("address" to "/user/signedup", "messages" to mapOf("userSignedUp" to message))),
                    "operations" to mapOf(
                        "onUserSignedup" to mapOf("action" to "receive", "channel" to mapOf("\$ref" to "#/channels/userSignedup")),
                    ),
                    "components" to doc["components"],
                ),
            )
        }

        /** `channels.userSignedup.messages.userSignedUp.payload` converted (`convertToInternalSchema`). */
        fun payload(doc: Any?): Map<*, *> {
            val message = doc.map("channels").map("userSignedup").map("messages").map("userSignedUp")
            return AsyncApiInputProcessor.convertToInternalSchema(message["payload"]!!) as Map<*, *>
        }

        fun Any?.map(key: String): Map<*, *> = (this as Map<*, *>)[key] as Map<*, *>
        fun Any?.list(key: String): List<*> = (this as Map<*, *>)[key] as List<*>
        val Any?.inferredName: Any? get() = (this as Map<*, *>)[AbstractInputProcessor.MODELGEN_INFFERED_NAME]
    }
}
