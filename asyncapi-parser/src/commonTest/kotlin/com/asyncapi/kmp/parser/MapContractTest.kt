package com.asyncapi.kmp.parser

import com.asyncapi.kmp.parser.testing.MapContract
import com.asyncapi.kmp.parser.testing.parserCase
import com.asyncapi.kmp.parser.testing.upstreamFile
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue

/** D13: the parser output conforms to `docs/map-contract.md`. */
class MapContractTest {
    private suspend fun produce(text: String): AsyncApiDocument =
        AsyncApiParser.fromText(text).dereference().applyTraits().convertSchemaFormats().assignParserIds().getDocument()

    private suspend fun assertConforms(name: String, text: String) {
        val document = produce(text)
        assertEquals(emptyList(), document.parserDiagnostics, name)
        assertEquals(emptyList(), MapContract.violations(document.effectiveRoot), name)
    }

    @Test
    fun `oracle parser cases conform`() = runTest {
        listOf("ids-v2", "ids-v3", "avro-v2", "avro-v3", "openapi-v2", "openapi-v3").forEach { case ->
            assertConforms(case, parserCase("$case.yaml"))
        }
    }

    @Test
    fun `upstream schema parser documents conform`() = runTest {
        listOf(
            "avro-schema-parser/test/documents/valid-asyncapi.yaml",
            "avro-schema-parser/test/documents/asyncapi-with-reused-enums.yaml",
            "openapi-schema-parser/test/documents/valid-asyncapi.yaml",
        ).forEach { assertConforms(it, upstreamFile(it)) }
    }

    @Test
    fun `cyclic documents conform`() = runTest {
        val document = produce(CYCLIC)
        assertEquals(emptyList(), MapContract.violations(document.effectiveRoot))
        val node = document.atPointer("/components/schemas/Node") as Map<*, *>
        assertSame(node, (node["properties"] as Map<*, *>)["next"])
        assertSame(node, document.atPointer("/channels/c/messages/m/payload"))
    }

    @Test
    fun `allOf is kept and shared targets are one instance`() = runTest {
        val document = produce(parserCase("ids-v3.yaml"))
        assertTrue((document.atPointer("/components/schemas/WithKeywords") as Map<*, *>).containsKey("allOf"))
        assertSame(
            document.atPointer("/channels/userChannel/messages/UserSignedUp"),
            document.atPointer("/operations/onUser/messages/0"),
        )
        assertSame(document.atPointer("/components/schemas/Address"), document.atPointer("/components/schemas/User/properties/address"))
    }

    @Test
    fun `extensions are preserved`() = runTest {
        val document = produce(
            """{"asyncapi": "3.0.0", "info": {"title": "t", "version": "1"}, "channels": {"c": {"x-ch": 1, "messages": {"m":
                 {"x-msg": {"a": [true]}, "payload": {"type": "object", "x-custom": "v", "properties": {"p": {"type": "string", "x-p": null}}}}}}}}""",
        )
        assertEquals(emptyList(), MapContract.violations(document.effectiveRoot))
        assertEquals("v", document.atPointer("/channels/c/messages/m/payload/x-custom"))
        assertEquals(mapOf("a" to listOf(true)), document.atPointer("/channels/c/messages/m/x-msg"))
        assertTrue((document.atPointer("/channels/c/messages/m/payload/properties/p") as Map<*, *>).containsKey("x-p"))
    }

    @Test
    fun `the checker reports missing parser steps`() = runTest {
        val text = parserCase("avro-v3.yaml")
        val unresolved = AsyncApiParser.fromText(text).parse().getDocument()
        assertTrue(MapContract.violations(unresolved.effectiveRoot).any { "unresolved \$ref" in it })
        val unnamed = AsyncApiParser.fromText(text).dereference().getDocument()
        val violations = MapContract.violations(unnamed.effectiveRoot)
        assertTrue(violations.any { "schema without" in it })
        assertTrue(violations.any { "without name/x-parser-message-name" in it })
        assertTrue(violations.any { "not converted" in it })
    }

    private companion object {
        const val CYCLIC = """{"asyncapi": "3.0.0", "info": {"title": "t", "version": "1"},
            "channels": {"c": {"messages": {"m": {"payload": {"${'$'}ref": "#/components/schemas/Node"}}}}},
            "components": {"schemas": {"Node": {"type": "object", "properties": {"value": {"type": "string"},
              "next": {"${'$'}ref": "#/components/schemas/Node"}}}}}}"""
    }
}
