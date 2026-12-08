package com.asyncapi.kmp.handlebars.parser

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertTrue

/**
 * Upstream: `spec/ast.js` (helpers, locations, whitespace control, standalone flags).
 * `omit` is never set upstream; those assertions are covered by the content `value` checks.
 */
class AstTest {
    @Test
    fun `should throw on mustache mismatch`() {
        assertEquals(
            "foo doesn't match bar - 2:5",
            assertFails { parse("\n  {{#foo}}{{/bar}}") }.message,
        )
    }

    @Test
    fun `should handle mustache statements`() {
        assertEquals(false, helperExpression(mustache(mutableListOf(), null)))
        assertEquals(true, helperExpression(mustache(mutableListOf(NullLiteral(null)), null)))
        assertEquals(true, helperExpression(mustache(mutableListOf(), Hash(mutableListOf(), null))))
    }

    @Test
    fun `should handle block statements`() {
        assertEquals(false, helperExpression(block(mutableListOf(), null)))
        assertEquals(true, helperExpression(block(mutableListOf(NullLiteral(null)), null)))
        assertEquals(true, helperExpression(block(mutableListOf(), Hash(mutableListOf(), null))))
    }

    @Test
    fun `should handle subexpressions`() {
        assertEquals(
            true,
            helperExpression(SubExpression(path("x"), mutableListOf(), null, null)),
        )
    }

    @Test
    fun `should work with non-helper nodes`() {
        assertEquals(false, helperExpression(Program(mutableListOf())))
        assertEquals(
            false,
            helperExpression(PartialStatement(path("p"), mutableListOf(), null, "", StripFlags(), null)),
        )
        assertEquals(false, helperExpression(ContentStatement("", "", null)))
        assertEquals(false, helperExpression(CommentStatement("", StripFlags(), null)))
        assertEquals(false, helperExpression(path("x")))
        assertEquals(false, helperExpression(StringLiteral("a", "a", null)))
        assertEquals(false, helperExpression(NumberLiteral(1.0, 1.0, null)))
        assertEquals(false, helperExpression(BooleanLiteral(true, true, null)))
        assertEquals(false, helperExpression(UndefinedLiteral(null)))
        assertEquals(false, helperExpression(NullLiteral(null)))
        assertEquals(false, helperExpression(Hash(mutableListOf(), null)))
        assertEquals(false, helperExpression(HashPair("k", NullLiteral(null), null)))
    }

    @Test
    fun `gets ContentNode line numbers`() {
        testColumns(lineNumbers().body[0], 1, 1, 0, 7)
    }

    @Test
    fun `gets MustacheStatement line numbers`() {
        testColumns(lineNumbers().body[1], 1, 1, 7, 21)
    }

    @Test
    fun `gets line numbers correct when newlines appear`() {
        testColumns(lineNumbers().body[2], 1, 2, 21, 8)
    }

    @Test
    fun `gets MustacheStatement line numbers correct across newlines`() {
        testColumns(lineNumbers().body[3], 2, 2, 8, 22)
    }

    @Test
    fun `gets the block helper information correct`() {
        testColumns(lineNumbers().body[5], 3, 7, 8, 23)
    }

    @Test
    fun `correctly records the line numbers the program of a block helper`() {
        testColumns((lineNumbers().body[5] as BlockStatement).program!!, 3, 5, 31, 5)
    }

    @Test
    fun `correctly records the line numbers of an inverse of a block helper`() {
        testColumns((lineNumbers().body[5] as BlockStatement).inverse!!, 5, 7, 13, 0)
    }

    @Test
    fun `correctly records the line number of chained inverses`() {
        val chain = lineNumbers().body[7] as BlockStatement
        testColumns(chain.program!!, 8, 9, 9, 0)
        testColumns(chain.inverse!!, 9, 10, 16, 0)
        val nested = chain.inverse!!.body[0] as BlockStatement
        testColumns(nested.program!!, 9, 10, 16, 0)
        testColumns(nested.inverse!!, 10, 11, 8, 0)
    }

    @Test
    fun `mustache`() {
        val ast = parse("  {{~comment~}} ")
        assertEquals("", (ast.body[0] as ContentStatement).value)
        assertEquals("", (ast.body[2] as ContentStatement).value)
    }

    @Test
    fun `block statements`() {
        val ast = parse(" {{# comment~}} \nfoo\n {{~/comment}}")
        assertEquals("", (ast.body[0] as ContentStatement).value)
        assertEquals("foo", ((ast.body[1] as BlockStatement).program!!.body[0] as ContentStatement).value)
    }

    @Test
    fun `mustache without processing`() {
        val ast = parseWithoutProcessing("  {{~comment~}} ")
        assertEquals("  ", (ast.body[0] as ContentStatement).value)
        assertEquals(" ", (ast.body[2] as ContentStatement).value)
    }

    @Test
    fun `block statements without processing`() {
        val ast = parseWithoutProcessing(" {{# comment~}} \nfoo\n {{~/comment}}")
        assertEquals(" ", (ast.body[0] as ContentStatement).value)
        assertEquals(" \nfoo\n ", ((ast.body[1] as BlockStatement).program!!.body[0] as ContentStatement).value)
    }

    @Test
    fun `does not mark mustaches as standalone`() {
        val ast = parse("  {{comment}} ")
        assertTrue((ast.body[0] as ContentStatement).value.isNotEmpty())
        assertTrue((ast.body[2] as ContentStatement).value.isNotEmpty())
    }

    @Test
    fun `block mustaches`() {
        val ast = parseWithoutProcessing(" {{# comment}} \nfoo\n {{else}} \n  bar \n  {{/comment}} ")
        val block = ast.body[1] as BlockStatement
        assertEquals(" ", (ast.body[0] as ContentStatement).value)
        assertEquals(" \nfoo\n ", (block.program!!.body[0] as ContentStatement).value)
        assertEquals(" \n  bar \n  ", (block.inverse!!.body[0] as ContentStatement).value)
        assertEquals(" ", (ast.body[2] as ContentStatement).value)
    }

    @Test
    fun `initial block mustaches`() {
        val ast = parseWithoutProcessing("{{# comment}} \nfoo\n {{/comment}}")
        val block = ast.body[0] as BlockStatement
        assertEquals(" \nfoo\n ", (block.program!!.body[0] as ContentStatement).value)
    }

    @Test
    fun `mustaches with children`() {
        val ast = parseWithoutProcessing("{{# comment}} \n{{foo}}\n {{/comment}}")
        val block = ast.body[0] as BlockStatement
        assertEquals(" \n", (block.program!!.body[0] as ContentStatement).value)
        assertEquals("foo", (block.program!!.body[1] as MustacheStatement).path.let { (it as PathExpression).original })
        assertEquals("\n ", (block.program!!.body[2] as ContentStatement).value)
    }

    @Test
    fun `nested block mustaches`() {
        val ast = parseWithoutProcessing(
            "{{#foo}} \n{{# comment}} \nfoo\n {{else}} \n  bar \n  {{/comment}} \n{{/foo}}",
        )
        val body = (ast.body[0] as BlockStatement).program!!.body
        val block = body[1] as BlockStatement
        assertEquals(" \n", (body[0] as ContentStatement).value)
        assertEquals(" \nfoo\n ", (block.program!!.body[0] as ContentStatement).value)
        assertEquals(" \n  bar \n  ", (block.inverse!!.body[0] as ContentStatement).value)
    }

    @Test
    fun `column 0 block mustaches`() {
        val ast = parseWithoutProcessing("test\n{{# comment}} \nfoo\n {{else}} \n  bar \n  {{/comment}} ")
        val block = ast.body[1] as BlockStatement
        assertEquals("test\n", (ast.body[0] as ContentStatement).value)
        assertEquals(" \nfoo\n ", (block.program!!.body[0] as ContentStatement).value)
        assertEquals(" \n  bar \n  ", (block.inverse!!.body[0] as ContentStatement).value)
        assertEquals(" ", (ast.body[2] as ContentStatement).value)
    }

    @Test
    fun `marks block mustaches as standalone`() {
        val ast = parse(" {{# comment}} \nfoo\n {{else}} \n  bar \n  {{/comment}} ")
        val block = ast.body[1] as BlockStatement
        assertEquals("", (ast.body[0] as ContentStatement).value)
        assertEquals("foo\n", (block.program!!.body[0] as ContentStatement).value)
        assertEquals("  bar \n", (block.inverse!!.body[0] as ContentStatement).value)
        assertEquals("", (ast.body[2] as ContentStatement).value)
    }

    @Test
    fun `marks initial block mustaches as standalone`() {
        val ast = parse("{{# comment}} \nfoo\n {{/comment}}")
        val block = ast.body[0] as BlockStatement
        assertEquals("foo\n", (block.program!!.body[0] as ContentStatement).value)
    }

    @Test
    fun `marks mustaches with children as standalone`() {
        val ast = parse("{{# comment}} \n{{foo}}\n {{/comment}}")
        val block = ast.body[0] as BlockStatement
        assertEquals("", (block.program!!.body[0] as ContentStatement).value)
        assertEquals("foo", (block.program!!.body[1] as MustacheStatement).path.let { (it as PathExpression).original })
        assertEquals("\n", (block.program!!.body[2] as ContentStatement).value)
    }

    @Test
    fun `marks nested block mustaches as standalone`() {
        val ast = parse("{{#foo}} \n{{# comment}} \nfoo\n {{else}} \n  bar \n  {{/comment}} \n{{/foo}}")
        val body = (ast.body[0] as BlockStatement).program!!.body
        val block = body[1] as BlockStatement
        assertEquals("", (body[0] as ContentStatement).value)
        assertEquals("foo\n", (block.program!!.body[0] as ContentStatement).value)
        assertEquals("  bar \n", (block.inverse!!.body[0] as ContentStatement).value)
    }

    @Test
    fun `does not mark nested block mustaches as standalone`() {
        val ast = parse("{{#foo}} {{# comment}} \nfoo\n {{else}} \n  bar \n  {{/comment}} {{/foo}}")
        val body = (ast.body[0] as BlockStatement).program!!.body
        val block = body[1] as BlockStatement
        assertEquals(" ", (body[0] as ContentStatement).value)
        assertEquals(" \nfoo\n", (block.program!!.body[0] as ContentStatement).value)
        assertEquals("  bar \n  ", (block.inverse!!.body[0] as ContentStatement).value)
    }

    @Test
    fun `does not mark nested initial block mustaches as standalone`() {
        val ast = parse("{{#foo}}{{# comment}} \nfoo\n {{else}} \n  bar \n  {{/comment}}{{/foo}}")
        val body = (ast.body[0] as BlockStatement).program!!.body
        val block = body[0] as BlockStatement
        assertEquals(" \nfoo\n", (block.program!!.body[0] as ContentStatement).value)
        assertEquals("  bar \n  ", (block.inverse!!.body[0] as ContentStatement).value)
    }

    @Test
    fun `marks column 0 block mustaches as standalone`() {
        val ast = parse("test\n{{# comment}} \nfoo\n {{else}} \n  bar \n  {{/comment}} ")
        val block = ast.body[1] as BlockStatement
        assertEquals("test\n", (ast.body[0] as ContentStatement).value)
        assertEquals("foo\n", (block.program!!.body[0] as ContentStatement).value)
        assertEquals("  bar \n", (block.inverse!!.body[0] as ContentStatement).value)
        assertEquals("", (ast.body[2] as ContentStatement).value)
    }

    @Test
    fun `simple partial`() {
        val ast = parseWithoutProcessing("{{> partial }} ")
        assertEquals(" ", (ast.body[1] as ContentStatement).value)
    }

    @Test
    fun `indented partial`() {
        val ast = parseWithoutProcessing("  {{> partial }} ")
        assertEquals("  ", (ast.body[0] as ContentStatement).value)
        assertEquals("", (ast.body[1] as PartialStatement).indent)
        assertEquals(" ", (ast.body[2] as ContentStatement).value)
    }

    @Test
    fun `marks partial as standalone`() {
        val ast = parse("{{> partial }} ")
        assertEquals("", (ast.body[1] as ContentStatement).value)
    }

    @Test
    fun `marks indented partial as standalone`() {
        val ast = parse("  {{> partial }} ")
        assertEquals("", (ast.body[0] as ContentStatement).value)
        assertEquals("  ", (ast.body[1] as PartialStatement).indent)
        assertEquals("", (ast.body[2] as ContentStatement).value)
    }

    @Test
    fun `marks those around content as not standalone`() {
        var ast = parse("a{{> partial }}")
        assertEquals("a", (ast.body[0] as ContentStatement).value)
        ast = parse("{{> partial }}a")
        assertEquals("a", (ast.body[1] as ContentStatement).value)
    }

    @Test
    fun `simple comment`() {
        val ast = parseWithoutProcessing("{{! comment }} ")
        assertEquals(" ", (ast.body[1] as ContentStatement).value)
    }

    @Test
    fun `indented comment`() {
        val ast = parseWithoutProcessing("  {{! comment }} ")
        assertEquals("  ", (ast.body[0] as ContentStatement).value)
        assertEquals(" ", (ast.body[2] as ContentStatement).value)
    }

    @Test
    fun `marks comment as standalone`() {
        val ast = parse("{{! comment }} ")
        assertEquals("", (ast.body[1] as ContentStatement).value)
    }

    @Test
    fun `marks indented comment as standalone`() {
        val ast = parse("  {{! comment }} ")
        assertEquals("", (ast.body[0] as ContentStatement).value)
        assertEquals("", (ast.body[2] as ContentStatement).value)
    }

    @Test
    fun `marks those around content as not standalone comments`() {
        var ast = parse("a{{! comment }}")
        assertEquals("a", (ast.body[0] as ContentStatement).value)
        ast = parse("{{! comment }}a")
        assertEquals("a", (ast.body[1] as ContentStatement).value)
    }
}

private var lineNumbersAst: Program? = null

private fun lineNumbers(): Program {
    lineNumbersAst?.let { return it }
    val parsed = parse(
        "line 1 {{line1Token}}\n" +
            " line 2 {{line2token}}\n" +
            " line 3 {{#blockHelperOnLine3}}\n" +
            "line 4{{line4token}}\n" +
            "line5{{else}}\n" +
            "{{line6Token}}\n" +
            "{{/blockHelperOnLine3}}\n" +
            "{{#open}}\n" +
            "{{else inverse}}\n" +
            "{{else}}\n" +
            "{{/open}}",
    )
    lineNumbersAst = parsed
    return parsed
}

private fun testColumns(node: Node, firstLine: Int, lastLine: Int, firstColumn: Int, lastColumn: Int) {
    val loc = node.loc ?: throw AssertionError("missing loc")
    assertEquals(firstLine, loc.start.line)
    assertEquals(firstColumn, loc.start.column)
    assertEquals(lastLine, loc.end.line)
    assertEquals(lastColumn, loc.end.column)
}

private fun path(name: String) = PathExpression(false, 0, listOf(name), name, null)

private fun mustache(params: MutableList<Node>, hash: Hash?) = MustacheStatement(
    path("x"),
    params,
    hash,
    true,
    StripFlags(),
    null,
)

private fun block(params: MutableList<Node>, hash: Hash?) = BlockStatement(
    path("x"),
    params,
    hash,
    Program(mutableListOf()),
    null,
    StripFlags(),
    null,
    StripFlags(),
    null,
)
