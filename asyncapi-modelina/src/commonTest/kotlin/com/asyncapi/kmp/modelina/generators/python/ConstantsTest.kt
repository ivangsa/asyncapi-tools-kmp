package com.asyncapi.kmp.modelina.generators.python

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// Port of test/generators/python/Constants.spec.ts.
class ConstantsTest {
    @Test
    fun `shoud return true if the word is a reserved keyword`() {
        for (word in listOf(
            "False", "def", "if", "raise", "None", "del", "import", "return", "True", "elif", "in", "try", "and",
            "else", "is", "while", "as", "except", "lambda", "with", "assert", "finally", "nonlocal", "yield", "break",
            "for", "not", "class", "from", "or", "continue", "global", "pass", "exec",
        )) {
            assertTrue(isReservedPythonKeyword(word), word)
        }
    }

    @Test
    fun `should return false if the word is not a reserved keyword`() = assertFalse(isReservedPythonKeyword("dinosaur"))
}
