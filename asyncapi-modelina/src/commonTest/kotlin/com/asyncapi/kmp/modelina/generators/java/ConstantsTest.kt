package com.asyncapi.kmp.modelina.generators.java

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// No upstream Java Constants spec; mirrors the other languages' `Constants.spec.ts`.
class ConstantsTest {
    @Test
    fun `should be reserved keyword`() = assertTrue(isReservedJavaKeyword("record"))

    @Test
    fun `should not be reserved keyword`() = assertFalse(isReservedJavaKeyword("dinosaur"))

    @Test
    fun `should be case insensitive unless forceLowerCase is off`() {
        assertTrue(isReservedJavaKeyword("Class"))
        assertFalse(isReservedJavaKeyword("Class", forceLowerCase = false))
    }
}
