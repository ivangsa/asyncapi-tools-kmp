package com.asyncapi.kmp.parser

import com.asyncapi.kmp.parser.testing.jsonLeaves
import com.asyncapi.kmp.parser.testing.parserCase
import com.asyncapi.kmp.parser.testing.parserGoldenLeaves
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

/** Upstream: parser-js `test/custom-operations/anonymous-naming.spec.ts` + parser-js goldens (testing/oracle/parser). */
class ParserIdsTest {
    private suspend fun named(json: String): AsyncApiDocument =
        AsyncApiParser.fromText(json).dereference().assignParserIds().getDocument()

    private fun AsyncApiDocument.at(pointer: String): Any? = atPointer(pointer)

    @Test
    fun `should assign x-parser-message-name to anonymous message`() = runTest {
        val document = named(
            """{"asyncapi": "2.0.0", "info": {"title": "t", "version": "1.0"},
               "channels": {"channel": {"publish": {"operationId": "operation", "message": {"payload": {}}}}}}""",
        )
        assertEquals("<anonymous-message-1>", document.at("/channels/channel/publish/message/x-parser-message-name"))
    }

    @Test
    fun `should assign x-parser-message-name to component messages`() = runTest {
        val document = named(
            """{"asyncapi": "2.0.0", "info": {"title": "t", "version": "1.0"},
               "channels": {"channel": {"publish": {"operationId": "operation", "message": {"payload": {}}}}},
               "components": {"messages": {"message": {"payload": {}}}}}""",
        )
        assertEquals("message", document.at("/components/messages/message/x-parser-message-name"))
    }

    @Test
    fun `should try use messageId for x-parser-message-name`() = runTest {
        val document = named(
            """{"asyncapi": "2.4.0", "info": {"title": "t", "version": "1.0"},
               "channels": {"channel": {"publish": {"operationId": "operation",
                 "message": {"${'$'}ref": "#/components/messages/message"}}}},
               "components": {"messages": {"message": {"messageId": "someId", "payload": {}}}}}""",
        )
        assertEquals("someId", document.at("/channels/channel/publish/message/x-parser-message-name"))
    }

    @Test
    fun `should not override x-parser-message-name if it exists`() = runTest {
        val document = named(
            """{"asyncapi": "2.0.0", "info": {"title": "t", "version": "1.0"},
               "channels": {"channel": {"publish": {"operationId": "operation",
                 "message": {"${'$'}ref": "#/components/messages/message"}}}},
               "components": {"messages": {"message": {"payload": {}}}}}""",
        )
        assertEquals("message", document.at("/channels/channel/publish/message/x-parser-message-name"))
    }

    @Test
    fun `should assign x-parser-schema-id to anonymous schema`() = runTest {
        val document = named(
            """{"asyncapi": "2.0.0", "info": {"title": "t", "version": "1.0"},
               "channels": {"channel": {
                 "publish": {"operationId": "operation1", "message": {"payload": {}}},
                 "subscribe": {"operationId": "operation2", "message": {"payload": {}}}}}}""",
        )
        assertEquals("<anonymous-schema-1>", document.at("/channels/channel/publish/message/payload/x-parser-schema-id"))
        assertEquals("<anonymous-schema-2>", document.at("/channels/channel/subscribe/message/payload/x-parser-schema-id"))
    }

    @Test
    fun `should assign x-parser-schema-id to component schemas`() = runTest {
        val document = named(
            """{"asyncapi": "2.0.0", "info": {"title": "t", "version": "1.0"},
               "channels": {"channel": {"publish": {"operationId": "operation", "message": {"payload": {}}}}},
               "components": {"schemas": {"schema1": {}, "schema2": {}}}}""",
        )
        assertEquals("schema1", document.at("/components/schemas/schema1/x-parser-schema-id"))
        assertEquals("schema2", document.at("/components/schemas/schema2/x-parser-schema-id"))
    }

    @Test
    fun `should not override x-parser-schema-id if it exists`() = runTest {
        val document = named(
            """{"asyncapi": "2.0.0", "info": {"title": "t", "version": "1.0"},
               "channels": {"channel": {"publish": {"operationId": "operation",
                 "message": {"payload": {"${'$'}ref": "#/components/schemas/schema"}}}}},
               "components": {"schemas": {"schema": {}}}}""",
        )
        assertEquals("schema", document.at("/channels/channel/publish/message/payload/x-parser-schema-id"))
    }

    @Test
    fun `should skip boolean schemas in assigning x-parser-schema-id`() = runTest {
        val document = named(
            """{"asyncapi": "2.0.0", "info": {"title": "t", "version": "1.0"},
               "channels": {"channel": {"publish": {"operationId": "operation", "message": {"payload": true}}}},
               "components": {"schemas": {"schema": {}}}}""",
        )
        assertEquals(true, document.at("/channels/channel/publish/message/payload"))
    }

    @Test
    fun `should apply anonymous ids across whole document`() = runTest {
        val document = named(
            """{"asyncapi": "2.0.0", "info": {"title": "t", "version": "1.0"},
               "channels": {"channel/{streetlightId}": {
                 "parameters": {"streetlightId": {"schema": {"type": "string"}}},
                 "subscribe": {"message": {"${'$'}ref": "#/components/messages/someMessage"}},
                 "publish": {"message": {"payload": {}}}}},
               "components": {
                 "parameters": {"someParameter": {"schema": {"type": "string"}}},
                 "messages": {"someMessage": {"payload": {"${'$'}ref": "#/components/schemas/someSchema"}}},
                 "schemas": {"someSchema": {"${'$'}id": "someSchema-id"}}}}""",
        )
        val channel = "/channels/channel~1{streetlightId}"
        assertEquals("someMessage", document.at("$channel/subscribe/message/x-parser-message-name"))
        assertEquals("someSchema-id", document.at("$channel/subscribe/message/payload/x-parser-schema-id"))
        assertEquals("<anonymous-message-1>", document.at("$channel/publish/message/x-parser-message-name"))
        assertEquals("<anonymous-schema-1>", document.at("$channel/publish/message/payload/x-parser-schema-id"))
        assertEquals("streetlightId", document.at("$channel/parameters/streetlightId/schema/x-parser-schema-id"))
        assertEquals("someMessage", document.at("/components/messages/someMessage/x-parser-message-name"))
        assertEquals("someParameter", document.at("/components/parameters/someParameter/schema/x-parser-schema-id"))
        assertEquals("someSchema-id", document.at("/components/schemas/someSchema/x-parser-schema-id"))
    }

    @Test
    fun `matches parser-js on an AsyncAPI 2 document`() = runTest {
        assertMatchesParserJs("ids-v2")
    }

    @Test
    fun `matches parser-js on an AsyncAPI 3 document`() = runTest {
        assertMatchesParserJs("ids-v3")
    }

    @Test
    fun `boolean schemas consume two anonymous ids`() = runTest {
        val document = named(
            """{"asyncapi": "3.0.0", "info": {"title": "t", "version": "1.0"},
               "channels": {"c": {"messages": {
                 "a": {"payload": {"type": "object", "properties": {"flag": true, "next": {}}}}}}}}""",
        )
        val payload = "/channels/c/messages/a/payload"
        assertEquals("<anonymous-schema-1>", document.at("$payload/x-parser-schema-id"))
        assertEquals("<anonymous-schema-4>", document.at("$payload/properties/next/x-parser-schema-id"))
    }

    @Test
    fun `AsyncAPI 3 parameters consume an anonymous id but get none`() = runTest {
        val document = named(
            """{"asyncapi": "3.0.0", "info": {"title": "t", "version": "1.0"},
               "channels": {"c": {"address": "{p}", "parameters": {"p": {"enum": ["a"]}},
                 "messages": {"a": {"payload": {}}}}}}""",
        )
        assertEquals(mapOf("enum" to listOf("a")), document.at("/channels/c/parameters/p"))
        assertEquals("<anonymous-schema-2>", document.at("/channels/c/messages/a/payload/x-parser-schema-id"))
    }

    @Test
    fun `leaves the source view untouched and is idempotent`() = runTest {
        val parser = AsyncApiParser.fromText(parserCase("ids-v3.yaml")).dereference().assignParserIds()
        val once = jsonLeaves(parser.getDocument().effectiveRoot)
        val document = parser.assignParserIds().getDocument()
        assertEquals(once, jsonLeaves(document.effectiveRoot))
        val source = document.sourceNavigator().atPointer("/components/schemas/User") as Map<*, *>
        assertFalse(source.containsKey("x-parser-schema-id"))
    }

    @Test
    fun `ignores unsupported versions`() = runTest {
        val document = named("""{"asyncapi": "1.2.0", "components": {"schemas": {"s": {}}}}""")
        assertNull((document.at("/components/schemas/s") as Map<*, *>)["x-parser-schema-id"])
    }

    private suspend fun assertMatchesParserJs(case: String) {
        val document = AsyncApiParser.fromText(parserCase("$case.yaml")).dereference().assignParserIds().getDocument()
        assertEquals(
            parserGoldenLeaves("$case.json").joinToString("\n"),
            jsonLeaves(document.effectiveRoot).joinToString("\n"),
        )
    }
}
