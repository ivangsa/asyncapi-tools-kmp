package com.asyncapi.kmp.handlebars.parser

import com.asyncapi.kmp.handlebars.HandlebarsException

/**
 * Recursive-descent parser for the jison grammar in `src/handlebars.yy`, including the node
 * builders in `lib/handlebars/compiler/helpers.js`.
 *
 * Program locations cover the statements only (`prepareProgram` is called with one argument).
 * A chained inverse keeps the inner program's loc when that loc is non-null.
 *
 * Upstream: `src/handlebars.yy`, `lib/handlebars/compiler/helpers.js`, `lib/handlebars/compiler/base.js`
 */

internal fun parse(input: String, options: ParseOptions = ParseOptions()): Program =
    whitespaceControl(parseWithoutProcessing(input, options), options)

internal fun parse(program: Program, options: ParseOptions = ParseOptions()): Program =
    whitespaceControl(program, options)

internal fun parseWithoutProcessing(input: String, options: ParseOptions = ParseOptions()): Program =
    Parser(input, options).parseRoot()

private class PathSeg(val part: String, val original: String, val separator: String?)

private class OpenBlock(
    val openText: String?,
    val path: Node,
    val params: MutableList<Node>,
    val hash: Hash?,
    val blockParams: List<String>?,
    val strip: StripFlags,
    val end: SourceLocation,
)

/** `inverseChain` / `inverseAndProgram` result: `{strip, program, chain?}'. */
private class InverseChain(
    val strip: StripFlags,
    val program: Program,
    val chain: Boolean,
)

private class CloseBlock(
    val path: Node?,
    val raw: String?,
    val strip: StripFlags,
    val loc: SourceLocation,
)

private class Parser(
    input: String,
    private val options: ParseOptions,
) {
    private val lexer = Lexer(input, options.srcName)
    private val buffer = ArrayDeque<Token>()
    private lateinit var last: Token

    fun parseRoot(): Program {
        val program = parseProgram()
        val next = peek()
        if (next.kind != TokenKind.EOF) parseError(next)
        return program
    }

    private fun parseProgram(): Program {
        val body = ArrayList<Node>()
        while (startsStatement()) body.add(parseStatement())
        return prepareProgram(body, null)
    }

    private fun startsStatement(): Boolean = when (peek().kind) {
        TokenKind.OPEN, TokenKind.OPEN_UNESCAPED, TokenKind.OPEN_BLOCK, TokenKind.OPEN_INVERSE,
        TokenKind.OPEN_RAW_BLOCK, TokenKind.OPEN_PARTIAL, TokenKind.OPEN_PARTIAL_BLOCK,
        TokenKind.CONTENT, TokenKind.COMMENT,
        -> true
        else -> false
    }

    private fun parseStatement(): Node = when (peek().kind) {
        TokenKind.OPEN -> parseMustache(TokenKind.OPEN, TokenKind.CLOSE)
        TokenKind.OPEN_UNESCAPED -> parseMustache(TokenKind.OPEN_UNESCAPED, TokenKind.CLOSE_UNESCAPED)
        TokenKind.OPEN_BLOCK -> parseOpenBlock(inverted = false)
        TokenKind.OPEN_INVERSE -> parseOpenBlock(inverted = true)
        TokenKind.OPEN_RAW_BLOCK -> parseRawBlock()
        TokenKind.OPEN_PARTIAL -> parsePartial()
        TokenKind.OPEN_PARTIAL_BLOCK -> parsePartialBlock()
        TokenKind.CONTENT -> parseContent()
        TokenKind.COMMENT -> parseComment()
        else -> parseError(peek())
    }

    private fun parseContent(): ContentStatement {
        val tok = expect(TokenKind.CONTENT)
        return ContentStatement(tok.text, tok.text, tok.loc)
    }

    private fun parseComment(): CommentStatement {
        val tok = expect(TokenKind.COMMENT)
        return CommentStatement(stripComment(tok.text), stripFlags(tok.text, tok.text), tok.loc)
    }

    private fun parseMustache(openKind: TokenKind, closeKind: TokenKind): Node {
        val open = expect(openKind)
        val path = parseHelperName()
        val (params, hash) = parseParamsAndHash()
        val close = expect(closeKind)
        return prepareMustache(path, params, hash, open.text, stripFlags(open.text, close.text), span(open.loc, close.loc))
    }

    private fun parsePartial(): PartialStatement {
        val open = expect(TokenKind.OPEN_PARTIAL)
        val name = parsePartialName()
        val (params, hash) = parseParamsAndHash()
        val close = expect(TokenKind.CLOSE)
        return PartialStatement(name, params, hash, "", stripFlags(open.text, close.text), span(open.loc, close.loc))
    }

    private fun parsePartialBlock(): PartialBlockStatement {
        val openTok = expect(TokenKind.OPEN_PARTIAL_BLOCK)
        val name = parsePartialName()
        val (params, hash) = parseParamsAndHash()
        val closeMustache = expect(TokenKind.CLOSE)
        val open = OpenBlock(null, name, params, hash, null, stripFlags(openTok.text, closeMustache.text), closeMustache.loc)
        val program = parseProgram()
        val close = parseCloseBlock()
        validateClose(open.path, close)
        return PartialBlockStatement(
            name,
            params,
            hash,
            program,
            open.strip,
            close.strip,
            span(openTok.loc, close.loc),
        )
    }

    private fun parseRawBlock(): BlockStatement {
        val openTok = expect(TokenKind.OPEN_RAW_BLOCK)
        val path = parseHelperName()
        val (params, hash) = parseParamsAndHash()
        expect(TokenKind.CLOSE_RAW_BLOCK)
        val program = parseProgram()
        val end = expect(TokenKind.END_RAW_BLOCK)
        validateRaw(path, end.text)
        val loc = span(openTok.loc, end.loc)
        program.loc = loc
        val empty = StripFlags()
        return BlockStatement(path, params, hash, program, null, empty, empty, empty, loc)
    }

    private fun parseOpenBlock(inverted: Boolean): Node {
        val openTok = advance()
        val recordOpen = openTok.kind == TokenKind.OPEN_BLOCK
        val open = parseOpenRest(openTok.text, recordOpen)
        val program = parseProgram()
        // `{{#` accepts a full inverseChain; `{{^` accepts only `{{else}}` / `{{^}}`.
        val inverse = when {
            !inverted && (peek().kind == TokenKind.OPEN_INVERSE_CHAIN || peek().kind == TokenKind.INVERSE) ->
                parseInverseChain()
            inverted && peek().kind == TokenKind.INVERSE -> parseSimpleInverse()
            else -> null
        }
        val close = parseCloseBlock()
        return prepareBlock(open, program, inverse, close, inverted, span(openTok.loc, close.loc))
    }

    private fun parseSimpleInverse(): InverseChain {
        val tok = expect(TokenKind.INVERSE)
        val program = parseProgram()
        return InverseChain(stripFlags(tok.text, tok.text), program, chain = false)
    }

    private fun parseInverseChain(): InverseChain {
        if (peek().kind == TokenKind.INVERSE) return parseSimpleInverse()
        val openTok = expect(TokenKind.OPEN_INVERSE_CHAIN)
        val open = parseOpenRest(openTok.text, recordOpen = false)
        val inner = parseProgram()
        val nested = if (peek().kind == TokenKind.OPEN_INVERSE_CHAIN || peek().kind == TokenKind.INVERSE) {
            parseInverseChain()
        } else {
            null
        }
        val block = prepareBlock(open, inner, nested, chainClose(nested), inverted = false, loc = span(openTok.loc, last.loc))
        // `$2.loc` is kept when the inner program has one; otherwise the block's own span is used.
        val chained = prepareProgram(mutableListOf(block), inner.loc)
        chained.chained = true
        return InverseChain(open.strip, chained, chain = true)
    }

    private fun chainClose(nested: InverseChain?): CloseBlock? {
        if (nested == null) return null
        return CloseBlock(path = null, raw = null, strip = nested.strip, loc = last.loc)
    }

    private fun parseOpenRest(openText: String, recordOpen: Boolean): OpenBlock {
        val path = parseHelperName()
        val (params, hash) = parseParamsAndHash()
        val blockParams = parseBlockParams()
        val close = expect(TokenKind.CLOSE)
        return OpenBlock(
            if (recordOpen) openText else null,
            path,
            params,
            hash,
            blockParams,
            stripFlags(openText, close.text),
            close.loc,
        )
    }

    private fun parseCloseBlock(): CloseBlock {
        val open = expect(TokenKind.OPEN_ENDBLOCK)
        val path = parseHelperName()
        val close = expect(TokenKind.CLOSE)
        return CloseBlock(path, null, stripFlags(open.text, close.text), close.loc)
    }

    private fun parseBlockParams(): List<String>? {
        if (peek().kind != TokenKind.OPEN_BLOCK_PARAMS) return null
        advance()
        val ids = ArrayList<String>()
        // QUIRK Q250 (fixed): upstream `yy.id($2)` receives the whole ID array, so the regex never
        // matches and `[x]` block params keep their brackets; strip them per id.
        while (peek().kind == TokenKind.ID) ids.add(id(advance().text))
        expect(TokenKind.CLOSE_BLOCK_PARAMS)
        if (ids.isEmpty()) parseError(peek())
        // `id()` is applied to the whole array, which does not match `/^\[.*\]$/`, so texts stay raw.
        return ids
    }

    private fun parseParamsAndHash(): Pair<MutableList<Node>, Hash?> {
        val params = ArrayList<Node>()
        while (isParamStart() && !isHashStart()) params.add(parseParam())
        val hash = if (isHashStart()) parseHash() else null
        return params to hash
    }

    private fun isHashStart(): Boolean = peek().kind == TokenKind.ID && lookahead(1).kind == TokenKind.EQUALS

    private fun isParamStart(): Boolean = when (peek().kind) {
        TokenKind.ID, TokenKind.DATA, TokenKind.STRING, TokenKind.NUMBER, TokenKind.BOOLEAN,
        TokenKind.UNDEFINED, TokenKind.NULL, TokenKind.OPEN_SEXPR,
        -> true
        else -> false
    }

    private fun parseParam(): Node =
        if (peek().kind == TokenKind.OPEN_SEXPR) parseSexpr() else parseHelperName()

    private fun parsePartialName(): Node =
        if (peek().kind == TokenKind.OPEN_SEXPR) parseSexpr() else parseHelperName()

    private fun parseSexpr(): SubExpression {
        val open = expect(TokenKind.OPEN_SEXPR)
        val path = parseHelperName()
        val (params, hash) = parseParamsAndHash()
        val close = expect(TokenKind.CLOSE_SEXPR)
        return SubExpression(path, params, hash, span(open.loc, close.loc))
    }

    private fun parseHash(): Hash {
        val pairs = ArrayList<HashPair>()
        val start = peek().loc
        while (isHashStart()) {
            val key = advance()
            expect(TokenKind.EQUALS)
            val value = parseParam()
            pairs.add(HashPair(id(key.text), value, span(key.loc, value.loc ?: key.loc)))
        }
        val end = pairs.last().loc ?: start
        return Hash(pairs, span(start, end))
    }

    private fun parseHelperName(): Node = when (peek().kind) {
        TokenKind.DATA -> parseDataName()
        TokenKind.ID -> parsePath(data = false, start = null)
        TokenKind.STRING, TokenKind.NUMBER, TokenKind.BOOLEAN, TokenKind.UNDEFINED, TokenKind.NULL ->
            parseLiteral(advance())
        else -> parseError(peek())
    }

    private fun parseDataName(): PathExpression {
        val data = expect(TokenKind.DATA)
        return parsePath(data = true, start = data.loc)
    }

    private fun parseLiteral(tok: Token): Node = when (tok.kind) {
        TokenKind.STRING -> StringLiteral(tok.text, tok.text, tok.loc)
        TokenKind.NUMBER -> {
            val n = jsNumber(tok.text)
            NumberLiteral(n, n, tok.loc)
        }
        TokenKind.BOOLEAN -> {
            val b = tok.text == "true"
            BooleanLiteral(b, b, tok.loc)
        }
        TokenKind.UNDEFINED -> UndefinedLiteral(tok.loc)
        TokenKind.NULL -> NullLiteral(tok.loc)
        else -> parseError(tok)
    }

    private fun parsePath(data: Boolean, start: SourceLocation?): PathExpression {
        val first = expect(TokenKind.ID)
        val segs = ArrayList<PathSeg>()
        segs.add(PathSeg(id(first.text), first.text, null))
        var end = first.loc
        while (peek().kind == TokenKind.SEP) {
            val sep = advance()
            val part = expect(TokenKind.ID)
            segs.add(PathSeg(id(part.text), part.text, sep.text))
            end = part.loc
        }
        return preparePath(data, segs, span(start ?: first.loc, end))
    }

    private fun preparePath(data: Boolean, parts: List<PathSeg>, loc: SourceLocation): PathExpression {
        var original = if (data) "@" else ""
        val dig = ArrayList<String>()
        var depth = 0
        for (seg in parts) {
            val part = seg.part
            val isLiteral = seg.original != part
            original += (seg.separator ?: "") + part
            if (!isLiteral && (part == ".." || part == "." || part == "this")) {
                if (dig.isNotEmpty()) throw HandlebarsException("Invalid path: $original", loc)
                if (part == "..") depth++
            } else {
                dig.add(part)
            }
        }
        return PathExpression(data, depth, dig, original, loc)
    }

    private fun prepareMustache(
        path: Node,
        params: MutableList<Node>,
        hash: Hash?,
        open: String,
        strip: StripFlags,
        loc: SourceLocation,
    ): Node {
        val escapeFlag = open.getOrNull(3) ?: open.getOrNull(2)
        val escaped = escapeFlag != '{' && escapeFlag != '&'
        val decorator = open.indexOf('*') >= 0
        return if (decorator) {
            Decorator(path, params, hash, escaped, strip, loc)
        } else {
            MustacheStatement(path, params, hash, escaped, strip, loc)
        }
    }

    private fun prepareBlock(
        open: OpenBlock,
        program: Program,
        inverseAndProgram: InverseChain?,
        close: CloseBlock?,
        inverted: Boolean,
        loc: SourceLocation,
    ): BlockBase {
        if (close?.path != null) validateClose(open.path, close)
        val decorator = open.openText?.indexOf('*')?.let { it >= 0 } == true
        program.blockParams = open.blockParams
        var inverseProgram: Program? = null
        var inverseStrip: StripFlags? = null
        if (inverseAndProgram != null) {
            if (decorator) {
                throw HandlebarsException("Unexpected inverse block on decorator")
            }
            if (inverseAndProgram.chain && close != null) {
                val first = inverseAndProgram.program.body.firstOrNull()
                if (first is BlockStatement) first.closeStrip = close.strip
                if (first is DecoratorBlock) first.closeStrip = close.strip
            }
            inverseStrip = inverseAndProgram.strip
            inverseProgram = inverseAndProgram.program
        }
        var body: Program? = program
        var inverse = inverseProgram
        if (inverted) {
            val swapped = inverse
            inverse = body
            body = swapped
        }
        val closeStrip = close?.strip
        return if (decorator) {
            DecoratorBlock(open.path, open.params, open.hash, body, inverse, open.strip, inverseStrip, closeStrip, loc)
        } else {
            BlockStatement(open.path, open.params, open.hash, body, inverse, open.strip, inverseStrip, closeStrip, loc)
        }
    }

    private fun prepareProgram(statements: MutableList<Node>, loc: SourceLocation?): Program {
        var resolved = loc
        if (resolved == null && statements.isNotEmpty()) {
            val first = statements.first().loc
            val last = statements.last().loc
            if (first != null && last != null) {
                resolved = SourceLocation(first.source, first.start, last.end)
            }
        }
        return Program(statements, location = resolved)
    }

    private fun validateClose(open: Node, close: CloseBlock) {
        val closeValue: Any? = close.path ?: close.raw
        if (!sameOriginal(open, closeValue)) {
            throw HandlebarsException(
                expressionOriginal(open) + " doesn't match " + closeText(closeValue),
                open,
            )
        }
    }

    private fun validateRaw(open: Node, name: String) {
        if (!sameOriginal(open, name)) {
            throw HandlebarsException(expressionOriginal(open) + " doesn't match " + name, open)
        }
    }

    private fun closeText(close: Any?): String = when (close) {
        is Node -> expressionOriginal(close)
        is String -> close
        null -> "undefined"
        else -> close.toString()
    }

    private fun sameOriginal(open: Node, close: Any?): Boolean = when (close) {
        is Node -> sameNode(open, close)
        is String -> when (open) {
            is PathExpression -> open.original == close
            is StringLiteral -> open.value == close
            else -> false
        }
        null -> false
        else -> false
    }

    private fun sameNode(a: Node, b: Node): Boolean = when {
        a is PathExpression && b is PathExpression -> a.original == b.original
        a is StringLiteral && b is StringLiteral -> a.value == b.value
        a is NumberLiteral && b is NumberLiteral -> a.value == b.value
        a is BooleanLiteral && b is BooleanLiteral -> a.value == b.value
        a is NullLiteral && b is NullLiteral -> true
        a is UndefinedLiteral && b is UndefinedLiteral -> true
        else -> false
    }

    private fun id(token: String): String {
        if (token.length >= 2 && token.startsWith("[") && token.endsWith("]")) {
            val inner = token.substring(1, token.length - 1)
            if (inner.any { it == '\n' || it == '\r' || it == '\u2028' || it == '\u2029' }) return token
            return inner
        }
        return token
    }

    private fun stripFlags(open: String, close: String): StripFlags = StripFlags(
        open = open.length > 2 && open[2] == '~',
        close = close.length >= 3 && close[close.length - 3] == '~',
    )

    private fun stripComment(comment: String): String {
        var s = comment
        if (s.startsWith("{{")) {
            var i = 2
            if (i < s.length && s[i] == '~') i++
            if (i < s.length && s[i] == '!') {
                i++
                if (i < s.length && s[i] == '-') i++
                if (i < s.length && s[i] == '-') i++
                s = s.substring(i)
            }
        }
        if (s.endsWith("}}")) {
            var i = s.length - 2
            if (i > 0 && s[i - 1] == '~') i--
            if (i > 0 && s[i - 1] == '-') i--
            if (i > 0 && s[i - 1] == '-') i--
            s = s.substring(0, i)
        }
        return s
    }

    private fun jsNumber(lexeme: String): Double = lexeme.toDouble()

    private fun span(start: SourceLocation, end: SourceLocation): SourceLocation =
        SourceLocation(options.srcName ?: start.source, start.start, end.end)

    private fun peek(): Token = lookahead(0)

    private fun lookahead(n: Int): Token {
        while (buffer.size <= n) buffer.addLast(lexer.next())
        return buffer[n]
    }

    private fun advance(): Token {
        val tok = peek()
        buffer.removeFirst()
        last = tok
        return tok
    }

    private fun expect(kind: TokenKind): Token {
        val tok = peek()
        if (tok.kind != kind) parseError(tok)
        return advance()
    }

    private fun parseError(tok: Token): Nothing {
        throw HandlebarsException("Parse error on line ${tok.loc.end.line}:")
    }
}
