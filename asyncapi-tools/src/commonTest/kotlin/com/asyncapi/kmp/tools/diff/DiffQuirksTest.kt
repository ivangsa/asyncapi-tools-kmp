package com.asyncapi.kmp.tools.diff

import com.asyncapi.kmp.tools.diff.internal.generateDiff
import com.asyncapi.kmp.tools.diff.internal.setIndex
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Fixed upstream bugs. Each one has a row in docs/porting/upstream-quirks.md.
 */
class DiffQuirksTest {
    @Test
    fun `Q407 self cycle does not hang and still reports the edit`() {
        val first = linkedMapOf<String, Any?>("asyncapi" to "3.0.0", "title" to "a")
        first["self"] = first
        val second = linkedMapOf<String, Any?>("asyncapi" to "3.0.0", "title" to "b")
        second["self"] = second
        val changes = diff(first, second).changes
        assertEquals(listOf("/title"), changes.map { it.path })
        assertEquals("a", changes.single().before())
        assertEquals("b", changes.single().after())
    }

    @Test
    fun `Q407 shared node is diffed at each path`() {
        val left = linkedMapOf<String, Any?>("n" to 1)
        val right = linkedMapOf<String, Any?>("n" to 2)
        val first = linkedMapOf<String, Any?>("asyncapi" to "3.0.0", "a" to left, "b" to left)
        val second = linkedMapOf<String, Any?>("asyncapi" to "3.0.0", "a" to right, "b" to right)
        assertEquals(setOf("/b/n", "/a/n"), diff(first, second).changes.map { it.path }.toSet())
    }

    @Test
    fun `Q408 non-canonical index is not an array index`() {
        val doc = linkedMapOf("enum" to listOf(1, 2))
        val padded = linkedMapOf<String, Any?>()
        setIndex(padded, doc, "/enum/01")
        assertTrue(padded.isEmpty())
        val canonical = linkedMapOf<String, Any?>()
        setIndex(canonical, doc, "/enum/1")
        assertEquals(true, canonical["isArrayIndex"])
    }

    @Test
    fun `Q409 missing asyncapi is comparable and a non-string is not`() {
        val bare = mapOf("info" to mapOf("title" to "A"))
        assertTrue(diff(bare, bare).changes.isEmpty())
        val error = assertFailsWith<DiffVersionMismatchError> {
            diff(mapOf("asyncapi" to 2), mapOf("asyncapi" to 2))
        }
        assertEquals("diff between different AsyncAPI version is not allowed", error.message)
    }

    @Test
    fun `Q410 different non-container roots are one replace`() {
        val changes = generateDiff(1, 2)
        assertEquals(1, changes.size)
        assertEquals("", changes[0].path)
        assertEquals(DiffAction.EDIT, changes[0].action)
        assertEquals(1, (changes[0].before() as Number).toInt())
        assertEquals(2, (changes[0].after() as Number).toInt())
    }

    @Test
    fun `Q412 null is a markdown scalar`() {
        val output = linkedMapOf(
            "changes" to listOf(
                linkedMapOf(
                    "action" to "remove",
                    "path" to "/info/description",
                    "type" to "breaking",
                    "before" to null,
                ),
            ),
        )
        val text = AsyncApiDiff(output, DiffOptions(output = DiffOutputFormat.MARKDOWN)).getOutputText()
        assertTrue("**Before**: null" in text, text)
        assertFalse("<details>" in text)
        assertNull(output["unused"])
    }

    @Test
    fun `blank override pointer is rejected`() {
        val spec = mapOf("asyncapi" to "2.0.0")
        assertFailsWith<DiffOverrideInvalidError> {
            diff(spec, spec, DiffOptions(overrides = mapOf("" to Classifier())))
        }
    }
}
