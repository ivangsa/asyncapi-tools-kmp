package com.asyncapi.kmp.modelina.generators.dart

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// No upstream Dart Constants spec; same checks as the other languages' Constants specs.
class ConstantsTest {
    @Test
    fun `shoud return true if the word is a reserved keyword`() {
        for (word in RESERVED_DART_KEYWORDS) assertTrue(isReservedDartKeyword(word), word)
        assertTrue(isReservedDartKeyword("function"))
        assertFalse(isReservedDartKeyword("function", forceLowerCase = false))
    }

    @Test
    fun `should return false if the word is not a reserved keyword`() = assertFalse(isReservedDartKeyword("dinosaur"))
}
