package com.asyncapi.kmp.parser

import kotlinx.coroutines.await
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame

/** The Kotlin side of the npm package; its public API is tested on the assembled package (`npm-test/`). */
class AsyncApiJsExportTest {
    @Test
    fun exportsTheResolvedDocumentKeepingCircularReferences() = runTest {
        val result = parseDocument(
            """
            asyncapi: 3.0.0
            info: { title: Tree, version: 1.0.0 }
            channels:
              nodes:
                messages:
                  Node:
                    payload: { ${'$'}ref: '#/components/schemas/Node' }
            components:
              schemas:
                Node:
                  type: object
                  properties:
                    size: { type: integer, minimum: 3 }
                    parent: { ${'$'}ref: '#/components/schemas/Node' }
            """.trimIndent(),
        ).await().asDynamic()

        assertEquals(0, result.diagnostics.length as Int)
        val payload = result.document.channels.nodes.messages.Node.payload
        assertNotNull(payload as Any?)
        assertSame(payload as Any?, payload.properties.parent as Any?)
        assertEquals("number", jsTypeOf(payload.properties.size.minimum))
    }

    @Test
    fun reportsErrorsInsteadOfADocument() = runTest {
        val result = parseDocument("asyncapi: 3.0.0").await().asDynamic()

        assertNull(result.document as Any?)
        assertEquals("ERROR", result.diagnostics[0].severity as String)
    }
}
