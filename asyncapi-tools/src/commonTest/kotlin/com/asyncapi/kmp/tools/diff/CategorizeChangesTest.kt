package com.asyncapi.kmp.tools.diff

import com.asyncapi.kmp.tools.diff.internal.categorize
import kotlin.test.Test

/**
 * Upstream: packages/diff/test/categorizeChanges.spec.ts
 */
class CategorizeChangesTest {
    private val input = listOf(
        DiffChange(
            action = DiffAction.REMOVE,
            path = "/servers",
            type = ChangeType.UNCLASSIFIED,
            isArrayIndex = false,
            beforeValue = null,
            beforePresent = false,
            afterValue = null,
            afterPresent = false,
        ),
    )

    @Test
    fun `checks the final output`() {
        val standard = linkedMapOf(
            "/servers" to Classifier(ChangeType.NON_BREAKING, ChangeType.BREAKING, ChangeType.BREAKING),
        )
        assertLoose(
            mapOf(
                "changes" to listOf(
                    mapOf("action" to "remove", "path" to "/servers", "type" to "breaking"),
                ),
            ),
            mapOf("changes" to categorize(standard, input).map { it.toMap() }),
        )
    }

    @Test
    fun `returns unclassified when passed with empty standard`() {
        assertLoose(
            mapOf(
                "changes" to listOf(
                    mapOf("action" to "remove", "path" to "/servers", "type" to "unclassified"),
                ),
            ),
            mapOf("changes" to categorize(emptyMap(), input).map { it.toMap() }),
        )
    }
}
