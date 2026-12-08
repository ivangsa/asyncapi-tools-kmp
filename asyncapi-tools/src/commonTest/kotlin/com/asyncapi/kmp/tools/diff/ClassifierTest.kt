package com.asyncapi.kmp.tools.diff

import com.asyncapi.kmp.tools.diff.internal.classify
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Upstream: packages/diff/test/classifier.spec.ts
 *
 * Duplicate title `should return the correct classification with placeholder path` is suffixed with the pointer.
 */
class ClassifierTest {
    private val correct = Classifier(ChangeType.NON_BREAKING, ChangeType.BREAKING, ChangeType.BREAKING)

    @Test
    fun `should return unclassified in case of empty standard`() {
        assertEquals(Classifier.unclassified(), classify(emptyMap(), "/some/path"))
    }

    @Test
    fun `should return the correct classification with correct path`() {
        assertEquals(correct, classify(demoStandard(), "/servers"))
    }

    @Test
    fun `should return the correct classification with placeholder path for servers google`() {
        assertEquals(correct, classify(demoStandard(), "/servers/google"))
    }

    @Test
    fun `should return the correct classification with placeholder path for protocol`() {
        assertEquals(correct, classify(demoStandard(), "/servers/google/protocol"))
    }
}
