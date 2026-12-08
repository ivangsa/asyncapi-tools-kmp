package com.asyncapi.kmp.parser

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class JavaAsyncApiParserTest {
    @Test
    fun blockingFacadeExposesTraitsAndNavigation() {
        val document = JavaAsyncApiParser.fromText(
            """
            asyncapi: 3.0.0
            channels:
              events:
                messages:
                  Event:
                    name: Event
            operations:
              emit:
                action: send
                channel:
                  ${'$'}ref: '#/channels/events'
                messages:
                  - ${'$'}ref: '#/channels/events/messages/Event'
              emitFromChannel:
                action: send
                channel:
                  ${'$'}ref: '#/channels/events'
            """.trimIndent(),
        ).dereference().applyTraits().getDocument()

        assertEquals("events", document.channels().single().id)
        assertEquals("Event", document.operationMessages("emit").single().id)
        assertEquals("Event", document.operationMessages("emitFromChannel").single().id)
        val message = document.operationMessages("emit").single().value
        val messageRef = document.effective.resolvedRefs.first { it.refString.endsWith("/Event") }
        assertSame(message, messageRef.replacedValue)
    }

    @Test
    fun blockingBundleInlinesLocalRefs() {
        val document = JavaAsyncApiParser.fromText(
            """
            asyncapi: 2.6.0
            info: {title: t, version: '1'}
            channels: {}
            components:
              schemas:
                A: {type: string}
                B:
                  ${'$'}ref: '#/components/schemas/A'
            """.trimIndent(),
        ).bundle().getDocument()
        val schemas = (document.effectiveSchema["components"] as Map<*, *>)["schemas"] as Map<*, *>
        assertEquals("string", (schemas["B"] as Map<*, *>)["type"])
        assertEquals(emptyList(), document.parserDiagnostics)
    }

    @Test
    fun blockingValidateReportsDiagnostics() {
        val document = JavaAsyncApiParser.fromText("info: {title: t}").validate().getDocument()
        assertEquals(listOf("asyncapi-is-asyncapi"), document.parserDiagnostics.map { it.code }.filter { it.startsWith("asyncapi-") })
    }
}
