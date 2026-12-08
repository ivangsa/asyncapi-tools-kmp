package com.asyncapi.kmp.handlebars.parser

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Upstream: `spec/tokenizer.js`. Names are the `it(...)` titles.
 * The second "partial space at the });" case is renamed: upstream registers that title twice.
 * Titles that contain `/ \ [ ] . ; :` spell those characters out: the JVM rejects them in a method name.
 */
class TokenizerTest {
    @Test
    fun `tokenizes a simple mustache as "OPEN ID CLOSE"`() {
        val result = tokenize("{{foo}}")
        assertNames(result, "OPEN", "ID", "CLOSE")
        assertToken(result[1], "ID", "foo")
    }

    @Test
    fun `supports unescaping with &`() {
        val result = tokenize("{{&bar}}")
        assertNames(result, "OPEN", "ID", "CLOSE")
        assertToken(result[0], "OPEN", "{{&")
        assertToken(result[1], "ID", "bar")
    }

    @Test
    fun `supports unescaping with {{{`() {
        val result = tokenize("{{{bar}}}")
        assertNames(result, "OPEN_UNESCAPED", "ID", "CLOSE_UNESCAPED")
        assertToken(result[1], "ID", "bar")
    }

    @Test
    fun `supports escaping delimiters`() {
        val result = tokenize("{{foo}} \\{{bar}} {{baz}}")
        assertNames(result, "OPEN", "ID", "CLOSE", "CONTENT", "CONTENT", "OPEN", "ID", "CLOSE")
        assertToken(result[3], "CONTENT", " ")
        assertToken(result[4], "CONTENT", "{{bar}} ")
    }

    @Test
    fun `supports escaping multiple delimiters`() {
        val result = tokenize("{{foo}} \\{{bar}} \\{{baz}}")
        assertNames(result, "OPEN", "ID", "CLOSE", "CONTENT", "CONTENT", "CONTENT")
        assertToken(result[3], "CONTENT", " ")
        assertToken(result[4], "CONTENT", "{{bar}} ")
        assertToken(result[5], "CONTENT", "{{baz}}")
    }

    @Test
    fun `supports escaping a triple stash`() {
        val result = tokenize("{{foo}} \\{{{bar}}} {{baz}}")
        assertNames(result, "OPEN", "ID", "CLOSE", "CONTENT", "CONTENT", "OPEN", "ID", "CLOSE")
        assertToken(result[4], "CONTENT", "{{{bar}}} ")
    }

    @Test
    fun `supports escaping escape character`() {
        val result = tokenize("{{foo}} \\\\{{bar}} {{baz}}")
        assertNames(result, "OPEN", "ID", "CLOSE", "CONTENT", "OPEN", "ID", "CLOSE", "CONTENT", "OPEN", "ID", "CLOSE")
        assertToken(result[3], "CONTENT", " \\")
        assertToken(result[5], "ID", "bar")
    }

    @Test
    fun `supports escaping multiple escape characters`() {
        val result = tokenize("{{foo}} \\\\{{bar}} \\\\{{baz}}")
        assertNames(
            result,
            "OPEN", "ID", "CLOSE", "CONTENT", "OPEN", "ID", "CLOSE", "CONTENT", "OPEN", "ID", "CLOSE",
        )
        assertToken(result[3], "CONTENT", " \\")
        assertToken(result[5], "ID", "bar")
        assertToken(result[7], "CONTENT", " \\")
        assertToken(result[9], "ID", "baz")
    }

    @Test
    fun `supports escaped mustaches after escaped escape characters`() {
        val result = tokenize("{{foo}} \\\\{{bar}} \\{{baz}}")
        assertNames(result, "OPEN", "ID", "CLOSE", "CONTENT", "OPEN", "ID", "CLOSE", "CONTENT", "CONTENT", "CONTENT")
        assertToken(result[3], "CONTENT", " \\")
        assertToken(result[4], "OPEN", "{{")
        assertToken(result[5], "ID", "bar")
        assertToken(result[7], "CONTENT", " ")
        assertToken(result[8], "CONTENT", "{{baz}}")
    }

    @Test
    fun `supports escaped escape characters after escaped mustaches`() {
        val result = tokenize("{{foo}} \\{{bar}} \\\\{{baz}}")
        assertNames(result, "OPEN", "ID", "CLOSE", "CONTENT", "CONTENT", "CONTENT", "OPEN", "ID", "CLOSE")
        assertToken(result[4], "CONTENT", "{{bar}} ")
        assertToken(result[5], "CONTENT", "\\")
        assertToken(result[6], "OPEN", "{{")
        assertToken(result[7], "ID", "baz")
    }

    @Test
    fun `supports escaped escape character on a triple stash`() {
        val result = tokenize("{{foo}} \\\\{{{bar}}} {{baz}}")
        assertNames(
            result,
            "OPEN", "ID", "CLOSE", "CONTENT", "OPEN_UNESCAPED", "ID", "CLOSE_UNESCAPED", "CONTENT", "OPEN", "ID", "CLOSE",
        )
        assertToken(result[3], "CONTENT", " \\")
        assertToken(result[5], "ID", "bar")
    }

    @Test
    fun `tokenizes a simple path`() {
        assertNames(tokenize("{{foo/bar}}"), "OPEN", "ID", "SEP", "ID", "CLOSE")
    }

    @Test
    fun `allows dot notation`() {
        assertNames(tokenize("{{foo.bar}}"), "OPEN", "ID", "SEP", "ID", "CLOSE")
        assertNames(tokenize("{{foo.bar.baz}}"), "OPEN", "ID", "SEP", "ID", "SEP", "ID", "CLOSE")
    }

    // Upstream title uses `[]`, which the JVM rejects in a method name.
    @Test
    fun `allows path literals with brackets`() {
        assertNames(tokenize("{{foo.[bar]}}"), "OPEN", "ID", "SEP", "ID", "CLOSE")
    }

    // Upstream title uses `[]`, which the JVM rejects in a method name.
    @Test
    fun `allows multiple path literals on a line with brackets`() {
        assertNames(
            tokenize("{{foo.[bar]}}{{foo.[baz]}}"),
            "OPEN", "ID", "SEP", "ID", "CLOSE", "OPEN", "ID", "SEP", "ID", "CLOSE",
        )
    }

    // Upstream title uses `[]`, which the JVM rejects in a method name.
    @Test
    fun `allows escaped literals in brackets`() {
        assertNames(tokenize("{{foo.[bar\\]]}}"), "OPEN", "ID", "SEP", "ID", "CLOSE")
    }

    // Upstream title uses `.`, which the JVM rejects in a method name.
    @Test
    fun `tokenizes {{dot}} as OPEN ID CLOSE`() {
        assertNames(tokenize("{{.}}"), "OPEN", "ID", "CLOSE")
    }

    @Test
    fun `tokenizes a path as "OPEN (ID SEP)* ID CLOSE"`() {
        val result = tokenize("{{../foo/bar}}")
        assertNames(result, "OPEN", "ID", "SEP", "ID", "SEP", "ID", "CLOSE")
        assertToken(result[1], "ID", "..")
    }

    // Upstream title uses `.`, which the JVM rejects in a method name.
    @Test
    fun `tokenizes a path with dot dot as a parent path`() {
        val result = tokenize("{{../foo.bar}}")
        assertNames(result, "OPEN", "ID", "SEP", "ID", "SEP", "ID", "CLOSE")
        assertToken(result[1], "ID", "..")
    }

    // Upstream title uses `/`, which the JVM rejects in a method name.
    @Test
    fun `tokenizes a path with this slash foo as OPEN ID SEP ID CLOSE`() {
        val result = tokenize("{{this/foo}}")
        assertNames(result, "OPEN", "ID", "SEP", "ID", "CLOSE")
        assertToken(result[1], "ID", "this")
        assertToken(result[3], "ID", "foo")
    }

    @Test
    fun `tokenizes a simple mustache with spaces as "OPEN ID CLOSE"`() {
        val result = tokenize("{{  foo  }}")
        assertNames(result, "OPEN", "ID", "CLOSE")
        assertToken(result[1], "ID", "foo")
    }

    @Test
    fun `tokenizes a simple mustache with line breaks as "OPEN ID ID CLOSE"`() {
        val result = tokenize("{{  foo  \n   bar }}")
        assertNames(result, "OPEN", "ID", "ID", "CLOSE")
        assertToken(result[1], "ID", "foo")
    }

    @Test
    fun `tokenizes raw content as "CONTENT"`() {
        val result = tokenize("foo {{ bar }} baz")
        assertNames(result, "CONTENT", "OPEN", "ID", "CLOSE", "CONTENT")
        assertToken(result[0], "CONTENT", "foo ")
        assertToken(result[4], "CONTENT", " baz")
    }

    @Test
    fun `tokenizes a partial as "OPEN_PARTIAL ID CLOSE"`() {
        assertNames(tokenize("{{> foo}}"), "OPEN_PARTIAL", "ID", "CLOSE")
    }

    @Test
    fun `tokenizes a partial with context as "OPEN_PARTIAL ID ID CLOSE"`() {
        assertNames(tokenize("{{> foo bar }}"), "OPEN_PARTIAL", "ID", "ID", "CLOSE")
    }

    @Test
    fun `tokenizes a partial without spaces as "OPEN_PARTIAL ID CLOSE"`() {
        assertNames(tokenize("{{>foo}}"), "OPEN_PARTIAL", "ID", "CLOSE")
    }

    // Upstream title uses `;`, which the JVM rejects in a method name.
    @Test
    fun `tokenizes a partial space at the end as "OPEN_PARTIAL ID CLOSE"`() {
        assertNames(tokenize("{{>foo  }}"), "OPEN_PARTIAL", "ID", "CLOSE")
    }

    // Upstream title uses `;`, which the JVM rejects in a method name. Second copy of that title.
    @Test
    fun `tokenizes a partial space at the end as "OPEN_PARTIAL ID CLOSE" path`() {
        assertNames(tokenize("{{>foo/bar.baz  }}"), "OPEN_PARTIAL", "ID", "SEP", "ID", "SEP", "ID", "CLOSE")
    }

    @Test
    fun `tokenizes partial block declarations`() {
        assertNames(tokenize("{{#> foo}}"), "OPEN_PARTIAL_BLOCK", "ID", "CLOSE")
    }

    @Test
    fun `tokenizes a comment as "COMMENT"`() {
        val result = tokenize("foo {{! this is a comment }} bar {{ baz }}")
        assertNames(result, "CONTENT", "COMMENT", "CONTENT", "OPEN", "ID", "CLOSE")
        assertToken(result[1], "COMMENT", "{{! this is a comment }}")
    }

    @Test
    fun `tokenizes a block comment as "COMMENT"`() {
        val result = tokenize("foo {{!-- this is a {{comment}} --}} bar {{ baz }}")
        assertNames(result, "CONTENT", "COMMENT", "CONTENT", "OPEN", "ID", "CLOSE")
        assertToken(result[1], "COMMENT", "{{!-- this is a {{comment}} --}}")
    }

    @Test
    fun `tokenizes a block comment with whitespace as "COMMENT"`() {
        val result = tokenize("foo {{!-- this is a\n{{comment}}\n--}} bar {{ baz }}")
        assertNames(result, "CONTENT", "COMMENT", "CONTENT", "OPEN", "ID", "CLOSE")
        assertToken(result[1], "COMMENT", "{{!-- this is a\n{{comment}}\n--}}")
    }

    // Upstream title uses `.`, which the JVM rejects in a method name.
    @Test
    fun `tokenizes open and closing blocks as OPEN_BLOCK, ID, CLOSE dot dot dot, OPEN_ENDBLOCK ID CLOSE`() {
        assertNames(
            tokenize("{{#foo}}content{{/foo}}"),
            "OPEN_BLOCK", "ID", "CLOSE", "CONTENT", "OPEN_ENDBLOCK", "ID", "CLOSE",
        )
    }

    @Test
    fun `tokenizes directives`() {
        assertNames(
            tokenize("{{#*foo}}content{{/foo}}"),
            "OPEN_BLOCK", "ID", "CLOSE", "CONTENT", "OPEN_ENDBLOCK", "ID", "CLOSE",
        )
        assertNames(tokenize("{{*foo}}"), "OPEN", "ID", "CLOSE")
    }

    @Test
    fun `tokenizes inverse sections as "INVERSE"`() {
        assertNames(tokenize("{{^}}"), "INVERSE")
        assertNames(tokenize("{{else}}"), "INVERSE")
        assertNames(tokenize("{{ else }}"), "INVERSE")
    }

    @Test
    fun `tokenizes inverse sections with ID as "OPEN_INVERSE ID CLOSE"`() {
        val result = tokenize("{{^foo}}")
        assertNames(result, "OPEN_INVERSE", "ID", "CLOSE")
        assertToken(result[1], "ID", "foo")
    }

    @Test
    fun `tokenizes inverse sections with ID and spaces as "OPEN_INVERSE ID CLOSE"`() {
        val result = tokenize("{{^ foo  }}")
        assertNames(result, "OPEN_INVERSE", "ID", "CLOSE")
        assertToken(result[1], "ID", "foo")
    }

    @Test
    fun `tokenizes mustaches with params as "OPEN ID ID ID CLOSE"`() {
        val result = tokenize("{{ foo bar baz }}")
        assertNames(result, "OPEN", "ID", "ID", "ID", "CLOSE")
        assertToken(result[1], "ID", "foo")
        assertToken(result[2], "ID", "bar")
        assertToken(result[3], "ID", "baz")
    }

    @Test
    fun `tokenizes mustaches with String params as "OPEN ID ID STRING CLOSE"`() {
        val result = tokenize("{{ foo bar \"baz\" }}")
        assertNames(result, "OPEN", "ID", "ID", "STRING", "CLOSE")
        assertToken(result[3], "STRING", "baz")
    }

    @Test
    fun `tokenizes mustaches with String params using single quotes as "OPEN ID ID STRING CLOSE"`() {
        val result = tokenize("{{ foo bar 'baz' }}")
        assertNames(result, "OPEN", "ID", "ID", "STRING", "CLOSE")
        assertToken(result[3], "STRING", "baz")
    }

    @Test
    fun `tokenizes String params with spaces inside as "STRING"`() {
        val result = tokenize("{{ foo bar \"baz bat\" }}")
        assertNames(result, "OPEN", "ID", "ID", "STRING", "CLOSE")
        assertToken(result[3], "STRING", "baz bat")
    }

    @Test
    fun `tokenizes String params with escapes quotes as STRING`() {
        val result = tokenize("{{ foo \"bar\\\"baz\" }}")
        assertNames(result, "OPEN", "ID", "STRING", "CLOSE")
        assertToken(result[2], "STRING", "bar\"baz")
    }

    @Test
    fun `tokenizes String params using single quotes with escapes quotes as STRING`() {
        val result = tokenize("{{ foo 'bar\\'baz' }}")
        assertNames(result, "OPEN", "ID", "STRING", "CLOSE")
        assertToken(result[2], "STRING", "bar'baz")
    }

    @Test
    fun `tokenizes numbers`() {
        var result = tokenize("{{ foo 1 }}")
        assertNames(result, "OPEN", "ID", "NUMBER", "CLOSE")
        assertToken(result[2], "NUMBER", "1")
        result = tokenize("{{ foo 1.1 }}")
        assertNames(result, "OPEN", "ID", "NUMBER", "CLOSE")
        assertToken(result[2], "NUMBER", "1.1")
        result = tokenize("{{ foo -1 }}")
        assertNames(result, "OPEN", "ID", "NUMBER", "CLOSE")
        assertToken(result[2], "NUMBER", "-1")
        result = tokenize("{{ foo -1.1 }}")
        assertNames(result, "OPEN", "ID", "NUMBER", "CLOSE")
        assertToken(result[2], "NUMBER", "-1.1")
    }

    @Test
    fun `tokenizes booleans`() {
        var result = tokenize("{{ foo true }}")
        assertNames(result, "OPEN", "ID", "BOOLEAN", "CLOSE")
        assertToken(result[2], "BOOLEAN", "true")
        result = tokenize("{{ foo false }}")
        assertNames(result, "OPEN", "ID", "BOOLEAN", "CLOSE")
        assertToken(result[2], "BOOLEAN", "false")
    }

    @Test
    fun `tokenizes undefined and null`() {
        val result = tokenize("{{ foo undefined null }}")
        assertNames(result, "OPEN", "ID", "UNDEFINED", "NULL", "CLOSE")
        assertToken(result[2], "UNDEFINED", "undefined")
        assertToken(result[3], "NULL", "null")
    }

    @Test
    fun `tokenizes hash arguments`() {
        assertNames(tokenize("{{ foo bar=baz }}"), "OPEN", "ID", "ID", "EQUALS", "ID", "CLOSE")
        assertNames(tokenize("{{ foo bar baz=bat }}"), "OPEN", "ID", "ID", "ID", "EQUALS", "ID", "CLOSE")
        assertNames(tokenize("{{ foo bar baz=1 }}"), "OPEN", "ID", "ID", "ID", "EQUALS", "NUMBER", "CLOSE")
        assertNames(tokenize("{{ foo bar baz=true }}"), "OPEN", "ID", "ID", "ID", "EQUALS", "BOOLEAN", "CLOSE")
        assertNames(tokenize("{{ foo bar baz=false }}"), "OPEN", "ID", "ID", "ID", "EQUALS", "BOOLEAN", "CLOSE")
        assertNames(tokenize("{{ foo bar\n  baz=bat }}"), "OPEN", "ID", "ID", "ID", "EQUALS", "ID", "CLOSE")
        assertNames(tokenize("{{ foo bar baz=\"bat\" }}"), "OPEN", "ID", "ID", "ID", "EQUALS", "STRING", "CLOSE")
        assertNames(
            tokenize("{{ foo bar baz=\"bat\" bam=wot }}"),
            "OPEN", "ID", "ID", "ID", "EQUALS", "STRING", "ID", "EQUALS", "ID", "CLOSE",
        )
        val result = tokenize("{{foo omg bar=baz bat=\"bam\"}}")
        assertNames(result, "OPEN", "ID", "ID", "ID", "EQUALS", "ID", "ID", "EQUALS", "STRING", "CLOSE")
        assertToken(result[2], "ID", "omg")
    }

    @Test
    fun `tokenizes special @ identifiers`() {
        var result = tokenize("{{ @foo }}")
        assertNames(result, "OPEN", "DATA", "ID", "CLOSE")
        assertToken(result[2], "ID", "foo")
        result = tokenize("{{ foo @bar }}")
        assertNames(result, "OPEN", "ID", "DATA", "ID", "CLOSE")
        assertToken(result[3], "ID", "bar")
        result = tokenize("{{ foo bar=@baz }}")
        assertNames(result, "OPEN", "ID", "ID", "EQUALS", "DATA", "ID", "CLOSE")
        assertToken(result[5], "ID", "baz")
    }

    @Test
    fun `does not time out in a mustache with a single } followed by EOF`() {
        assertNames(tokenize("{{foo}"), "OPEN", "ID")
    }

    @Test
    fun `does not time out in a mustache when invalid ID characters are used`() {
        assertNames(tokenize("{{foo & }}"), "OPEN", "ID")
    }

    @Test
    fun `tokenizes subexpressions`() {
        var result = tokenize("{{foo (bar)}}")
        assertNames(result, "OPEN", "ID", "OPEN_SEXPR", "ID", "CLOSE_SEXPR", "CLOSE")
        assertToken(result[1], "ID", "foo")
        assertToken(result[3], "ID", "bar")
        result = tokenize("{{foo (a-x b-y)}}")
        assertNames(result, "OPEN", "ID", "OPEN_SEXPR", "ID", "ID", "CLOSE_SEXPR", "CLOSE")
        assertToken(result[1], "ID", "foo")
        assertToken(result[3], "ID", "a-x")
        assertToken(result[4], "ID", "b-y")
    }

    @Test
    fun `tokenizes nested subexpressions`() {
        val result = tokenize("{{foo (bar (lol rofl)) (baz)}}")
        assertNames(
            result,
            "OPEN", "ID", "OPEN_SEXPR", "ID", "OPEN_SEXPR", "ID", "ID", "CLOSE_SEXPR", "CLOSE_SEXPR",
            "OPEN_SEXPR", "ID", "CLOSE_SEXPR", "CLOSE",
        )
        assertToken(result[3], "ID", "bar")
        assertToken(result[5], "ID", "lol")
        assertToken(result[6], "ID", "rofl")
        assertToken(result[10], "ID", "baz")
    }

    // Upstream title uses `:`, which the JVM rejects in a method name.
    @Test
    fun `tokenizes nested subexpressions - literals`() {
        assertNames(
            tokenize("{{foo (bar (lol true) false) (baz 1) (blah 'b') (blorg \"c\")}}"),
            "OPEN", "ID", "OPEN_SEXPR", "ID", "OPEN_SEXPR", "ID", "BOOLEAN", "CLOSE_SEXPR", "BOOLEAN",
            "CLOSE_SEXPR", "OPEN_SEXPR", "ID", "NUMBER", "CLOSE_SEXPR", "OPEN_SEXPR", "ID", "STRING",
            "CLOSE_SEXPR", "OPEN_SEXPR", "ID", "STRING", "CLOSE_SEXPR", "CLOSE",
        )
    }

    @Test
    fun `tokenizes block params`() {
        assertNames(
            tokenize("{{#foo as |bar|}}"),
            "OPEN_BLOCK", "ID", "OPEN_BLOCK_PARAMS", "ID", "CLOSE_BLOCK_PARAMS", "CLOSE",
        )
        assertNames(
            tokenize("{{#foo as |bar baz|}}"),
            "OPEN_BLOCK", "ID", "OPEN_BLOCK_PARAMS", "ID", "ID", "CLOSE_BLOCK_PARAMS", "CLOSE",
        )
        assertNames(
            tokenize("{{#foo as | bar baz |}}"),
            "OPEN_BLOCK", "ID", "OPEN_BLOCK_PARAMS", "ID", "ID", "CLOSE_BLOCK_PARAMS", "CLOSE",
        )
        assertNames(
            tokenize("{{#foo as as | bar baz |}}"),
            "OPEN_BLOCK", "ID", "ID", "OPEN_BLOCK_PARAMS", "ID", "ID", "CLOSE_BLOCK_PARAMS", "CLOSE",
        )
        assertNames(
            tokenize("{{else foo as |bar baz|}}"),
            "OPEN_INVERSE_CHAIN", "ID", "OPEN_BLOCK_PARAMS", "ID", "ID", "CLOSE_BLOCK_PARAMS", "CLOSE",
        )
    }

    @Test
    fun `tokenizes raw blocks`() {
        assertNames(
            tokenize("{{{{a}}}} abc {{{{/a}}}} aaa {{{{a}}}} abc {{{{/a}}}}"),
            "OPEN_RAW_BLOCK", "ID", "CLOSE_RAW_BLOCK", "CONTENT", "END_RAW_BLOCK", "CONTENT",
            "OPEN_RAW_BLOCK", "ID", "CLOSE_RAW_BLOCK", "CONTENT", "END_RAW_BLOCK",
        )
    }
}

private fun assertNames(result: List<Token>, vararg names: String) {
    // Upstream `shouldMatchTokens` walks the actual tokens only, so a shorter
    // stream still passes when that prefix matches the expected names.
    for (i in result.indices) {
        assertEquals(names[i], result[i].kind.name)
    }
}

private fun assertToken(token: Token, name: String, text: String) {
    assertEquals(name, token.kind.name)
    assertEquals(text, token.text)
}
