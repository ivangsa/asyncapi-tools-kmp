package com.asyncapi.kmp.tools.diff

import com.asyncapi.kmp.tools.diff.internal.mergeStandard
import com.asyncapi.kmp.tools.diff.internal.standardFor
import com.asyncapi.kmp.tools.diff.internal.standardJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * Upstream: packages/diff/test/mergeStandard.spec.ts
 *
 * `exisiting` keeps the upstream typo.
 */
class MergeStandardTest {
    @Test
    fun `with empty override object`() {
        val standard = standardFor(mapOf("asyncapi" to "2.1.0"))
        mergeStandard(standard, emptyMap())
        assertEquals(readDiffResource("standard-v2.json").trim(), standardJson(standard))
    }

    @Test
    fun `with new override key`() {
        val standard = standardFor(mapOf("asyncapi" to "2.1.0"))
        mergeStandard(
            standard,
            mapOf("/newKey" to Classifier(ChangeType.BREAKING, ChangeType.UNCLASSIFIED, ChangeType.BREAKING)),
        )
        assertEquals(readDiffResource("standard-v2-merged.json").trim(), standardJson(standard))
    }

    @Test
    fun `with exisiting override key`() {
        val standard = standardFor(mapOf("asyncapi" to "2.1.0"))
        val replacement = Classifier(ChangeType.UNCLASSIFIED, ChangeType.UNCLASSIFIED, ChangeType.UNCLASSIFIED)
        mergeStandard(standard, mapOf("/servers" to replacement))
        assertEquals(replacement, standard["/servers"])
        assertNull(standard["/newKey"])
    }
}
