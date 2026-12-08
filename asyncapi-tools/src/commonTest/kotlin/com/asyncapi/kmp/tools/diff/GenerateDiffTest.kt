package com.asyncapi.kmp.tools.diff

import com.asyncapi.kmp.tools.diff.internal.generateDiff
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Upstream: packages/diff/test/generateDiff.spec.ts
 *
 * Nested `before`/`after` key order is compared loosely (Jest `toStrictEqual` ignores it).
 */
class GenerateDiffTest {
    private val firstDocument = linkedMapOf(
        "servers" to linkedMapOf(
            "production" to linkedMapOf(
                "name" to "production",
                "enum" to listOf(1, 2, 3),
            ),
        ),
    )

    private val secondDocument = linkedMapOf(
        "servers" to linkedMapOf(
            "production" to linkedMapOf(
                "name" to "production-dev",
                "enum" to listOf(1, 2),
            ),
        ),
    )

    @Test
    fun `Check if diff is an empty array for same inputs`() {
        assertTrue(generateDiff(firstDocument, firstDocument).isEmpty())
    }

    @Test
    fun `Check diff output with local inputs`() {
        assertLoose(parseDiffJson("expected-generate-local.json"), withoutType(generateDiff(firstDocument, secondDocument)))
    }

    @Test
    fun `Check diff output through parser with no difference`() = runTest {
        val document = parseSpecResource("asyncapi.yml")
        assertTrue(generateDiff(document, document).isEmpty())
    }

    @Test
    fun `Check diff output through parser with difference input`() = runTest {
        val first = parseSpecResource("asyncapi.yml")
        val second = parseSpecResource("diffSpec.yml")
        assertLoose(withoutAppliedTraits(parseDiffJson("expected-generate.json")), withoutType(generateDiff(first, second)))
    }
}
