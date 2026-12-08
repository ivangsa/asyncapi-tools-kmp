package com.asyncapi.kmp.tools.diff

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Upstream: packages/diff/test/asycnapidiff.spec.ts
 *
 * Dropped: `checks the instance`.
 * Markdown subtype cases render `expected-v2.json` (upstream `diffOutput`), which keeps fixture key order.
 */
class AsyncApiDiffTest {
    @Test
    fun `JSON checks the original output`() {
        assertLoose(wrapperInput(), AsyncApiDiff(wrapperInput(), json).documentMap())
    }

    @Test
    fun `JSON returns breaking changes`() {
        assertLoose(
            listOf(linkedMapOf("type" to "breaking", "path" to "/servers")),
            AsyncApiDiff(wrapperInput(), json).renderedList("breaking"),
        )
    }

    @Test
    fun `JSON returns non-breaking changes`() {
        assertLoose(
            listOf(linkedMapOf("type" to "non-breaking", "path" to "/channels")),
            AsyncApiDiff(wrapperInput(), json).renderedList("non-breaking"),
        )
    }

    @Test
    fun `JSON returns unclassified changes`() {
        assertLoose(
            listOf(linkedMapOf("type" to "unclassified", "path" to "/info")),
            AsyncApiDiff(wrapperInput(), json).renderedList("unclassified"),
        )
    }

    @Test
    fun `YAML checks the original output`() {
        assertEquals(readDiffResource("yaml-output.txt"), AsyncApiDiff(wrapperInput(), yaml).getOutputText())
    }

    @Test
    fun `YAML returns breaking changes`() {
        assertEquals(readDiffResource("yaml-breaking.txt"), AsyncApiDiff(wrapperInput(), yaml).breakingText())
    }

    @Test
    fun `YAML returns non-breaking changes`() {
        assertEquals(readDiffResource("yaml-nonbreaking.txt"), AsyncApiDiff(wrapperInput(), yaml).nonBreakingText())
    }

    @Test
    fun `YAML returns unclassified changes`() {
        assertEquals(readDiffResource("yaml-unclassified.txt"), AsyncApiDiff(wrapperInput(), yaml).unclassifiedText())
    }

    @Test
    fun `Markdown returns the original full output`() {
        assertEquals(readDiffResource("md-output.txt"), AsyncApiDiff(wrapperInput(), markdown).getOutputText())
    }

    @Test
    fun `Markdown returns breaking changes`() {
        assertEquals(readDiffResource("md-breaking.txt"), AsyncApiDiff(wrapperInput(), markdown).breakingText())
    }

    @Test
    fun `Markdown returns non-breaking changes`() {
        assertEquals(readDiffResource("md-nonbreaking.txt"), AsyncApiDiff(wrapperInput(), markdown).nonBreakingText())
    }

    @Test
    fun `Markdown returns unclassified changes`() {
        assertEquals(readDiffResource("md-unclassified.txt"), AsyncApiDiff(wrapperInput(), markdown).unclassifiedText())
    }

    @Test
    fun `Markdown returns changes using subtype JSON as the default`() {
        val output = parseDiffJson("expected-v2.json") as Map<String, Any?>
        val diff = AsyncApiDiff(output, DiffOptions(output = DiffOutputFormat.MARKDOWN))
        assertEquals(readDiffResource("md-json-subtype.txt"), diff.getOutputText())
    }

    @Test
    fun `Markdown returns changes using subtype YAML`() {
        val output = parseDiffJson("expected-v2.json") as Map<String, Any?>
        val diff = AsyncApiDiff(
            output,
            DiffOptions(output = DiffOutputFormat.MARKDOWN, markdownSubtype = MarkdownSubtype.YAML),
        )
        assertEquals(readDiffResource("md-yaml-subtype.txt"), diff.getOutputText())
    }
}

private val json = DiffOptions()
private val yaml = DiffOptions(output = DiffOutputFormat.YAML)
private val markdown = DiffOptions(output = DiffOutputFormat.MARKDOWN)

private fun wrapperInput(): Map<String, Any?> = linkedMapOf(
    "changes" to listOf(
        linkedMapOf("type" to "breaking", "path" to "/servers"),
        linkedMapOf("type" to "non-breaking", "path" to "/channels"),
        linkedMapOf("type" to "unclassified", "path" to "/info"),
    ),
)
