package com.asyncapi.kmp.parser.jsonpath

import com.asyncapi.kmp.parser.AsyncApiParser
import com.asyncapi.kmp.parser.testing.parserCase
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** JSONPath over the resolved D11-corpus document `testing/oracle/parser/cases/ids-v3.yaml` (parser ids assigned). */
class JSONPathAsyncApiTest {

    private suspend fun resolved(): Any? =
        AsyncApiParser.fromText(parserCase("ids-v3.yaml")).dereference().assignParserIds().getDocument().effectiveRoot

    @Test
    fun `operations messages payload`() = runTest {
        val doc = resolved()
        val payloads = JSONPath.get(doc, "$.operations[*].messages[*].payload", emptyList<Any?>())
        assertEquals(1, payloads.size)
        assertEquals("object", JSONPath.get((payloads[0]), "$.type"))
        assertEquals("email", JSONPath.get(payloads[0], "$.properties.email.format"))
    }

    @Test
    fun `filter on action`() = runTest {
        val doc = resolved()
        assertEquals(listOf<Any?>("receive"), JSONPath.get<List<Any?>>(doc, "$.operations[?(@.action=='receive')].action"))
        assertEquals(1, JSONPath.get<List<*>>(doc, "$.operations[?(@.action == 'send')]")?.size)
        assertEquals("user/{userId}/{region}", JSONPath.get(doc, "$.operations.onUser.channel.address"))
    }

    @Test
    fun `channel messages and refs resolved`() = runTest {
        val doc = resolved()
        val names = JSONPath.get(doc, "$.channels.userChannel.messages[*].x-parser-message-name", emptyList<String>())
        assertTrue("UserSignedUp" in names && "UserDeleted" in names, names.toString())
        assertEquals("address-id", JSONPath.get(doc, "$.components.schemas.User.properties.address.\$id"))
    }

    @Test
    fun `recursive descent on parser ids`() = runTest {
        val doc = resolved()
        val ids = JSONPath.get(doc, "$..x-parser-schema-id", emptyList<String>())
        assertTrue(ids.isNotEmpty())
        assertTrue(ids.all { it.isNotEmpty() })
        assertTrue(ids.any { it.startsWith("<anonymous-schema-") }, ids.toString())
        assertTrue("address-id" in ids, ids.toString())
        assertEquals(ids.size, ids.toSet().size, "shared schemas matched once")
    }
}
