package com.asyncapi.kmp.parser

import com.asyncapi.kmp.parser.testing.jsonLeaves
import com.asyncapi.kmp.parser.testing.parserCase
import com.asyncapi.kmp.parser.testing.parserGoldenLeaves
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

/** Upstream: parser-js `src/custom-operations/parse-schema.ts` behavior + parser-js goldens (testing/oracle/parser). */
class SchemaFormatsTest {
    private suspend fun converted(text: String): AsyncApiDocument =
        AsyncApiParser.fromText(text).dereference().convertSchemaFormats().getDocument()

    private suspend fun assertMatchesParserJs(case: String) {
        val document = AsyncApiParser.fromText(parserCase("$case.yaml"))
            .dereference().convertSchemaFormats().assignParserIds().getDocument()
        assertEquals(emptyList(), document.parserDiagnostics)
        assertEquals(
            parserGoldenLeaves("$case.json").joinToString("\n"),
            jsonLeaves(document.effectiveRoot).joinToString("\n"),
        )
    }

    @Test
    fun `matches parser-js on Avro payloads in AsyncAPI 2`() = runTest { assertMatchesParserJs("avro-v2") }

    @Test
    fun `matches parser-js on Avro multi-format schemas in AsyncAPI 3`() = runTest { assertMatchesParserJs("avro-v3") }

    @Test
    fun `matches parser-js on OpenAPI payloads in AsyncAPI 2`() = runTest { assertMatchesParserJs("openapi-v2") }

    @Test
    fun `matches parser-js on OpenAPI multi-format schemas in AsyncAPI 3`() = runTest { assertMatchesParserJs("openapi-v3") }

    @Test
    fun `converts AsyncAPI 3 multi-format schemas and keeps the original`() = runTest {
        val document = converted(V3_AVRO)
        val payload = document.atPointer("/channels/c/messages/m/payload") as Map<*, *>
        val original = document.sourceNavigator().atPointer("/channels/c/messages/m/payload/schema")
        assertEquals("application/vnd.apache.avro;version=1.9.0", payload["schemaFormat"])
        assertEquals(mapOf("type" to "string"), payload["schema"])
        assertEquals(original, payload[X_PARSER_ORIGINAL_PAYLOAD])
        assertEquals(listOf("schemaFormat", "schema", X_PARSER_ORIGINAL_PAYLOAD), payload.keys.toList())
        // operation messages are the same (dereferenced) message
        assertSame(payload, document.atPointer("/operations/o/messages/0/payload"))
    }

    @Test
    fun `converts headers of unreferenced component messages`() = runTest {
        // QUIRK Q19 (fixed): upstream path `$.components.messages.*.headers.*` misses them.
        val document = converted(V3_AVRO)
        assertEquals(mapOf("type" to "string"), document.atPointer("/components/messages/orphan/headers/schema"))
    }

    @Test
    fun `leaves JSON Schema formats untouched`() = runTest {
        val document = converted(V3_AVRO)
        val payload = document.atPointer("/components/schemas/json") as Map<*, *>
        assertFalse(X_PARSER_ORIGINAL_PAYLOAD in payload)
        assertEquals(mapOf("type" to "integer"), payload["schema"])
    }

    @Test
    fun `warns about unsupported formats`() = runTest {
        val document = converted(
            """{"asyncapi": "3.0.0", "info": {"title": "t", "version": "1"}, "channels": {"c": {"messages": {"m":
                 {"payload": {"schemaFormat": "application/raml+yaml;version=1.0", "schema": {"type": "string"}}}}}}}""",
        )
        val diagnostic = document.parserDiagnostics.single()
        assertEquals("SCHEMA_FORMAT_UNSUPPORTED", diagnostic.code)
        assertEquals(AsyncApiDiagnosticSeverity.WARNING, diagnostic.severity)
        assertEquals("/channels/c/messages/m/payload/schemaFormat", diagnostic.pointer)
        assertFalse(X_PARSER_ORIGINAL_PAYLOAD in document.atPointer("/channels/c/messages/m/payload") as Map<*, *>)
    }

    @Test
    fun `reports schemas that cannot be converted`() = runTest {
        val document = converted(
            """{"asyncapi": "2.6.0", "info": {"title": "t", "version": "1"}, "channels": {"c": {"publish": {"message":
                 {"schemaFormat": "application/vnd.apache.avro;version=1.9.0", "payload": {"type": "record", "name": "R"}}}}}}""",
        )
        val diagnostic = document.parserDiagnostics.single()
        assertEquals("SCHEMA_FORMAT_CONVERSION_FAILED", diagnostic.code)
        assertEquals(AsyncApiDiagnosticSeverity.ERROR, diagnostic.severity)
        assertEquals("/channels/c/publish/message/payload", diagnostic.pointer)
        assertEquals(mapOf("type" to "record", "name" to "R"), document.atPointer("/channels/c/publish/message/payload"))
    }

    @Test
    fun `is idempotent and never touches the source view`() = runTest {
        val parser = AsyncApiParser.fromText(V3_AVRO).dereference().convertSchemaFormats()
        val once = jsonLeaves(parser.getDocument().effectiveRoot)
        val document = parser.convertSchemaFormats().getDocument()
        assertEquals(once, jsonLeaves(document.effectiveRoot))
        val source = document.sourceNavigator().atPointer("/channels/c/messages/m/payload") as Map<*, *>
        assertFalse(X_PARSER_ORIGINAL_PAYLOAD in source)
        assertEquals("string", source["schema"])
    }

    @Test
    fun `uses the message schemaFormat in AsyncAPI 2`() = runTest {
        val document = converted(
            """{"asyncapi": "2.6.0", "info": {"title": "t", "version": "1"}, "channels": {"c": {"subscribe": {"message": {"oneOf": [
                 {"schemaFormat": "application/vnd.apache.avro+json;version=1.8.2", "payload": "long"},
                 {"payload": {"type": "string"}}]}}}}}""",
        )
        val avro = document.atPointer("/channels/c/subscribe/message/oneOf/0") as Map<*, *>
        assertEquals("integer", (avro["payload"] as Map<*, *>)["type"])
        assertEquals("long", avro[X_PARSER_ORIGINAL_PAYLOAD])
        assertTrue(X_PARSER_ORIGINAL_PAYLOAD !in document.atPointer("/channels/c/subscribe/message/oneOf/1") as Map<*, *>)
    }

    private companion object {
        const val V3_AVRO = """{"asyncapi": "3.0.0", "info": {"title": "t", "version": "1"},
            "channels": {"c": {"messages": {"m": {"payload": {"schemaFormat": "application/vnd.apache.avro;version=1.9.0", "schema": "string"}}}}},
            "operations": {"o": {"action": "send", "channel": {"${'$'}ref": "#/channels/c"},
              "messages": [{"${'$'}ref": "#/channels/c/messages/m"}]}},
            "components": {
              "schemas": {"json": {"schemaFormat": "application/schema+json;version=draft-07", "schema": {"type": "integer"}}},
              "messages": {"orphan": {"headers": {"schemaFormat": "application/vnd.apache.avro;version=1.9.0", "schema": "string"}}}}}"""
    }
}
