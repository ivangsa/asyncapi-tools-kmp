package com.asyncapi.kmp.handlebars.runtime

import kotlin.test.Test
import kotlin.test.assertEquals

/** Numbers print as JS `String(n)` on every platform (not Kotlin `Double.toString`). */
class JsNumberRuntimeTest {
    @Test
    fun `numbers print like JS String`() {
        val cases = listOf(
            1e21 to "1e+21", 1e-4 to "0.0001", 1e-7 to "1e-7", 1.5 to "1.5", 100.0 to "100", -0.0 to "0",
            123456789012345680000.0 to "123456789012345680000", 0.1 + 0.2 to "0.30000000000000004", 5e-324 to "5e-324",
        )
        for ((n, expected) in cases) assertEquals(expected, render("{{n}}", mapOf("n" to n)), "$n")
        assertEquals("42 7", render("{{a}} {{b}}", mapOf("a" to 42, "b" to 7L)))
        assertEquals("1e+21", render("{{n}}", mapOf("n" to 1e21), options = com.asyncapi.kmp.handlebars.CompileOptions(noEscape = true)))
    }
}
