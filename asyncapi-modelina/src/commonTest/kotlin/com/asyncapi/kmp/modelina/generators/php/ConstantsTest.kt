package com.asyncapi.kmp.modelina.generators.php

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// Port of test/generators/php/Constants.spec.ts.
class ConstantsTest {
    @Test
    fun `should return true if the word is a reserved keyword`() {
        assertTrue(isReservedPhpKeyword("abstract"))
        assertTrue(isReservedPhpKeyword("continue"))
        assertTrue(isReservedPhpKeyword("yield"))
        assertTrue(isReservedPhpKeyword("include"))
        assertTrue(isReservedPhpKeyword("declare"))
    }

    @Test
    fun `should return false if the word is not a reserved keyword`() = assertFalse(isReservedPhpKeyword("dinosaur"))
}
