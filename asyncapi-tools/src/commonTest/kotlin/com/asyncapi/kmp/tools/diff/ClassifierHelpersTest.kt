package com.asyncapi.kmp.tools.diff

import com.asyncapi.kmp.tools.diff.internal.changeLastElementToPlaceholder
import com.asyncapi.kmp.tools.diff.internal.generateClassifierPath
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * Upstream: packages/diff/test/classifierHelpers.spec.ts
 *
 * Duplicate upstream titles `should return correct path` are suffixed with the pointer.
 * `pathAsArray` is `["", "servers", "google"]`.
 */
class ClassifierHelpersTest {
    private val demo = demoStandard()

    @Test
    fun `when passed an empty array`() {
        assertEquals("*", changeLastElementToPlaceholder(emptyList()))
    }

    @Test
    fun `should return correct output`() {
        val path = listOf("", "servers", "google")
        assertEquals("/servers/*", changeLastElementToPlaceholder(path))
        // QUIRK Q411 (fixed): upstream popped this list.
        assertEquals(listOf("", "servers", "google"), path)
    }

    @Test
    fun `should return undefined when passed an empty standard`() {
        assertNull(generateClassifierPath(emptyMap(), "/"))
    }

    @Test
    fun `should return correct path for servers`() {
        assertEquals("/servers", generateClassifierPath(demo, "/servers"))
    }

    @Test
    fun `should return correct path for servers google`() {
        assertEquals("/servers/*", generateClassifierPath(demo, "/servers/google"))
    }

    @Test
    fun `shold return undefined for non-existing path`() {
        assertNull(generateClassifierPath(demo, "/servers/google/someProperty"))
    }

    @Test
    fun `shold return correct path`() {
        assertEquals("/servers/*/protocol", generateClassifierPath(demo, "/servers/google/protocol"))
    }
}

internal fun demoStandard(): LinkedHashMap<String, Classifier> = linkedMapOf(
    "/servers" to Classifier(ChangeType.NON_BREAKING, ChangeType.BREAKING, ChangeType.BREAKING),
    "/servers/*" to Classifier(ChangeType.NON_BREAKING, ChangeType.BREAKING, ChangeType.BREAKING),
    "/servers/*/protocol" to Classifier(ChangeType.NON_BREAKING, ChangeType.BREAKING, ChangeType.BREAKING),
)
