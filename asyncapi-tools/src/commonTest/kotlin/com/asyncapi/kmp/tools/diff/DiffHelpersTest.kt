package com.asyncapi.kmp.tools.diff

import com.asyncapi.kmp.tools.diff.internal.PatchOp
import com.asyncapi.kmp.tools.diff.internal.documentMajorVersion
import com.asyncapi.kmp.tools.diff.internal.formatAction
import com.asyncapi.kmp.tools.diff.internal.formatDiffOutput
import com.asyncapi.kmp.tools.diff.internal.getBeforeValue
import com.asyncapi.kmp.tools.diff.internal.incompatibleDocuments
import com.asyncapi.kmp.tools.diff.internal.setIndex
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Upstream: packages/diff/test/helpers/diffHelpers.spec.ts
 *
 * `should throw error when firstDocuments is empty` is ported with the fixed result (Q406): `before` is null.
 */
class DiffHelpersTest {
    private val firstDocument = linkedMapOf(
        "servers" to linkedMapOf(
            "production" to linkedMapOf(
                "name" to "production",
                "enum" to listOf(1, 2, 3),
            ),
        ),
    )

    private val modifyDiffInput = linkedMapOf(
        "servers" to linkedMapOf(
            "production" to linkedMapOf("protocol" to "http"),
        ),
    )

    @Test
    fun `formatAction function`() {
        assertEquals("add", formatAction("add"))
        assertEquals("remove", formatAction("remove"))
        assertEquals("edit", formatAction("replace"))
    }

    @Test
    fun `getBeforeValue function`() {
        assertEquals("production", getBeforeValue(firstDocument, "/servers/production/name"))
    }

    @Test
    fun `setIndex function without array change`() {
        val change = linkedMapOf<String, Any?>()
        setIndex(change, firstDocument, "/servers")
        assertTrue(change.isEmpty())
    }

    @Test
    fun `handlePath function with array change`() {
        val change = linkedMapOf<String, Any?>()
        setIndex(change, firstDocument, "/servers/production/enum/1")
        assertEquals(mapOf<String, Any?>("isArrayIndex" to true), change)
    }

    @Test
    fun `should return an empty array after passing empty diff`() {
        assertTrue(formatDiffOutput(emptyList(), emptyMap<String, Any?>()).isEmpty())
    }

    @Test
    fun `using add operation`() {
        val changes = formatDiffOutput(
            listOf(PatchOp("add", "/servers/production/protocol", "https")),
            emptyMap<String, Any?>(),
        )
        assertEquals(1, changes.size)
        val change = changes[0]
        assertEquals(DiffAction.ADD, change.action)
        assertEquals("/servers/production/protocol", change.path)
        assertFalse(change.hasBefore())
        assertEquals("https", change.after())
        assertFalse(change.isArrayIndex)
    }

    @Test
    fun `using remove operation`() {
        val changes = formatDiffOutput(
            listOf(PatchOp("remove", "/servers/production/protocol")),
            modifyDiffInput,
        )
        val change = changes.single()
        assertEquals(DiffAction.REMOVE, change.action)
        assertEquals("http", change.before())
        assertFalse(change.hasAfter())
    }

    @Test
    fun `should throw error when firstDocuments is empty`() {
        // QUIRK Q406 (fixed): upstream threw TypeError reading 'production'.
        val change = formatDiffOutput(
            listOf(PatchOp("remove", "/servers/production/protocol")),
            emptyMap<String, Any?>(),
        ).single()
        assertTrue(change.hasBefore())
        assertNull(change.before())
        assertFalse(change.isArrayIndex)
    }

    @Test
    fun `using edit operation`() {
        val change = formatDiffOutput(
            listOf(PatchOp("replace", "/servers/production/protocol", "https")),
            modifyDiffInput,
        ).single()
        assertEquals(DiffAction.EDIT, change.action)
        assertEquals("http", change.before())
        assertEquals("https", change.after())
    }

    @Test
    fun `should return correct asyncapi major version`() {
        assertEquals("3", documentMajorVersion(mapOf("asyncapi" to "3.0.0")))
    }

    @Test
    fun `documents are incompatible`() {
        assertTrue(
            incompatibleDocuments(
                mapOf("asyncapi" to "3.0.0"),
                mapOf("asyncapi" to "2.1.0"),
            ),
        )
    }

    @Test
    fun `documents are compatible`() {
        assertFalse(
            incompatibleDocuments(
                mapOf("asyncapi" to "3.0.0"),
                mapOf("asyncapi" to "3.0.0"),
            ),
        )
    }
}
