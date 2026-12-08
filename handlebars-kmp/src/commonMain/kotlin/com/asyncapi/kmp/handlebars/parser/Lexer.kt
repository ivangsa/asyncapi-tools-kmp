package com.asyncapi.kmp.handlebars.parser

import com.asyncapi.kmp.handlebars.HandlebarsException

/**
 * Hand-written lexer equivalent to the jison lexer in `src/handlebars.l` (no flex: first match wins).
 * States: INITIAL, mu, emu, com, raw. Locations are 1-based lines and 0-based columns, computed on the
 * full match before `strip` shortens the token text. Line breaks are CR, LF, and CRLF only.
 *
 * Character classes are written out so JVM and JS agree (D15). JS `\s` is the ES RegExp set, not `\s`.
 *
 * Upstream: `src/handlebars.l`
 */
internal enum class TokenKind {
    CONTENT,
    COMMENT,
    END_RAW_BLOCK,
    OPEN_RAW_BLOCK,
    CLOSE_RAW_BLOCK,
    OPEN_BLOCK,
    OPEN_INVERSE,
    OPEN_INVERSE_CHAIN,
    INVERSE,
    OPEN_ENDBLOCK,
    OPEN,
    OPEN_UNESCAPED,
    CLOSE,
    CLOSE_UNESCAPED,
    OPEN_PARTIAL,
    OPEN_PARTIAL_BLOCK,
    OPEN_SEXPR,
    CLOSE_SEXPR,
    ID,
    EQUALS,
    OPEN_BLOCK_PARAMS,
    CLOSE_BLOCK_PARAMS,
    STRING,
    NUMBER,
    BOOLEAN,
    UNDEFINED,
    NULL,
    DATA,
    SEP,
    EOF,
    INVALID,
}

internal class Token(
    val kind: TokenKind,
    val text: String,
    val loc: SourceLocation,
)

internal fun tokenize(input: String): List<Token> {
    val lexer = Lexer(input)
    val out = ArrayList<Token>()
    while (true) {
        val token = lexer.next()
        if (token.kind == TokenKind.EOF || token.kind == TokenKind.INVALID) break
        out.add(token)
    }
    return out
}

/** ES RegExp `\s` without the `u` flag (plus U+180E, which older engines still treat as space). */
internal fun isJsSpace(c: Char): Boolean = when (c) {
    ' ', '\t', '\n', '\r', '\u000C', '\u000B',
    '\u00A0', '\u1680', '\u180E', '\u2028', '\u2029', '\u202F', '\u205F', '\u3000', '\uFEFF',
    -> true
    else -> c in '\u2000'..'\u200A'
}

/**
 * ID chars: inverse of the control class in `handlebars.l` (`?`, `:`, `-`, `_`, `$` are identifiers).
 */
internal fun isIdChar(c: Char): Boolean {
    if (c == '\u0000' || isJsSpace(c)) return false
    return when (c) {
        '!', '"', '#', '%', '&', '\'', '(', ')', '*', '+', ',', '.', '/',
        ';', '<', '=', '>', '@',
        '[', '\\', ']', '^', '`',
        '{', '|', '}', '~',
        -> false
        else -> true
    }
}

internal class Lexer(
    private val input: String,
    private val srcName: String? = null,
) {
    private var pos = 0
    private val states = ArrayDeque<String>()
    private var yylineno = 0
    private var lastLine = 1
    private var lastColumn = 0

    init {
        states.addLast("INITIAL")
    }

    fun next(): Token {
        while (true) {
            if (pos >= input.length) {
                return Token(TokenKind.EOF, "", here())
            }
            val attempt = match() ?: lexicalError()
            if (attempt.length == 0) {
                if (attempt.op == Op.NONE) lexicalError()
                apply(attempt.op)
                continue
            }
            val loc = advanceLoc(attempt.length)
            pos += attempt.length
            apply(attempt.op)
            if (attempt.kind != null) return Token(attempt.kind, attempt.text, loc)
        }
    }

    private fun lexicalError(): Nothing {
        throw HandlebarsException("Parse error on line ${yylineno + 1}:")
    }

    private fun match(): Attempt? = when (states.last()) {
        "INITIAL" -> matchInitial()
        "emu" -> matchEmu()
        "com" -> matchCom()
        "raw" -> matchRaw()
        else -> matchMu()
    }

    private fun matchInitial(): Attempt? {
        val mustache = input.indexOf("{{", pos)
        if (mustache >= 0) {
            val rawLen = mustache - pos
            val raw = input.substring(pos, mustache)
            val (text, op) = when {
                raw.endsWith("\\\\") -> raw.dropLast(1) to Op.BEGIN_MU
                raw.endsWith("\\") -> raw.dropLast(1) to Op.BEGIN_EMU
                else -> raw to Op.BEGIN_MU
            }
            val kind = if (text.isEmpty()) null else TokenKind.CONTENT
            return Attempt(kind, text, rawLen, op)
        }
        if (pos < input.length) {
            val raw = input.substring(pos)
            return Attempt(TokenKind.CONTENT, raw, raw.length, Op.NONE)
        }
        return null
    }

    private fun matchEmu(): Attempt? {
        if (input.length - pos < 2) return null
        var end = pos + 2
        while (end < input.length) {
            if (emuLookahead(end)) {
                return Attempt(TokenKind.CONTENT, input.substring(pos, end), end - pos, Op.POP)
            }
            end++
        }
        return Attempt(TokenKind.CONTENT, input.substring(pos), input.length - pos, Op.POP)
    }

    private fun emuLookahead(end: Int): Boolean =
        input.startsWith("{{", end) ||
            input.startsWith("\\{{", end) ||
            input.startsWith("\\\\{{", end)

    private fun matchCom(): Attempt? {
        var i = pos
        while (i < input.length) {
            if (input.startsWith("--~}}", i)) {
                val len = i + 5 - pos
                return Attempt(TokenKind.COMMENT, input.substring(pos, pos + len), len, Op.POP)
            }
            if (input.startsWith("--}}", i)) {
                val len = i + 4 - pos
                return Attempt(TokenKind.COMMENT, input.substring(pos, pos + len), len, Op.POP)
            }
            i++
        }
        return null
    }

    private fun matchRaw(): Attempt? {
        if (input.startsWith("{{{{", pos) && pos + 4 < input.length && input[pos + 4] != '/') {
            return Attempt(TokenKind.CONTENT, "{{{{", 4, Op.BEGIN_RAW)
        }
        matchRawClose()?.let { return it }
        val next = input.indexOf("{{{{", pos + 1)
        // A close sitting at `pos` is handled above. Content must stop before a later `{{{{`.
        val at = input.indexOf("{{{{", pos)
        if (at > pos) {
            return Attempt(TokenKind.CONTENT, input.substring(pos, at), at - pos, Op.NONE)
        }
        if (next > pos) {
            return Attempt(TokenKind.CONTENT, input.substring(pos, next), next - pos, Op.NONE)
        }
        return null
    }

    private fun matchRawClose(): Attempt? {
        if (!input.startsWith("{{{{/", pos)) return null
        var i = pos + 5
        val nameStart = i
        while (i < input.length && isIdChar(input[i])) i++
        if (i == nameStart || !input.startsWith("}}}}", i)) return null
        val len = i + 4 - pos
        val full = input.substring(pos, pos + len)
        // jison's topState() was off by one; the lexer checks the stack after pop (issue 291).
        val stillRaw = states.size >= 2 && states[states.size - 2] == "raw"
        return if (stillRaw) {
            Attempt(TokenKind.CONTENT, full, len, Op.POP)
        } else {
            Attempt(TokenKind.END_RAW_BLOCK, full.substring(5, full.length - 4), len, Op.POP)
        }
    }

    private fun matchMu(): Attempt? {
        matchChar('(', TokenKind.OPEN_SEXPR)?.let { return it }
        matchChar(')', TokenKind.CLOSE_SEXPR)?.let { return it }
        if (input.startsWith("{{{{", pos)) return Attempt(TokenKind.OPEN_RAW_BLOCK, "{{{{", 4, Op.NONE)
        if (input.startsWith("}}}}", pos)) return Attempt(TokenKind.CLOSE_RAW_BLOCK, "}}}}", 4, Op.POP_BEGIN_RAW)
        matchOpenSuffix(">", TokenKind.OPEN_PARTIAL)?.let { return it }
        matchOpenSuffix("#>", TokenKind.OPEN_PARTIAL_BLOCK)?.let { return it }
        matchOpenBlock()?.let { return it }
        matchOpenSuffix("/", TokenKind.OPEN_ENDBLOCK)?.let { return it }
        matchInverseCaret()?.let { return it }
        matchInverseElse()?.let { return it }
        matchOpenInverse()?.let { return it }
        matchElseChain()?.let { return it }
        matchOpenSuffix("{", TokenKind.OPEN_UNESCAPED)?.let { return it }
        matchOpenSuffix("&", TokenKind.OPEN)?.let { return it }
        matchCommentOpener()?.let { return it }
        matchSimpleComment()?.let { return it }
        matchOpen()?.let { return it }
        matchChar('=', TokenKind.EQUALS)?.let { return it }
        if (input.startsWith("..", pos)) return Attempt(TokenKind.ID, "..", 2, Op.NONE)
        if (pos < input.length && input[pos] == '.' && idLookahead(pos + 1)) {
            return Attempt(TokenKind.ID, ".", 1, Op.NONE)
        }
        if (pos < input.length && (input[pos] == '/' || input[pos] == '.')) {
            return Attempt(TokenKind.SEP, input.substring(pos, pos + 1), 1, Op.NONE)
        }
        matchWhitespace()?.let { return it }
        matchCloseUnescaped()?.let { return it }
        matchClose()?.let { return it }
        matchString('"')?.let { return it }
        matchString('\'')?.let { return it }
        matchChar('@', TokenKind.DATA)?.let { return it }
        matchKeyword("true", TokenKind.BOOLEAN)?.let { return it }
        matchKeyword("false", TokenKind.BOOLEAN)?.let { return it }
        matchKeyword("undefined", TokenKind.UNDEFINED)?.let { return it }
        matchKeyword("null", TokenKind.NULL)?.let { return it }
        matchNumber()?.let { return it }
        matchBlockParamsOpen()?.let { return it }
        matchChar('|', TokenKind.CLOSE_BLOCK_PARAMS)?.let { return it }
        matchId()?.let { return it }
        matchBracketId()?.let { return it }
        if (pos < input.length && !isLineTerminator(input[pos])) {
            return Attempt(TokenKind.INVALID, input.substring(pos, pos + 1), 1, Op.NONE)
        }
        return null
    }

    private fun matchChar(c: Char, kind: TokenKind): Attempt? {
        if (pos < input.length && input[pos] == c) return Attempt(kind, c.toString(), 1, Op.NONE)
        return null
    }

    /** `"{{" (~)? suffix` */
    private fun matchOpenSuffix(suffix: String, kind: TokenKind): Attempt? {
        val end = openPrefixEnd(suffix) ?: return null
        val text = input.substring(pos, end)
        return Attempt(kind, text, text.length, Op.NONE)
    }

    private fun openPrefixEnd(suffix: String): Int? {
        if (!input.startsWith("{{", pos)) return null
        var i = pos + 2
        if (i < input.length && input[i] == '~') i++
        if (!input.startsWith(suffix, i)) return null
        return i + suffix.length
    }

    private fun matchOpenBlock(): Attempt? {
        if (!input.startsWith("{{", pos)) return null
        var i = pos + 2
        if (i < input.length && input[i] == '~') i++
        if (i >= input.length || input[i] != '#') return null
        i++
        if (i < input.length && input[i] == '*') i++
        return Attempt(TokenKind.OPEN_BLOCK, input.substring(pos, i), i - pos, Op.NONE)
    }

    private fun matchInverseCaret(): Attempt? {
        if (!input.startsWith("{{", pos)) return null
        var i = pos + 2
        if (i < input.length && input[i] == '~') i++
        if (i >= input.length || input[i] != '^') return null
        i++
        while (i < input.length && isJsSpace(input[i])) i++
        if (i < input.length && input[i] == '~') i++
        if (!input.startsWith("}}", i)) return null
        i += 2
        return Attempt(TokenKind.INVERSE, input.substring(pos, i), i - pos, Op.POP)
    }

    private fun elseKeywordEnd(): Int? {
        if (!input.startsWith("{{", pos)) return null
        var i = pos + 2
        if (i < input.length && input[i] == '~') i++
        while (i < input.length && isJsSpace(input[i])) i++
        if (!input.startsWith("else", i)) return null
        return i + 4
    }

    private fun matchInverseElse(): Attempt? {
        var i = elseKeywordEnd() ?: return null
        while (i < input.length && isJsSpace(input[i])) i++
        if (i < input.length && input[i] == '~') i++
        if (!input.startsWith("}}", i)) return null
        i += 2
        return Attempt(TokenKind.INVERSE, input.substring(pos, i), i - pos, Op.POP)
    }

    private fun matchOpenInverse(): Attempt? {
        if (!input.startsWith("{{", pos)) return null
        var i = pos + 2
        if (i < input.length && input[i] == '~') i++
        if (i >= input.length || input[i] != '^') return null
        i++
        return Attempt(TokenKind.OPEN_INVERSE, input.substring(pos, i), i - pos, Op.NONE)
    }

    /** jison adds `\b` because the rule ends on a word character and flex mode is off. */
    private fun matchElseChain(): Attempt? {
        val end = elseKeywordEnd() ?: return null
        if (end < input.length && isAsciiWord(input[end])) return null
        return Attempt(TokenKind.OPEN_INVERSE_CHAIN, input.substring(pos, end), end - pos, Op.NONE)
    }

    /** `{{!--` is unput, then re-lexed in `com` so the comment token includes the opener. */
    private fun matchCommentOpener(): Attempt? {
        if (!input.startsWith("{{", pos)) return null
        var i = pos + 2
        if (i < input.length && input[i] == '~') i++
        if (!input.startsWith("!--", i)) return null
        return Attempt(null, "", 0, Op.POP_BEGIN_COM)
    }

    private fun matchSimpleComment(): Attempt? {
        if (!input.startsWith("{{", pos)) return null
        var i = pos + 2
        if (i < input.length && input[i] == '~') i++
        if (i >= input.length || input[i] != '!') return null
        val close = input.indexOf("}}", i)
        if (close < 0) return null
        val len = close + 2 - pos
        return Attempt(TokenKind.COMMENT, input.substring(pos, pos + len), len, Op.POP)
    }

    private fun matchOpen(): Attempt? {
        if (!input.startsWith("{{", pos)) return null
        var i = pos + 2
        if (i < input.length && input[i] == '~') i++
        if (i < input.length && input[i] == '*') i++
        return Attempt(TokenKind.OPEN, input.substring(pos, i), i - pos, Op.NONE)
    }

    private fun matchWhitespace(): Attempt? {
        if (pos >= input.length || !isJsSpace(input[pos])) return null
        var i = pos + 1
        while (i < input.length && isJsSpace(input[i])) i++
        return Attempt(null, "", i - pos, Op.NONE)
    }

    private fun matchCloseUnescaped(): Attempt? {
        if (pos >= input.length || input[pos] != '}') return null
        var i = pos + 1
        if (i < input.length && input[i] == '~') i++
        if (!input.startsWith("}}", i)) return null
        i += 2
        return Attempt(TokenKind.CLOSE_UNESCAPED, input.substring(pos, i), i - pos, Op.POP)
    }

    private fun matchClose(): Attempt? {
        var i = pos
        if (i < input.length && input[i] == '~') i++
        if (!input.startsWith("}}", i)) return null
        i += 2
        return Attempt(TokenKind.CLOSE, input.substring(pos, i), i - pos, Op.POP)
    }

    private fun matchString(quote: Char): Attempt? {
        if (pos >= input.length || input[pos] != quote) return null
        val value = StringBuilder()
        var i = pos + 1
        while (i < input.length) {
            val c = input[i]
            if (c == '\\' && i + 1 < input.length && input[i + 1] == quote) {
                value.append(quote)
                i += 2
                continue
            }
            if (c == quote) {
                return Attempt(TokenKind.STRING, value.toString(), i + 1 - pos, Op.NONE)
            }
            value.append(c)
            i++
        }
        return null
    }

    private fun matchKeyword(word: String, kind: TokenKind): Attempt? {
        if (!input.startsWith(word, pos) || !literalLookahead(pos + word.length)) return null
        return Attempt(kind, word, word.length, Op.NONE)
    }

    private fun matchNumber(): Attempt? {
        var i = pos
        if (i < input.length && input[i] == '-') i++
        val digits = i
        if (i >= input.length || input[i] !in '0'..'9') return null
        while (i < input.length && input[i] in '0'..'9') i++
        if (i < input.length && input[i] == '.' && i + 1 < input.length && input[i + 1] in '0'..'9') {
            i++
            while (i < input.length && input[i] in '0'..'9') i++
        }
        if (i == digits || !literalLookahead(i)) return null
        return Attempt(TokenKind.NUMBER, input.substring(pos, i), i - pos, Op.NONE)
    }

    private fun matchBlockParamsOpen(): Attempt? {
        if (!input.startsWith("as", pos) || pos + 2 >= input.length || !isJsSpace(input[pos + 2])) return null
        var i = pos + 3
        while (i < input.length && isJsSpace(input[i])) i++
        if (i >= input.length || input[i] != '|') return null
        i++
        return Attempt(TokenKind.OPEN_BLOCK_PARAMS, input.substring(pos, i), i - pos, Op.NONE)
    }

    private fun matchId(): Attempt? {
        if (pos >= input.length || !isIdChar(input[pos])) return null
        var i = pos + 1
        while (i < input.length && isIdChar(input[i])) i++
        if (!idLookahead(i)) return null
        return Attempt(TokenKind.ID, input.substring(pos, i), i - pos, Op.NONE)
    }

    private fun matchBracketId(): Attempt? {
        if (pos >= input.length || input[pos] != '[') return null
        val value = StringBuilder()
        value.append('[')
        var i = pos + 1
        while (i < input.length) {
            val c = input[i]
            if (c == '\\' && i + 1 < input.length && (input[i + 1] == '\\' || input[i + 1] == ']')) {
                value.append(input[i + 1])
                i += 2
                continue
            }
            if (c == ']') {
                value.append(']')
                return Attempt(TokenKind.ID, value.toString(), i + 1 - pos, Op.NONE)
            }
            value.append(c)
            i++
        }
        return null
    }

    private fun idLookahead(i: Int): Boolean {
        if (i >= input.length) return false
        val c = input[i]
        return c == '=' || c == '~' || c == '}' || c == '/' || c == '.' || c == ')' || c == '|' || isJsSpace(c)
    }

    private fun literalLookahead(i: Int): Boolean {
        if (i >= input.length) return false
        val c = input[i]
        return c == '~' || c == '}' || c == ')' || isJsSpace(c)
    }

    private fun isLineTerminator(c: Char): Boolean =
        c == '\n' || c == '\r' || c == '\u2028' || c == '\u2029'

    private fun apply(op: Op) {
        when (op) {
            Op.NONE -> {}
            Op.BEGIN_MU -> states.addLast("mu")
            Op.BEGIN_EMU -> states.addLast("emu")
            Op.BEGIN_RAW -> states.addLast("raw")
            Op.POP -> pop()
            Op.POP_BEGIN_RAW -> {
                pop()
                states.addLast("raw")
            }
            Op.POP_BEGIN_COM -> {
                pop()
                states.addLast("com")
            }
        }
    }

    private fun pop() {
        if (states.size > 1) states.removeLast()
    }

    private fun here(): SourceLocation =
        SourceLocation(srcName, Position(lastLine, lastColumn), Position(lastLine, lastColumn))

    /** Jison line counting: each CR, LF, or CRLF bumps the line; the column restarts after the last break. */
    private fun advanceLoc(length: Int): SourceLocation {
        val startLine = lastLine
        val startColumn = lastColumn
        val end = pos + length
        var i = pos
        var breaks = 0
        var lastBreakEnd = pos
        while (i < end) {
            val c = input[i]
            if (c == '\n' || c == '\r') {
                if (c == '\r' && i + 1 < end && input[i + 1] == '\n') i++
                i++
                breaks++
                lastBreakEnd = i
            } else {
                i++
            }
        }
        yylineno += breaks
        val endLine = yylineno + 1
        val endColumn = if (breaks > 0) end - lastBreakEnd else lastColumn + length
        lastLine = endLine
        lastColumn = endColumn
        return SourceLocation(srcName, Position(startLine, startColumn), Position(endLine, endColumn))
    }

    private enum class Op {
        NONE,
        BEGIN_MU,
        BEGIN_EMU,
        BEGIN_RAW,
        POP,
        POP_BEGIN_RAW,
        POP_BEGIN_COM,
    }

    private class Attempt(
        val kind: TokenKind?,
        val text: String,
        val length: Int,
        val op: Op,
    )
}
