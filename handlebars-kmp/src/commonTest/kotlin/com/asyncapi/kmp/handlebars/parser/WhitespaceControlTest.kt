package com.asyncapi.kmp.handlebars.parser

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Parse-only parts of `spec/whitespace-control.js`. Cases that assert rendered text need the
 * runtime (H.003) and are not ported here. Stripping is checked on the AST instead.
 */
class WhitespaceControlTest {
    @Test
    fun `should strip whitespace around mustache calls`() {
        assertStrip(" {{~foo~}} ", "", "")
        assertStrip(" {{~foo}} ", "", " ")
        assertStrip(" {{foo~}} ", " ", "")
        assertStrip(" {{~&foo~}} ", "", "")
        assertStrip(" {{~{foo}~}} ", "", "")
        val ast = parse("1\n{{foo~}} \n\n 23\n{{bar}}4")
        assertEquals("1\n", (ast.body[0] as ContentStatement).value)
        assertEquals("23\n", (ast.body[2] as ContentStatement).value)
        assertEquals("4", (ast.body[4] as ContentStatement).value)
    }

    @Test
    fun `should only strip whitespace once`() {
        // Renders as `barbar bar `: the closing `~` eats the space after the first mustache,
        // and the later mustaches do not strip again.
        val ast = parse(" {{~foo~}} {{foo}} {{foo}} ")
        assertEquals("", (ast.body[0] as ContentStatement).value)
        assertEquals("", (ast.body[2] as ContentStatement).value)
        assertEquals(" ", (ast.body[4] as ContentStatement).value)
        assertEquals(" ", (ast.body[6] as ContentStatement).value)
    }

    @Test
    fun `should strip whitespace in linear time`() {
        val spaces = " ".repeat(100_000)
        val ast = parse(spaces + "x" + spaces + "{{~foo}}")
        assertEquals(spaces + "x", (ast.body[0] as ContentStatement).value)
    }

    @Test
    fun `should detect standalone lines in linear time`() {
        val newlines = "\n".repeat(100_000)
        val first = parse(newlines + "x{{foo}}")
        assertEquals(newlines + "x", (first.body[0] as ContentStatement).value)
        val second = parse("{{foo}}" + newlines + "x{{foo}}")
        assertEquals(newlines + "x", (second.body[1] as ContentStatement).value)
    }

    @Test
    fun `should detect standalone with multiple trailing newlines`() {
        // upstream regex is true for "foo\n\n", "foo\n  \n  ", "\n\n": the tag line is standalone
        for (prefix in listOf("foo\n\n", "foo\n  \n  ", "\n\n")) {
            val ast = parse("$prefix{{#if a}}\nbody\n{{/if}}\n")
            val block = ast.body.filterIsInstance<BlockStatement>().single()
            assertEquals("body\n", (block.program!!.body[0] as ContentStatement).value, prefix)
        }
        // not standalone: no newline in the trailing whitespace run
        val ast = parse("foo  {{#if a}}\nbody\n{{/if}}")
        val block = ast.body.filterIsInstance<BlockStatement>().single()
        assertEquals("\nbody\n", (block.program!!.body[0] as ContentStatement).value)
    }

    @Test
    fun `should detect standalone with leading newline mirror`() {
        // upstream `/^\s*?\r?\n/`: whitespace up to the first newline after the tag is stripped
        val expected = mapOf("\n\nfoo" to "\nfoo", "  \r\n  foo" to "  foo", " \n\n" to "\n")
        for ((suffix, value) in expected) {
            val ast = parse("x\n{{! c }}$suffix")
            assertEquals(value, (ast.body.last() as ContentStatement).value, suffix)
        }
        // no newline between the tag and the text: not standalone
        val ast = parse("x\n{{! c }}  foo\n")
        assertEquals("  foo\n", (ast.body.last() as ContentStatement).value)
    }

    @Test
    fun `should find partial indentation in linear time`() {
        val spaces = " ".repeat(100_000)
        val ast = parse(spaces + "x\n  {{> dude}}\n")
        assertEquals(spaces + "x\n", (ast.body[0] as ContentStatement).value)
        assertEquals("  ", (ast.body[1] as PartialStatement).indent)
        assertEquals("", (ast.body[2] as ContentStatement).value)
    }
}

private fun assertStrip(template: String, left: String, right: String) {
    val ast = parse(template)
    assertEquals(left, (ast.body[0] as ContentStatement).value, template)
    assertEquals(right, (ast.body[2] as ContentStatement).value, template)
}
