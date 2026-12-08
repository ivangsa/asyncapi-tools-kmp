package com.asyncapi.kmp.handlebars.parser

/**
 * Handlebars AST. Sealed tree nodes (no structural equality): the compiler and the printer
 * identify nodes by type and read fields the way `print(ast)` and the location specs do.
 *
 * Upstream: `lib/handlebars/compiler/ast.js`, `lib/handlebars/compiler/helpers.js` (`SourceLocation`)
 */
internal class Position(
    val line: Int,
    val column: Int,
)

internal class SourceLocation(
    val source: String?,
    val start: Position,
    val end: Position,
)

/** `~` flags. An all-false value stands in for upstream's empty `{}` strip on raw blocks. */
internal class StripFlags(
    val open: Boolean = false,
    val close: Boolean = false,
)

internal class ParseOptions(
    val srcName: String? = null,
    val ignoreStandalone: Boolean = false,
)

/**
 * Upstream: `lib/handlebars/exception.js`. Appends ` - line:column` when [loc] has a start.
 */
internal class HandlebarsException(message: String) : RuntimeException(message) {
    constructor(message: String, loc: SourceLocation?) : this(withLoc(message, loc))
    constructor(message: String, node: Node?) : this(message, node?.loc)
}

private fun withLoc(message: String, loc: SourceLocation?): String {
    val start = loc?.start ?: return message
    return message + " - " + start.line + ":" + start.column
}

internal sealed class Node {
    abstract val loc: SourceLocation?
}

internal class Program(
    val body: MutableList<Node>,
    var blockParams: List<String>? = null,
    var chained: Boolean = false,
    val strip: StripFlags = StripFlags(),
    location: SourceLocation? = null,
) : Node() {
    override var loc: SourceLocation? = location
}

internal class MustacheStatement(
    val path: Node,
    val params: MutableList<Node>,
    val hash: Hash?,
    val escaped: Boolean,
    val strip: StripFlags,
    override val loc: SourceLocation?,
) : Node()

internal class Decorator(
    val path: Node,
    val params: MutableList<Node>,
    val hash: Hash?,
    val escaped: Boolean,
    val strip: StripFlags,
    override val loc: SourceLocation?,
) : Node()

internal sealed class BlockBase : Node() {
    abstract val path: Node
    abstract val params: MutableList<Node>
    abstract val hash: Hash?
    abstract val program: Program?
    abstract val inverse: Program?
    abstract val openStrip: StripFlags
    abstract val inverseStrip: StripFlags?
    abstract var closeStrip: StripFlags?
}

internal class BlockStatement(
    override val path: Node,
    override val params: MutableList<Node>,
    override val hash: Hash?,
    override val program: Program?,
    override val inverse: Program?,
    override val openStrip: StripFlags,
    override val inverseStrip: StripFlags?,
    override var closeStrip: StripFlags?,
    override val loc: SourceLocation?,
) : BlockBase()

internal class DecoratorBlock(
    override val path: Node,
    override val params: MutableList<Node>,
    override val hash: Hash?,
    override val program: Program?,
    override val inverse: Program?,
    override val openStrip: StripFlags,
    override val inverseStrip: StripFlags?,
    override var closeStrip: StripFlags?,
    override val loc: SourceLocation?,
) : BlockBase()

internal class PartialStatement(
    val name: Node,
    val params: MutableList<Node>,
    val hash: Hash?,
    var indent: String,
    val strip: StripFlags,
    override val loc: SourceLocation?,
) : Node()

internal class PartialBlockStatement(
    val name: Node,
    val params: MutableList<Node>,
    val hash: Hash?,
    val program: Program,
    val openStrip: StripFlags,
    val closeStrip: StripFlags,
    override val loc: SourceLocation?,
) : Node()

internal class ContentStatement(
    val original: String,
    var value: String,
    override val loc: SourceLocation?,
) : Node() {
    var leftStripped: Boolean = false
    var rightStripped: Boolean = false
}

internal class CommentStatement(
    val value: String,
    val strip: StripFlags,
    override val loc: SourceLocation?,
) : Node()

internal class SubExpression(
    val path: Node,
    val params: MutableList<Node>,
    val hash: Hash?,
    override val loc: SourceLocation?,
) : Node()

internal class PathExpression(
    val data: Boolean,
    val depth: Int,
    val parts: List<String>,
    val original: String,
    override val loc: SourceLocation?,
) : Node()

internal class StringLiteral(
    val value: String,
    val original: String,
    override val loc: SourceLocation?,
) : Node()

internal class NumberLiteral(
    val value: Double,
    val original: Double,
    override val loc: SourceLocation?,
) : Node()

internal class BooleanLiteral(
    val value: Boolean,
    val original: Boolean,
    override val loc: SourceLocation?,
) : Node()

internal class UndefinedLiteral(
    override val loc: SourceLocation?,
) : Node()

internal class NullLiteral(
    override val loc: SourceLocation?,
) : Node()

internal class Hash(
    val pairs: MutableList<HashPair>,
    override val loc: SourceLocation?,
) : Node()

internal class HashPair(
    val key: String,
    val value: Node,
    override val loc: SourceLocation?,
) : Node()

/**
 * Upstream: `lib/handlebars/compiler/ast.js` `AST.helpers`.
 * A non-null [hash] is truthy even when it has no pairs (upstream `{}`).
 */
internal fun helperExpression(node: Node): Boolean = when (node) {
    is SubExpression -> true
    is MustacheStatement -> node.params.isNotEmpty() || node.hash != null
    is BlockStatement -> node.params.isNotEmpty() || node.hash != null
    else -> false
}

/** `/^\.|this\b/` against [original]. `\b` is an ASCII word boundary after `this` only. */
internal fun scopedId(original: String): Boolean {
    if (original.startsWith(".")) return true
    var from = 0
    while (from <= original.length - 4) {
        val at = original.indexOf("this", from)
        if (at < 0) return false
        val after = at + 4
        if (after >= original.length || !isAsciiWord(original[after])) return true
        from = at + 1
    }
    return false
}

internal fun scopedId(path: PathExpression): Boolean = scopedId(path.original)

internal fun simpleId(path: PathExpression): Boolean =
    path.parts.size == 1 && !scopedId(path) && path.depth == 0

internal fun isAsciiWord(c: Char): Boolean =
    c in 'A'..'Z' || c in 'a'..'z' || c in '0'..'9' || c == '_'

/**
 * JS `Number` → string for the printer (`1` not `1.0`). Spec literals are small and simple;
 * integers in the safe range print without a fraction, everything else uses [Double.toString].
 */
internal fun jsNumberToString(n: Double): String {
    if (n.isNaN()) return "NaN"
    if (n == Double.POSITIVE_INFINITY) return "Infinity"
    if (n == Double.NEGATIVE_INFINITY) return "-Infinity"
    if (n == 0.0) return "0"
    val asLong = n.toLong()
    if (asLong.toDouble() == n && asLong in -9007199254740991L..9007199254740991L) {
        return asLong.toString()
    }
    return n.toString()
}

/** Value used by the partial printer (`name.original`) and by mismatch messages. */
internal fun expressionOriginal(node: Node): String = when (node) {
    is PathExpression -> node.original
    is StringLiteral -> node.value
    is NumberLiteral -> jsNumberToString(node.value)
    is BooleanLiteral -> if (node.value) "true" else "false"
    is UndefinedLiteral -> "undefined"
    is NullLiteral -> "null"
    else -> "undefined"
}
