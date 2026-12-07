package com.asyncapi.kmp.modelina.generators.cplusplus

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// Upstream has no C++ Constants spec; same checks as the other languages' Constants specs.
class ConstantsTest {
    @Test
    fun `should return true if the word is a reserved keyword`() {
        for (keyword in listOf("alignas", "class", "co_await", "nullptr", "struct", "xor", "override", "transaction_safe_dynamic")) {
            assertTrue(isReservedCplusplusKeyword(keyword), keyword)
        }
    }

    // QUIRK Q160 (fixed): upstream entry has a trailing space
    @Test
    fun `xor_eq is a reserved keyword`() = assertTrue(isReservedCplusplusKeyword("xor_eq"))

    @Test
    fun `should be case insensitive by default`() {
        assertTrue(isReservedCplusplusKeyword("Class"))
        assertFalse(isReservedCplusplusKeyword("Class", forceLowerCase = false))
    }

    @Test
    fun `should return false if the word is not a reserved keyword`() = assertFalse(isReservedCplusplusKeyword("dinosaur"))
}
