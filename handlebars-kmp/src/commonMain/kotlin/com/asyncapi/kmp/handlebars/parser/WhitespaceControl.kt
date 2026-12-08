package com.asyncapi.kmp.handlebars.parser

/**
 * Standalone-line and `~` stripping. Children are visited before the parent strips.
 * `isPrevWhitespace` / `isNextWhitespace` read [ContentStatement.original]; `omitLeft` / `omitRight`
 * edit [ContentStatement.value]. Patterns are scanned by hand so a long run of spaces stays linear
 * and JVM/JS agree (D15).
 *
 * Upstream: `lib/handlebars/compiler/whitespace-control.js`
 */
internal fun whitespaceControl(program: Program, options: ParseOptions = ParseOptions()): Program {
    WhitespaceControl(options).accept(program)
    return program
}

private class StripInfo(
    val open: Boolean = false,
    val close: Boolean = false,
    val openStandalone: Boolean = false,
    val closeStandalone: Boolean = false,
    val inlineStandalone: Boolean = false,
)

private class WhitespaceControl(private val options: ParseOptions) {
    private var isRootSeen = false

    fun accept(node: Node?): StripInfo? {
        if (node == null) return null
        return when (node) {
            is Program -> {
                visitProgram(node)
                null
            }
            is BlockStatement -> visitBlock(node.program, node.inverse, node.openStrip, node.inverseStrip, node.closeStrip)
            is DecoratorBlock -> visitBlock(node.program, node.inverse, node.openStrip, node.inverseStrip, node.closeStrip)
            is PartialBlockStatement -> visitBlock(node.program, null, node.openStrip, null, node.closeStrip)
            is MustacheStatement -> StripInfo(open = node.strip.open, close = node.strip.close)
            is Decorator -> StripInfo(open = node.strip.open, close = node.strip.close)
            is PartialStatement -> StripInfo(
                inlineStandalone = true,
                open = node.strip.open,
                close = node.strip.close,
            )
            is CommentStatement -> StripInfo(
                inlineStandalone = true,
                open = node.strip.open,
                close = node.strip.close,
            )
            else -> null
        }
    }

    private fun visitProgram(program: Program) {
        val doStandalone = !options.ignoreStandalone
        val isRoot = !isRootSeen
        isRootSeen = true
        val body = program.body
        var i = 0
        while (i < body.size) {
            val current = body[i]
            val strip = accept(current)
            if (strip == null) {
                i++
                continue
            }
            val prevWs = isPrevWhitespace(body, i, isRoot)
            val nextWs = isNextWhitespace(body, i, isRoot)
            val openStandalone = strip.openStandalone && prevWs
            val closeStandalone = strip.closeStandalone && nextWs
            val inlineStandalone = strip.inlineStandalone && prevWs && nextWs
            if (strip.close) omitRight(body, i, multiple = true)
            if (strip.open) omitLeft(body, i, multiple = true)
            if (doStandalone && inlineStandalone) {
                omitRight(body, i, multiple = false)
                if (omitLeft(body, i, multiple = false) && current is PartialStatement) {
                    val prev = body.getOrNull(i - 1) as? ContentStatement
                    if (prev != null) current.indent = trailingIndent(prev.original)
                }
            }
            if (doStandalone && openStandalone) {
                val inner = (current as? BlockBase)?.program
                    ?: (current as? BlockBase)?.inverse
                    ?: (current as? PartialBlockStatement)?.program
                if (inner != null) omitRight(inner.body, null, multiple = false)
                omitLeft(body, i, multiple = false)
            }
            if (doStandalone && closeStandalone) {
                omitRight(body, i, multiple = false)
                val inner = (current as? BlockBase)?.inverse
                    ?: (current as? BlockBase)?.program
                    ?: (current as? PartialBlockStatement)?.program
                if (inner != null) omitLeft(inner.body, null, multiple = false)
            }
            i++
        }
    }

    private fun visitBlock(
        programNode: Program?,
        inverseNode: Program?,
        openStrip: StripFlags,
        inverseStrip: StripFlags?,
        closeStrip: StripFlags?,
    ): StripInfo {
        accept(programNode)
        accept(inverseNode)
        val program = programNode ?: inverseNode
        val inverse = if (programNode != null) inverseNode else null
        var firstInverse = inverse
        var lastInverse = inverse
        if (inverse != null && inverse.chained) {
            val head = inverse.body.firstOrNull() as? BlockBase
            if (head?.program != null) firstInverse = head.program
            var cursor: Program = inverse
            while (cursor.chained) {
                val tail = cursor.body.lastOrNull() as? BlockBase
                val next = tail?.program ?: break
                cursor = next
                lastInverse = next
            }
        }
        if (program == null) return StripInfo()
        val anchor = firstInverse ?: program
        val strip = StripInfo(
            open = openStrip.open,
            close = closeStrip?.close == true,
            openStandalone = isNextWhitespace(program.body, null, false),
            closeStandalone = isPrevWhitespace(anchor.body, null, false),
        )
        if (openStrip.close) omitRight(program.body, null, multiple = true)
        if (inverse != null) {
            if (inverseStrip?.open == true) omitLeft(program.body, null, multiple = true)
            if (inverseStrip?.close == true && firstInverse != null) {
                omitRight(firstInverse.body, null, multiple = true)
            }
            if (closeStrip?.open == true && lastInverse != null) {
                omitLeft(lastInverse.body, null, multiple = true)
            }
            if (!options.ignoreStandalone &&
                isPrevWhitespace(program.body, null, false) &&
                firstInverse != null &&
                isNextWhitespace(firstInverse.body, null, false)
            ) {
                omitLeft(program.body, null, multiple = false)
                omitRight(firstInverse.body, null, multiple = false)
            }
        } else if (closeStrip?.open == true) {
            omitLeft(program.body, null, multiple = true)
        }
        return strip
    }
}

private fun isPrevWhitespace(body: List<Node>, i: Int?, isRoot: Boolean): Boolean {
    val idx = i ?: body.size
    val prev = body.getOrNull(idx - 1) ?: return isRoot
    if (prev !is ContentStatement) return false
    val sibling = body.getOrNull(idx - 2)
    val original = prev.original
    return if (sibling != null || !isRoot) {
        hasTrailingNewlineWs(original)
    } else {
        isAllJsSpace(original) || hasTrailingNewlineWs(original)
    }
}

private fun isNextWhitespace(body: List<Node>, i: Int?, isRoot: Boolean): Boolean {
    val idx = i ?: -1
    val next = body.getOrNull(idx + 1) ?: return isRoot
    if (next !is ContentStatement) return false
    val sibling = body.getOrNull(idx + 2)
    val original = next.original
    return if (sibling != null || !isRoot) {
        startsWithBreak(original)
    } else {
        startsWithBreak(original) || isAllJsSpace(original)
    }
}

/** `(?:^|\S)[^\S\n]*\n\s*$` */
private fun hasTrailingNewlineWs(s: String): Boolean {
    val lastNl = s.lastIndexOf('\n')
    if (lastNl < 0) return false
    for (j in lastNl + 1 until s.length) {
        if (!isJsSpace(s[j])) return false
    }
    var k = lastNl
    while (k > 0 && isJsSpace(s[k - 1]) && s[k - 1] != '\n') k--
    if (k == 0) return true
    return !isJsSpace(s[k - 1])
}

/** `/^\s*?\r?\n/` — earliest newline after leading whitespace. */
private fun startsWithBreak(s: String): Boolean {
    var i = 0
    while (i < s.length && isJsSpace(s[i])) {
        if (s[i] == '\n') return true
        if (s[i] == '\r' && i + 1 < s.length && s[i + 1] == '\n') return true
        i++
    }
    return false
}

private fun isAllJsSpace(s: String): Boolean {
    for (c in s) if (!isJsSpace(c)) return false
    return true
}

private fun omitRight(body: MutableList<Node>, i: Int?, multiple: Boolean) {
    val idx = if (i == null) 0 else i + 1
    val current = body.getOrNull(idx) as? ContentStatement ?: return
    if (!multiple && current.rightStripped) return
    val original = current.value
    current.value = if (multiple) stripLeadingSpace(original) else stripLeadingLine(original)
    current.rightStripped = current.value != original
}

private fun omitLeft(body: MutableList<Node>, i: Int?, multiple: Boolean): Boolean {
    val idx = if (i == null) body.size - 1 else i - 1
    val current = body.getOrNull(idx) as? ContentStatement ?: return false
    if (!multiple && current.leftStripped) return false
    val original = current.value
    current.value = if (multiple) stripTrailingSpace(original) else stripTrailingTabs(original)
    current.leftStripped = current.value != original
    return current.leftStripped
}

private fun stripLeadingSpace(s: String): String {
    var i = 0
    while (i < s.length && isJsSpace(s[i])) i++
    return if (i == 0) s else s.substring(i)
}

/** `^[ \t]*\r?\n?` */
private fun stripLeadingLine(s: String): String {
    var i = 0
    while (i < s.length && (s[i] == ' ' || s[i] == '\t')) i++
    if (i < s.length && s[i] == '\r') i++
    if (i < s.length && s[i] == '\n') i++
    return if (i == 0) s else s.substring(i)
}

/** `(^|\S)\s+$` → keep the non-space (or the start). */
private fun stripTrailingSpace(s: String): String {
    var i = s.length
    while (i > 0 && isJsSpace(s[i - 1])) i--
    return if (i == s.length) s else s.substring(0, i)
}

/** `(^|[^ \t])[ \t]+$` */
private fun stripTrailingTabs(s: String): String {
    var i = s.length
    while (i > 0 && (s[i - 1] == ' ' || s[i - 1] == '\t')) i--
    return if (i == s.length) s else s.substring(0, i)
}

/** `(?:^|[^ \t])([ \t]+)$` */
private fun trailingIndent(original: String): String {
    var i = original.length
    while (i > 0 && (original[i - 1] == ' ' || original[i - 1] == '\t')) i--
    return original.substring(i)
}
