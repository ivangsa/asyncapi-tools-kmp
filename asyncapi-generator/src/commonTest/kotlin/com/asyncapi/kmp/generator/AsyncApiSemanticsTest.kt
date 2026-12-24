package com.asyncapi.kmp.generator

import com.asyncapi.kmp.generator.testing.CLI_FIXTURES
import com.asyncapi.kmp.generator.testing.CORPUS
import com.asyncapi.kmp.generator.testing.listFiles
import com.asyncapi.kmp.generator.testing.parseAsyncApi
import com.asyncapi.kmp.generator.testing.parseAsyncApiFile
import com.asyncapi.kmp.parser.AsyncApiDiagnosticSeverity
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/**
 * Semantic helpers on the D11 corpus (testing/oracle/inputs/asyncapi, testing/oracle/cli/fixtures).
 *
 * Upstream: zenwave-sdk `AbstractAsyncapiGeneratorTest` (2.x fixtures replaced by 3.x corpus documents).
 */
class AsyncApiSemanticsTest {

    private suspend fun load(path: String) = AsyncApiSemantics.of(parseAsyncApiFile("$CORPUS/$path"))

    private fun AsyncApiSemantics.ids(operations: List<Map<String, Any?>>) = operations.map { operationId(it) }

    private fun List<Service>.summary() = map { "${it.name}:${it.roleType}:${it.operations.size}" }

    @Test
    fun testOperationRoleType() {
        assertEquals(OperationRoleType.EVENT_PRODUCER, OperationRoleType.of(AsyncApiRole.PROVIDER, OperationAction.SEND))
        assertEquals(OperationRoleType.COMMAND_CONSUMER, OperationRoleType.of(AsyncApiRole.PROVIDER, OperationAction.RECEIVE))
        assertEquals(OperationRoleType.EVENT_CONSUMER, OperationRoleType.of(AsyncApiRole.CLIENT, OperationAction.SEND))
        assertEquals(OperationRoleType.COMMAND_PRODUCER, OperationRoleType.of(AsyncApiRole.CLIENT, OperationAction.RECEIVE))

        assertTrue(OperationRoleType.of(AsyncApiRole.PROVIDER, OperationAction.SEND).isProducer)
        assertTrue(OperationRoleType.of(AsyncApiRole.CLIENT, OperationAction.RECEIVE).isProducer)
        assertFalse(OperationRoleType.of(AsyncApiRole.PROVIDER, OperationAction.RECEIVE).isProducer)
        assertFalse(OperationRoleType.of(AsyncApiRole.CLIENT, OperationAction.SEND).isProducer)

        assertEquals(AsyncApiRole.CLIENT, AsyncApiRole.fromValue("client"))
        assertNull(AsyncApiRole.fromValue("publisher"))
        assertNull(OperationAction.fromValue("publish"))
    }

    @Test
    fun `role x action on corpus operations`() = runTest {
        val api = load("streetlights-kafka.yml")
        val receive = api.operation("receiveLightMeasurement")!!
        val send = api.operation("turnOn")!!
        assertEquals(OperationAction.RECEIVE, api.action(receive))
        assertEquals(OperationRoleType.COMMAND_CONSUMER, api.roleType(receive, AsyncApiRole.PROVIDER))
        assertEquals(OperationRoleType.EVENT_PRODUCER, api.roleType(send, AsyncApiRole.PROVIDER))
        assertEquals(OperationRoleType.COMMAND_PRODUCER, api.roleType(receive, AsyncApiRole.CLIENT))
        assertEquals(OperationRoleType.EVENT_CONSUMER, api.roleType(send, AsyncApiRole.CLIENT))
    }

    @Test
    fun test_filter_operations_for_provider_nobindings() = runTest {
        val api = load("streetlights-kafka.yml")
        val services = api.services(AsyncApiRole.PROVIDER)
        assertEquals(listOf("DefaultService:COMMAND_CONSUMER:1", "DefaultService:EVENT_PRODUCER:3"), services.summary())
        assertEquals(listOf("receiveLightMeasurement"), api.ids(services[0].operations))
        assertEquals(listOf("turnOn", "turnOff", "dimLight"), api.ids(services[1].operations))
        assertFalse(services[0].isProducer)
        assertTrue(services[1].isProducer)
    }

    @Test
    fun test_filter_operations_for_provider_nobindings_includes() = runTest {
        val api = load("streetlights-kafka.yml")
        val services = api.services(AsyncApiRole.PROVIDER, OperationFilters(operationIds = listOf("receiveLightMeasurement")))
        assertEquals(listOf("DefaultService:COMMAND_CONSUMER:1"), services.summary())
        assertEquals("receiveLightMeasurement", api.operationId(services[0].operations[0]))
    }

    @Test
    fun test_filter_operations_for_provider_nobindings_excludes() = runTest {
        val api = load("streetlights-kafka.yml")
        val filters = OperationFilters(excludeOperationIds = listOf("receiveLightMeasurement", "dimLight"))
        val services = api.services(AsyncApiRole.PROVIDER, filters)
        assertEquals(listOf("DefaultService:EVENT_PRODUCER:2"), services.summary())
        // exclude wins over include
        val both = OperationFilters(operationIds = listOf("turnOn"), excludeOperationIds = listOf("turnOn"))
        assertEquals(emptyList(), api.services(AsyncApiRole.PROVIDER, both))
    }

    @Test
    fun test_filter_operations_for_provider_nobindings_v3() = runTest {
        // No corpus document tags its operations: ZenWave `customer-order-asyncapi.yml` operations, reduced.
        val api = AsyncApiSemantics.of(parseAsyncApi(CUSTOMER_ORDER))
        val services = api.services(AsyncApiRole.PROVIDER)
        assertEquals(
            listOf(
                "Customer:COMMAND_CONSUMER:1",
                "Customer:EVENT_PRODUCER:1",
                "CustomerOrder:COMMAND_CONSUMER:1",
                "CustomerOrder:EVENT_PRODUCER:2",
                "DefaultService:EVENT_PRODUCER:1",
            ),
            services.summary(),
        )
        assertEquals("doCustomerRequest", api.operationId(services[0].operations[0]))
        assertEquals("onCustomerEvent", api.operationId(services[1].operations[0]))
        assertEquals(listOf("onCustomerOrderEvent", "onCustomerOrderEvent2"), api.ids(services[3].operations))
        assertEquals(
            listOf("Customer:COMMAND_PRODUCER:1", "Customer:EVENT_CONSUMER:1"),
            api.services(AsyncApiRole.CLIENT, OperationFilters(operationIds = listOf("doCustomerRequest", "onCustomerEvent"))).summary(),
        )
    }

    @Test
    fun test_filter_operations_for_provider_with_matching_bindings() = runTest {
        // kafka bindings come from operation traits (applyTraits)
        val kafka = load("streetlights-kafka.yml")
        assertEquals(4, kafka.services(AsyncApiRole.PROVIDER, OperationFilters(bindingTypes = listOf("kafka"))).sumOf { it.operations.size })
        // only `sendSumResult` declares bindings
        val rpc = load("rpc-server.yml")
        val services = rpc.services(AsyncApiRole.PROVIDER, OperationFilters(bindingTypes = listOf("amqp", "kafka")))
        assertEquals(listOf("DefaultService:EVENT_PRODUCER:1"), services.summary())
        assertEquals("sendSumResult", rpc.operationId(services[0].operations[0]))
    }

    @Test
    fun test_filter_operations_for_provider_with_no_matching_bindings() = runTest {
        val api = load("streetlights-kafka.yml")
        assertEquals(emptyList(), api.services(AsyncApiRole.PROVIDER, OperationFilters(bindingTypes = listOf("nomatchingbinding"))))
    }

    @Test
    fun `operations and channels by id`() = runTest {
        val api = load("social-media/backend/asyncapi.yaml")
        assertEquals(
            listOf("sendCommentLiked", "receiveCommentLike", "receiveCommentChange", "sendCommentLikeUpdate"),
            api.ids(api.operations()),
        )
        val operation = api.operation("sendCommentLiked")!!
        val channel = api.channel(operation)!!
        assertEquals("notifyAllCommentLiked", api.channelId(channel))
        assertSame(api.document["channels"].let { (it as Map<*, *>)["notifyAllCommentLiked"] }, channel)
        assertNull(api.operation("missing"))
        assertNull(api.operationId(mapOf("action" to "send")))
    }

    @Test
    fun `operation messages are channel messages`() = runTest {
        // `messages` references the channel's messages, which reference components (cross-file in social-media)
        for (path in listOf("streetlights-kafka.yml", "social-media/backend/asyncapi.yaml")) {
            val api = load(path)
            for (operation in api.operations()) {
                val messages = api.operationMessages(operation)
                assertEquals(1, messages.size, path)
                assertTrue(api.channelMessages(api.channel(operation)!!).any { it === messages[0] }, path)
            }
        }
    }

    @Test
    fun `operation without messages has all channel messages`() = runTest {
        val api = load("kraken-websocket-request-reply-multiple-channels.yml")
        val heartbeat = api.operation("heartbeat")!!
        val messages = api.operationMessages(heartbeat)
        assertEquals(1, messages.size)
        assertSame(api.channelMessages(api.channel(heartbeat)!!)[0], messages[0])
        assertEquals("heartbeat", messages[0]["x-parser-message-name"])
    }

    @Test
    fun `operation messages of several operations are distinct`() = runTest {
        // turnOn and turnOff send the same `turnOnOff` component message
        val api = load("streetlights-mqtt.yml")
        val operations = listOf(api.operation("turnOn")!!, api.operation("turnOff")!!, api.operation("dimLight")!!)
        val messages = api.operationMessages(operations)
        assertEquals(listOf("turnOnOff", "dimLight"), messages.map { it["name"] })
        assertSame(api.operationMessages(operations[0])[0], api.operationMessages(operations[1])[0])
    }

    @Test
    fun `reply with channel only has the reply channel messages`() = runTest {
        val api = load("kraken-websocket-request-reply-multiple-channels.yml")
        val receivePing = api.operation("receivePing")!!
        assertNotNull(api.reply(receivePing))
        val replyChannel = api.replyChannel(receivePing)!!
        assertEquals("pong", api.channelId(replyChannel))
        assertEquals(listOf("pong"), api.replyMessages(receivePing).map { it["x-parser-message-name"] })
        assertSame(api.channelMessages(replyChannel)[0], api.replyMessages(receivePing)[0])

        val subscribe = api.operation("subscribe")!!
        assertEquals(2, api.replyMessages(subscribe).size)
        val unsubscribe = api.operation("unsubscribe")!!
        assertEquals(listOf("subscriptionStatus"), api.replyMessages(unsubscribe).map { it["x-parser-message-name"] })

        val heartbeat = api.operation("heartbeat")!!
        assertNull(api.reply(heartbeat))
        assertNull(api.replyChannel(heartbeat))
        assertEquals(emptyList(), api.replyMessages(heartbeat))
    }

    @Test
    fun `reply messages on the same channel`() = runTest {
        val api = load("kraken-websocket-request-reply-message-filter-in-reply.yml")
        val operation = api.operation("receiveSubscribeRequest")!!
        assertSame(api.channel(operation), api.replyChannel(operation))
        assertEquals(listOf("subscribe"), api.operationMessages(operation).map { it["x-parser-message-name"] })
        assertEquals(
            listOf("subscriptionStatus", "dummyCurrencyInfo"),
            api.replyMessages(operation).map { it["x-parser-message-name"] },
        )
    }

    @Test
    fun `corpus documents are 3x with operation messages in their channels`() = runTest {
        val paths = listFiles(CORPUS).filter { it.endsWith(".yml") }.map { "$CORPUS/$it" } +
            listFiles("$CORPUS/social-media").filter { it != "common" }.map { "$CORPUS/social-media/$it/asyncapi.yaml" } +
            listOf("$CLI_FIXTURES/diff/specification-v3.yml", "$CLI_FIXTURES/diff/specification-v3-diff.yml")
        assertTrue(paths.size >= 25, "corpus size ${paths.size}")
        for (path in paths) {
            val document = parseAsyncApiFile(path)
            assertNull(AsyncApiSemantics.check(document), path)
            assertEquals(emptyList(), AsyncApiSemantics.of(document).checkMessages(), path)
        }
    }

    @Test
    fun `operation messages outside the channel are reported`() = runTest {
        val api = AsyncApiSemantics.of(parseAsyncApi(FOREIGN_MESSAGES))
        val diagnostics = api.checkMessages()
        assertEquals(
            listOf(
                "OPERATION_MESSAGE_NOT_IN_CHANNEL /operations/send~1a/messages/1",
                "OPERATION_REPLY_MESSAGE_NOT_IN_CHANNEL /operations/send~1a/reply/messages/0",
            ),
            diagnostics.map { "${it.code} ${it.pointer}" },
        )
        assertTrue(diagnostics.all { it.severity == AsyncApiDiagnosticSeverity.ERROR })
        assertEquals("Message is not one of the messages of channel 'a'", diagnostics[0].message)
    }

    @Test
    fun `2x documents are rejected`() = runTest {
        val document = parseAsyncApiFile("$CLI_FIXTURES/generate/specification-v2.yml")
        val diagnostic = assertNotNull(AsyncApiSemantics.check(document))
        assertEquals(AsyncApiSemantics.VERSION_UNSUPPORTED, diagnostic.code)
        assertEquals("/asyncapi", diagnostic.pointer)
        val error = assertFailsWith<AsyncApiGeneratorException> { AsyncApiSemantics.of(document) }
        assertEquals(
            "Unsupported AsyncAPI version ('2.2.0'): the generator accepts AsyncAPI 3.x documents only",
            error.message,
        )
        assertSame(error.diagnostic.code, AsyncApiSemantics.VERSION_UNSUPPORTED)
        assertNotNull(AsyncApiSemantics.check(mapOf("info" to mapOf("title" to "x"))))
        assertNotNull(AsyncApiSemantics.check(mapOf("asyncapi" to "30.0.0")))
        assertNull(AsyncApiSemantics.check(mapOf("asyncapi" to "3.1.0")))
    }

    @Test
    fun `service names are type names of the first tag`() {
        assertEquals("CustomerOrder", serviceTypeName("customer-order"))
        assertEquals("CustomerOrder", serviceTypeName("Customer Order"))
        assertEquals("ApiOrders", serviceTypeName("API.orders"))
        assertEquals("Customer", serviceTypeName("Customer"))
        assertEquals("Orders", serviceTypeName("2Orders"))
    }

    private companion object {
        val CUSTOMER_ORDER = """
            asyncapi: 3.0.0
            info: { title: customer-order, version: 1.0.0 }
            channels:
              customer.requests: { address: customer.requests, messages: { m: { payload: { type: object } } } }
              customer.events: { address: customer.events }
              customer-order.requests: { address: customer-order.requests }
            operations:
              doCustomerRequest:
                action: receive
                channel: { ${'$'}ref: "#/channels/customer.requests" }
                tags: [{ name: Customer }]
              onCustomerEvent:
                action: send
                channel: { ${'$'}ref: "#/channels/customer.events" }
                tags: [{ name: Customer }]
              doCustomerOrderRequest:
                action: receive
                channel: { ${'$'}ref: "#/channels/customer-order.requests" }
                tags: [{ name: customer-order }]
              onCustomerOrderEvent:
                action: send
                channel: { ${'$'}ref: "#/channels/customer-order.requests" }
                tags: [{ name: CustomerOrder }]
              onCustomerOrderEvent2:
                action: send
                channel: { ${'$'}ref: "#/channels/customer-order.requests" }
                tags: [{ name: customer-order }, { name: Other }]
              untagged:
                action: send
                channel: { ${'$'}ref: "#/channels/customer.events" }
              noAction:
                channel: { ${'$'}ref: "#/channels/customer.events" }
        """.trimIndent()

        val FOREIGN_MESSAGES = """
            asyncapi: 3.0.0
            info: { title: foreign, version: 1.0.0 }
            channels:
              a: { address: a, messages: { ok: { ${'$'}ref: "#/components/messages/ok" } } }
            operations:
              send/a:
                action: send
                channel: { ${'$'}ref: "#/channels/a" }
                messages:
                  - ${'$'}ref: "#/channels/a/messages/ok"
                  - ${'$'}ref: "#/components/messages/foreign"
                reply:
                  channel: { ${'$'}ref: "#/channels/a" }
                  messages:
                    - ${'$'}ref: "#/components/messages/foreign"
            components:
              messages:
                ok: { payload: { type: string } }
                foreign: { payload: { type: integer } }
        """.trimIndent()
    }
}
