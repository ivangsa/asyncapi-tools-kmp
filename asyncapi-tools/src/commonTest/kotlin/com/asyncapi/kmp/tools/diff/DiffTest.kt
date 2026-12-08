package com.asyncapi.kmp.tools.diff

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * Upstream: packages/diff/test/main.spec.ts
 *
 * Dropped from the sibling wrapper file: `checks the instance` (JavaScript `instanceof`).
 */
class DiffTest {
    @Test
    fun `runs the diff function for spec v2`() = runTest {
        val output = diff(parseSpecResource("asyncapi.yml"), parseSpecResource("diffSpec.yml"))
        assertIs<AsyncApiDiff>(output)
        assertLoose(withoutAppliedTraits(parseDiffJson("expected-v2.json")), output.documentMap())
        assertLoose(withoutAppliedTraits(parseDiffJson("expected-v2-breaking.json")), output.breaking().map { it.toMap() })
        assertLoose(withoutAppliedTraits(parseDiffJson("expected-v2-nonbreaking.json")), output.nonBreaking().map { it.toMap() })
    }

    @Test
    fun `throws on incompatible documents`() = runTest {
        val error = assertFailsWith<DiffVersionMismatchError> {
            diff(parseSpecResource("asyncapi.yml"), parseSpecResource("asyncapi-v3.yml"))
        }
        assertEquals(VERSION_MESSAGE, error.message)
        assertEquals(DiffErrorCode.DIFF_VERSION_MISMATCH, error.code)
    }

    @Test
    fun `override applies to one call and not the next`() {
        val first = mapOf("asyncapi" to "2.1.0", "info" to mapOf("title" to "A", "version" to "1.0.0"))
        val second = mapOf("asyncapi" to "2.1.0", "info" to mapOf("title" to "A", "version" to "2.0.0"))
        val override = mapOf(
            "/info/version" to Classifier(ChangeType.BREAKING, ChangeType.BREAKING, ChangeType.NON_BREAKING),
        )
        val withOverride = diff(first, second, DiffOptions(overrides = override)).changes
            .first { it.path == "/info/version" }
        val builtin = diff(first, second).changes.first { it.path == "/info/version" }
        assertEquals(ChangeType.NON_BREAKING, withOverride.type)
        assertEquals(ChangeType.BREAKING, builtin.type)
    }

    @Test
    fun `runs the diff function for spec v3`() = runTest {
        val output = diff(parseSpecResource("asyncapi-v3.yml"), parseSpecResource("asyncapi-v3-diff.yml"))
        assertLoose(parseDiffJson("expected-v3.json"), output.documentMap())
    }

    @Test
    fun `runs the diff function with empty spec`() {
        val spec = mapOf("asyncapi" to "2.1.0")
        assertLoose(mapOf("changes" to emptyList<Any>()), diff(spec, spec).documentMap())
    }

    @Test
    fun `runs the diff function with overrided changes`() = runTest {
        val overrides = mapOf(
            "/channels/*" to Classifier(ChangeType.BREAKING, ChangeType.NON_BREAKING, ChangeType.UNCLASSIFIED),
            "/info/version" to Classifier(ChangeType.BREAKING, ChangeType.NON_BREAKING, ChangeType.UNCLASSIFIED),
        )
        val output = diff(
            parseSpecResource("asyncapi.yml"),
            parseSpecResource("diffSpec.yml"),
            DiffOptions(overrides = overrides),
        )
        assertLoose(withoutAppliedTraits(parseDiffJson("expected-v2-overrides.json")), output.documentMap())
    }

    @Test
    fun `checks output with array changes`() {
        assertLoose(parseDiffJson("expected-array.json"), diff(specDocument1(), specDocument2()).documentMap())
    }

    @Test
    fun `YAML checks output with array changes`() {
        val output = diff(specDocument1(), specDocument2(), DiffOptions(output = DiffOutputFormat.YAML))
        assertEquals(readDiffResource("yaml-array.txt"), output.getOutputText())
    }

    @Test
    fun `Markdown checks output with array changes`() {
        val output = diff(specDocument1(), specDocument2(), DiffOptions(output = DiffOutputFormat.MARKDOWN))
        assertEquals(readDiffResource("md-array.txt"), output.getOutputText())
    }
}

private const val VERSION_MESSAGE = "diff between different AsyncAPI version is not allowed"

private fun specDocument1(): Map<String, Any?> = linkedMapOf(
    "asyncapi" to "2.1.0",
    "servers" to linkedMapOf(
        "google" to linkedMapOf(
            "variables" to linkedMapOf(
                "port" to linkedMapOf("enum" to listOf(1, 2)),
            ),
        ),
    ),
)

private fun specDocument2(): Map<String, Any?> = linkedMapOf(
    "asyncapi" to "2.1.0",
    "servers" to linkedMapOf(
        "google" to linkedMapOf(
            "variables" to linkedMapOf(
                "port" to linkedMapOf("enum" to listOf(1)),
            ),
        ),
    ),
)
