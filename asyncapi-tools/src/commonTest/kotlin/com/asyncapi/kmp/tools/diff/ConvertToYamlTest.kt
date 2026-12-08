package com.asyncapi.kmp.tools.diff

import com.asyncapi.kmp.tools.diff.internal.DiffYaml
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Upstream: packages/diff/test/helpers/output/convertToYAML.spec.ts
 *
 * The second `should return YAML with mock array` is suffixed with the input shape.
 */
class ConvertToYamlTest {
    @Test
    fun `should return YAML with mock object`() {
        assertEquals("hello: world\n", DiffYaml.emit(linkedMapOf("hello" to "world")))
    }

    @Test
    fun `should return YAML with mock array of strings`() {
        assertEquals("- hello\n- world\n", DiffYaml.emit(listOf("hello", "world")))
    }

    @Test
    fun `should return YAML with mock array of mixed values`() {
        assertEquals(
            "- hello\n- hello: world\n",
            DiffYaml.emit(listOf("hello", linkedMapOf("hello" to "world"))),
        )
    }
}
