package com.asyncapi.kmp.handlebars.parser

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertTrue

/**
 * Upstream: `spec/parser.js`. Compared strings are `print(ast)`.
 */
class ParserTest {
    private fun astFor(template: String): String = print(parse(template))

    @Test
    fun `parses simple mustaches`() {
        assertEquals("{{ NUMBER{123} [] }}\n", astFor("{{123}}"))
        assertEquals("{{ \"foo\" [] }}\n", astFor("{{\"foo\"}}"))
        assertEquals("{{ BOOLEAN{false} [] }}\n", astFor("{{false}}"))
        assertEquals("{{ BOOLEAN{true} [] }}\n", astFor("{{true}}"))
        assertEquals("{{ PATH:foo [] }}\n", astFor("{{foo}}"))
        assertEquals("{{ PATH:foo? [] }}\n", astFor("{{foo?}}"))
        assertEquals("{{ PATH:foo_ [] }}\n", astFor("{{foo_}}"))
        assertEquals("{{ PATH:foo- [] }}\n", astFor("{{foo-}}"))
        assertEquals("{{ PATH:foo: [] }}\n", astFor("{{foo:}}"))
    }

    @Test
    fun `parses simple mustaches with data`() {
        assertEquals("{{ @PATH:foo [] }}\n", astFor("{{@foo}}"))
    }

    @Test
    fun `parses simple mustaches with data paths`() {
        assertEquals("{{ @PATH:foo [] }}\n", astFor("{{@../foo}}"))
    }

    @Test
    fun `parses mustaches with paths`() {
        assertEquals("{{ PATH:foo/bar [] }}\n", astFor("{{foo/bar}}"))
    }

    // Upstream title uses `/`, which the JVM rejects in a method name.
    @Test
    fun `parses mustaches with this slash foo`() {
        assertEquals("{{ PATH:foo [] }}\n", astFor("{{this/foo}}"))
    }

    @Test
    fun `parses mustaches with - in a path`() {
        assertEquals("{{ PATH:foo-bar [] }}\n", astFor("{{foo-bar}}"))
    }

    // Upstream title uses `[]`, which the JVM rejects in a method name.
    @Test
    fun `parses mustaches with escaped brackets in a path`() {
        assertEquals("{{ PATH:foo[] [] }}\n", astFor("{{[foo[\\]]}}"))
    }

    // Upstream title uses `\`, which the JVM rejects in a method name.
    @Test
    fun `parses escaped backslash in path`() {
        assertEquals("{{ PATH:foo\\ [] }}\n", astFor("{{[foo\\\\]}}"))
    }

    @Test
    fun `parses mustaches with parameters`() {
        assertEquals("{{ PATH:foo [PATH:bar] }}\n", astFor("{{foo bar}}"))
    }

    @Test
    fun `parses mustaches with string parameters`() {
        assertEquals("{{ PATH:foo [PATH:bar, \"baz\"] }}\n", astFor("{{foo bar \"baz\" }}"))
    }

    @Test
    fun `parses mustaches with NUMBER parameters`() {
        assertEquals("{{ PATH:foo [NUMBER{1}] }}\n", astFor("{{foo 1}}"))
    }

    @Test
    fun `parses mustaches with BOOLEAN parameters`() {
        assertEquals("{{ PATH:foo [BOOLEAN{true}] }}\n", astFor("{{foo true}}"))
        assertEquals("{{ PATH:foo [BOOLEAN{false}] }}\n", astFor("{{foo false}}"))
    }

    @Test
    fun `parses mustaches with undefined and null paths`() {
        assertEquals("{{ UNDEFINED [] }}\n", astFor("{{undefined}}"))
        assertEquals("{{ NULL [] }}\n", astFor("{{null}}"))
    }

    @Test
    fun `parses mustaches with undefined and null parameters`() {
        assertEquals("{{ PATH:foo [UNDEFINED, NULL] }}\n", astFor("{{foo undefined null}}"))
    }

    @Test
    fun `parses mustaches with DATA parameters`() {
        assertEquals("{{ PATH:foo [@PATH:bar] }}\n", astFor("{{foo @bar}}"))
    }

    @Test
    fun `parses mustaches with hash arguments`() {
        assertEquals("{{ PATH:foo [] HASH{bar=PATH:baz} }}\n", astFor("{{foo bar=baz}}"))
        assertEquals("{{ PATH:foo [] HASH{bar=NUMBER{1}} }}\n", astFor("{{foo bar=1}}"))
        assertEquals("{{ PATH:foo [] HASH{bar=BOOLEAN{true}} }}\n", astFor("{{foo bar=true}}"))
        assertEquals("{{ PATH:foo [] HASH{bar=BOOLEAN{false}} }}\n", astFor("{{foo bar=false}}"))
        assertEquals("{{ PATH:foo [] HASH{bar=@PATH:baz} }}\n", astFor("{{foo bar=@baz}}"))
        assertEquals("{{ PATH:foo [] HASH{bar=PATH:baz, bat=PATH:bam} }}\n", astFor("{{foo bar=baz bat=bam}}"))
        assertEquals("{{ PATH:foo [] HASH{bar=PATH:baz, bat=\"bam\"} }}\n", astFor("{{foo bar=baz bat=\"bam\"}}"))
        assertEquals("{{ PATH:foo [] HASH{bat=\"bam\"} }}\n", astFor("{{foo bat='bam'}}"))
        assertEquals(
            "{{ PATH:foo [PATH:omg] HASH{bar=PATH:baz, bat=\"bam\"} }}\n",
            astFor("{{foo omg bar=baz bat=\"bam\"}}"),
        )
        assertEquals(
            "{{ PATH:foo [PATH:omg] HASH{bar=PATH:baz, bat=\"bam\", baz=NUMBER{1}} }}\n",
            astFor("{{foo omg bar=baz bat=\"bam\" baz=1}}"),
        )
        assertEquals(
            "{{ PATH:foo [PATH:omg] HASH{bar=PATH:baz, bat=\"bam\", baz=BOOLEAN{true}} }}\n",
            astFor("{{foo omg bar=baz bat=\"bam\" baz=true}}"),
        )
        assertEquals(
            "{{ PATH:foo [PATH:omg] HASH{bar=PATH:baz, bat=\"bam\", baz=BOOLEAN{false}} }}\n",
            astFor("{{foo omg bar=baz bat=\"bam\" baz=false}}"),
        )
    }

    @Test
    fun `parses contents followed by a mustache`() {
        assertEquals("CONTENT[ 'foo bar ' ]\n{{ PATH:baz [] }}\n", astFor("foo bar {{baz}}"))
    }

    @Test
    fun `parses a partial`() {
        assertEquals("{{> PARTIAL:foo }}\n", astFor("{{> foo }}"))
        assertEquals("{{> PARTIAL:foo }}\n", astFor("{{> \"foo\" }}"))
        assertEquals("{{> PARTIAL:1 }}\n", astFor("{{> 1 }}"))
    }

    @Test
    fun `parses a partial with context`() {
        assertEquals("{{> PARTIAL:foo PATH:bar }}\n", astFor("{{> foo bar}}"))
    }

    @Test
    fun `parses a partial with hash`() {
        assertEquals("{{> PARTIAL:foo HASH{bar=PATH:bat} }}\n", astFor("{{> foo bar=bat}}"))
    }

    @Test
    fun `parses a partial with context and hash`() {
        assertEquals("{{> PARTIAL:foo PATH:bar HASH{bat=PATH:baz} }}\n", astFor("{{> foo bar bat=baz}}"))
    }

    @Test
    fun `parses a partial with a complex name`() {
        assertEquals("{{> PARTIAL:shared/partial?.bar }}\n", astFor("{{> shared/partial?.bar}}"))
    }

    @Test
    fun `parsers partial blocks`() {
        assertEquals(
            "{{> PARTIAL BLOCK:foo PROGRAM:\n  CONTENT[ 'bar' ]\n }}\n",
            astFor("{{#> foo}}bar{{/foo}}"),
        )
    }

    @Test
    fun `should handle parser block mismatch`() {
        val message = assertFails { astFor("{{#> goodbyes}}{{/hellos}}") }.message.orEmpty()
        assertTrue(message.contains("goodbyes doesn't match hellos"), message)
    }

    @Test
    fun `parsers partial blocks with arguments`() {
        assertEquals(
            "{{> PARTIAL BLOCK:foo PATH:context HASH{hash=PATH:value} PROGRAM:\n  CONTENT[ 'bar' ]\n }}\n",
            astFor("{{#> foo context hash=value}}bar{{/foo}}"),
        )
    }

    @Test
    fun `parses a comment`() {
        assertEquals("{{! ' this is a comment ' }}\n", astFor("{{! this is a comment }}"))
    }

    @Test
    fun `parses a multi-line comment`() {
        assertEquals("{{! '\nthis is a multi-line comment\n' }}\n", astFor("{{!\nthis is a multi-line comment\n}}"))
    }

    @Test
    fun `parses an inverse section`() {
        assertEquals(
            "BLOCK:\n  PATH:foo []\n  PROGRAM:\n    CONTENT[ ' bar ' ]\n  {{^}}\n    CONTENT[ ' baz ' ]\n",
            astFor("{{#foo}} bar {{^}} baz {{/foo}}"),
        )
    }

    @Test
    fun `parses an inverse (else-style) section`() {
        assertEquals(
            "BLOCK:\n  PATH:foo []\n  PROGRAM:\n    CONTENT[ ' bar ' ]\n  {{^}}\n    CONTENT[ ' baz ' ]\n",
            astFor("{{#foo}} bar {{else}} baz {{/foo}}"),
        )
    }

    @Test
    fun `parses multiple inverse sections`() {
        assertEquals(
            "BLOCK:\n  PATH:foo []\n  PROGRAM:\n    CONTENT[ ' bar ' ]\n  {{^}}\n    BLOCK:\n      PATH:if [PATH:bar]\n      PROGRAM:\n      {{^}}\n        CONTENT[ ' baz ' ]\n",
            astFor("{{#foo}} bar {{else if bar}}{{else}} baz {{/foo}}"),
        )
    }

    @Test
    fun `parses empty blocks`() {
        assertEquals("BLOCK:\n  PATH:foo []\n  PROGRAM:\n", astFor("{{#foo}}{{/foo}}"))
    }

    @Test
    fun `parses empty blocks with empty inverse section`() {
        assertEquals("BLOCK:\n  PATH:foo []\n  PROGRAM:\n  {{^}}\n", astFor("{{#foo}}{{^}}{{/foo}}"))
    }

    @Test
    fun `parses empty blocks with empty inverse (else-style) section`() {
        assertEquals("BLOCK:\n  PATH:foo []\n  PROGRAM:\n  {{^}}\n", astFor("{{#foo}}{{else}}{{/foo}}"))
    }

    @Test
    fun `parses non-empty blocks with empty inverse section`() {
        assertEquals(
            "BLOCK:\n  PATH:foo []\n  PROGRAM:\n    CONTENT[ ' bar ' ]\n  {{^}}\n",
            astFor("{{#foo}} bar {{^}}{{/foo}}"),
        )
    }

    @Test
    fun `parses non-empty blocks with empty inverse (else-style) section`() {
        assertEquals(
            "BLOCK:\n  PATH:foo []\n  PROGRAM:\n    CONTENT[ ' bar ' ]\n  {{^}}\n",
            astFor("{{#foo}} bar {{else}}{{/foo}}"),
        )
    }

    @Test
    fun `parses empty blocks with non-empty inverse section`() {
        assertEquals(
            "BLOCK:\n  PATH:foo []\n  PROGRAM:\n  {{^}}\n    CONTENT[ ' bar ' ]\n",
            astFor("{{#foo}}{{^}} bar {{/foo}}"),
        )
    }

    @Test
    fun `parses empty blocks with non-empty inverse (else-style) section`() {
        assertEquals(
            "BLOCK:\n  PATH:foo []\n  PROGRAM:\n  {{^}}\n    CONTENT[ ' bar ' ]\n",
            astFor("{{#foo}}{{else}} bar {{/foo}}"),
        )
    }

    @Test
    fun `parses a standalone inverse section`() {
        assertEquals("BLOCK:\n  PATH:foo []\n  {{^}}\n    CONTENT[ 'bar' ]\n", astFor("{{^foo}}bar{{/foo}}"))
    }

    @Test
    fun `throws on old inverse section`() {
        assertFails { astFor("{{else foo}}bar{{/foo}}") }
    }

    @Test
    fun `parses block with block params`() {
        assertEquals(
            "BLOCK:\n  PATH:foo []\n  PROGRAM:\n    BLOCK PARAMS: [ bar baz ]\n    CONTENT[ 'content' ]\n",
            astFor("{{#foo as |bar baz|}}content{{/foo}}"),
        )
    }

    @Test
    fun `parses inverse block with block params`() {
        assertEquals(
            "BLOCK:\n  PATH:foo []\n  {{^}}\n    BLOCK PARAMS: [ bar baz ]\n    CONTENT[ 'content' ]\n",
            astFor("{{^foo as |bar baz|}}content{{/foo}}"),
        )
    }

    @Test
    fun `parses chained inverse block with block params`() {
        assertEquals(
            "BLOCK:\n  PATH:foo []\n  PROGRAM:\n  {{^}}\n    BLOCK:\n      PATH:foo []\n      PROGRAM:\n        BLOCK PARAMS: [ bar baz ]\n        CONTENT[ 'content' ]\n",
            astFor("{{#foo}}{{else foo as |bar baz|}}content{{/foo}}"),
        )
    }

    @Test
    fun `raises if there's a Parse error`() {
        assertTrue(assertFails { astFor("foo{{^}}bar") }.message.orEmpty().contains("Parse error on line 1"))
        assertTrue(assertFails { astFor("{{foo}") }.message.orEmpty().contains("Parse error on line 1"))
        assertTrue(assertFails { astFor("{{foo &}}") }.message.orEmpty().contains("Parse error on line 1"))
        assertTrue(
            assertFails { astFor("{{#goodbyes}}{{/hellos}}") }.message.orEmpty().contains("goodbyes doesn't match hellos"),
        )
        assertTrue(
            assertFails { astFor("{{{{goodbyes}}}} {{{{/hellos}}}}") }.message.orEmpty()
                .contains("goodbyes doesn't match hellos"),
        )
    }

    @Test
    fun `should handle invalid paths`() {
        assertTrue(
            assertFails { astFor("{{foo/../bar}}") }.message.orEmpty().contains("Invalid path: foo/.. - 1:2"),
        )
        assertTrue(
            assertFails { astFor("{{foo/./bar}}") }.message.orEmpty().contains("Invalid path: foo/. - 1:2"),
        )
        assertTrue(
            assertFails { astFor("{{foo/this/bar}}") }.message.orEmpty().contains("Invalid path: foo/this - 1:2"),
        )
    }

    @Test
    fun `knows how to report the correct line number in errors`() {
        assertTrue(assertFails { astFor("hello\nmy\n{{foo}") }.message.orEmpty().contains("Parse error on line 3"))
        assertTrue(assertFails { astFor("hello\n\nmy\n\n{{foo}") }.message.orEmpty().contains("Parse error on line 5"))
    }

    @Test
    fun `knows how to report the correct line number in errors when the first character is a newline`() {
        assertTrue(
            assertFails { astFor("\n\nhello\n\nmy\n\n{{foo}") }.message.orEmpty().contains("Parse error on line 7"),
        )
    }

    @Test
    fun `can pass through an already-compiled AST`() {
        val program = Program(
            body = mutableListOf(ContentStatement(original = "Hello", value = "Hello", loc = null)),
        )
        assertEquals("CONTENT[ 'Hello' ]\n", print(parse(program)))
    }

    @Test
    fun `should parse block directives`() {
        assertEquals("DIRECTIVE BLOCK:\n  PATH:foo []\n  PROGRAM:\n", astFor("{{#* foo}}{{/foo}}"))
    }

    @Test
    fun `should parse directives`() {
        assertEquals("{{ DIRECTIVE PATH:foo [] }}\n", astFor("{{* foo}}"))
    }

    @Test
    fun `should fail if directives have inverse`() {
        assertTrue(assertFails { astFor("{{#* foo}}{{^}}{{/foo}}") }.message.orEmpty().contains("Unexpected inverse"))
    }

    @Test
    fun `GH1024 - should track program location properly`() {
        val p = parse(
            "\n" +
                "  {{#if foo}}\n" +
                "    {{bar}}\n" +
                "       {{else}}    {{baz}}\n" +
                "\n" +
                "     {{/if}}\n" +
                "    ",
        )
        assertEquals(
            "{\"start\":{\"line\":1,\"column\":0},\"end\":{\"line\":7,\"column\":4}}",
            locJson(p.loc),
        )
        val block = p.body[1] as BlockStatement
        assertEquals(
            "{\"start\":{\"line\":2,\"column\":13},\"end\":{\"line\":4,\"column\":7}}",
            locJson(block.program!!.loc),
        )
        assertEquals(
            "{\"start\":{\"line\":4,\"column\":15},\"end\":{\"line\":6,\"column\":5}}",
            locJson(block.inverse!!.loc),
        )
    }
}

private fun locJson(loc: SourceLocation?): String {
    val value = loc ?: throw AssertionError("missing loc")
    return "{\"start\":{\"line\":${value.start.line},\"column\":${value.start.column}},\"end\":{\"line\":${value.end.line},\"column\":${value.end.column}}}"
}
