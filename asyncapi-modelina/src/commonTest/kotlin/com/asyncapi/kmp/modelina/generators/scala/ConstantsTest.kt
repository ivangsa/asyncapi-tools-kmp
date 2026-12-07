package com.asyncapi.kmp.modelina.generators.scala

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// Port of test/generators/scala/Constants.spec.ts.
class ConstantsTest {
    @Test
    fun `should return true if the word is a reserved keyword`() {
        assertTrue(isReservedScalaKeyword("abstract"))
        assertTrue(isReservedScalaKeyword("type"))
    }

    @Test
    fun `should return false if the word is not a reserved keyword`() = assertFalse(isReservedScalaKeyword("dinosaur"))
}
