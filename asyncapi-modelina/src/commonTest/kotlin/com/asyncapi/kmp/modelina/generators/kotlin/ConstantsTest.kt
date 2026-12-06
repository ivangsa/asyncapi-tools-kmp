package com.asyncapi.kmp.modelina.generators.kotlin

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// Port of test/generators/kotlin/Constants.spec.ts.
class ConstantsTest {
    @Test
    fun `shoud return true if the word is a reserved keyword`() = assertTrue(isReservedKotlinKeyword("as"))

    @Test
    fun `should return false if the word is not a reserved keyword`() = assertFalse(isReservedKotlinKeyword("dinosaur"))

    @Test
    fun `invalid enum keys are the operator keywords only`() {
        assertTrue(isInvalidKotlinEnumKey("!in"))
        assertFalse(isInvalidKotlinEnumKey("return"))
    }
}
