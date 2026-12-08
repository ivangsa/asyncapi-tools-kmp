package com.asyncapi.kmp.parser.validation

import com.asyncapi.kmp.parser.AsyncApiParser
import io.zenwave360.jsonrefparser.io.DocumentLoader
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ValidateLoadersTest {
    private val text = """
        asyncapi: 2.6.0
        info: {title: t, version: '1'}
        channels:
          a:
            publish:
              message:
                ${'$'}ref: 'other.yaml#/m'
    """.trimIndent()

    /** Serves the main document, fails on `other.yaml`. */
    private inner class FailingLoader : DocumentLoader {
        override fun canLoad(uri: String): Boolean = uri.startsWith("memory://v/")
        override suspend fun load(uri: String): String =
            if (uri.endsWith("other.yaml")) throw IllegalStateException("boom $uri") else text
    }

    @Test
    fun `failing external ref with withLoaders is invalid-ref`() = runTest {
        val codes = AsyncApiParser("memory://v/main.yaml")
            .withLoaders(FailingLoader())
            .validate().getDocument().parserDiagnostics.map { it.code }
        assertTrue("invalid-ref" in codes, "codes: $codes")
        assertTrue("parser" !in codes, "codes: $codes")
    }

    @Test
    fun `failing external ref with withDefaultLoaders is invalid-ref`() = runTest {
        val codes = AsyncApiParser("memory://v/main.yaml")
            .withDefaultLoaders(FailingLoader())
            .validate().getDocument().parserDiagnostics.map { it.code }
        assertTrue("invalid-ref" in codes, "codes: $codes")
        assertTrue("parser" !in codes, "codes: $codes")
    }

    @Test
    fun `last loader configuration wins`() = runTest {
        val codes = AsyncApiParser("memory://v/main.yaml")
            .withLoaders(FailingLoader())
            .withDefaultLoaders(FailingLoader())
            .validate().getDocument().parserDiagnostics.map { it.code }
        assertEquals(1, codes.count { it == "invalid-ref" }, "codes: $codes")
    }
}
