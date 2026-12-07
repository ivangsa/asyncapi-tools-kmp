package com.asyncapi.kmp.modelina.generators.go

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// Port of test/generators/go/Constants.spec.ts.
class ConstantsTest {
    @Test
    fun `should return true if the word is a reserved keyword`() {
        for (keyword in listOf(
            "break", "case", "chan", "const", "continue", "default", "defer", "else", "fallthrough", "for", "func",
            "go", "goto", "if", "import", "interface", "map", "package", "range", "return", "select", "struct",
            "switch", "type", "var",
        )) {
            assertTrue(isReservedGoKeyword(keyword), keyword)
        }
    }

    @Test
    fun `should return false if the word is not a reserved keyword`() = assertFalse(isReservedGoKeyword("enum"))
}
