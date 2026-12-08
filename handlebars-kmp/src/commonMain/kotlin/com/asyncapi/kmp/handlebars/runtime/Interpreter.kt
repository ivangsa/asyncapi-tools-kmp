package com.asyncapi.kmp.handlebars.runtime

import com.asyncapi.kmp.handlebars.BlockOptions
import com.asyncapi.kmp.handlebars.CompileOptions
import com.asyncapi.kmp.handlebars.DataFrame
import com.asyncapi.kmp.handlebars.Handlebars
import com.asyncapi.kmp.handlebars.HandlebarsException
import com.asyncapi.kmp.handlebars.Helper
import com.asyncapi.kmp.handlebars.HelperOptions
import com.asyncapi.kmp.handlebars.Partial
import com.asyncapi.kmp.handlebars.Template
import com.asyncapi.kmp.handlebars.TemplateBlock
import com.asyncapi.kmp.handlebars.parser.BlockStatement
import com.asyncapi.kmp.handlebars.parser.BooleanLiteral
import com.asyncapi.kmp.handlebars.parser.CommentStatement
import com.asyncapi.kmp.handlebars.parser.ContentStatement
import com.asyncapi.kmp.handlebars.parser.Decorator
import com.asyncapi.kmp.handlebars.parser.DecoratorBlock
import com.asyncapi.kmp.handlebars.parser.Hash
import com.asyncapi.kmp.handlebars.parser.MustacheStatement
import com.asyncapi.kmp.handlebars.parser.Node
import com.asyncapi.kmp.handlebars.parser.NullLiteral
import com.asyncapi.kmp.handlebars.parser.NumberLiteral
import com.asyncapi.kmp.handlebars.parser.PartialBlockStatement
import com.asyncapi.kmp.handlebars.parser.PartialStatement
import com.asyncapi.kmp.handlebars.parser.PathExpression
import com.asyncapi.kmp.handlebars.parser.Program
import com.asyncapi.kmp.handlebars.parser.SourceLocation
import com.asyncapi.kmp.handlebars.parser.StringLiteral
import com.asyncapi.kmp.handlebars.parser.SubExpression
import com.asyncapi.kmp.handlebars.parser.UndefinedLiteral
import com.asyncapi.kmp.handlebars.parser.expressionOriginal
import com.asyncapi.kmp.handlebars.parser.jsNumberToString
import com.asyncapi.kmp.handlebars.parser.scopedId
import com.asyncapi.kmp.handlebars.parser.simpleId

/**
 * AST interpreter for one render. Opcode semantics of `compiler.js` / `javascript-compiler.js`
 * without generating JavaScript.
 *
 * Upstream: `lib/handlebars/compiler/compiler.js`, `lib/handlebars/compiler/javascript-compiler.js`,
 * `lib/handlebars/runtime.js`.
 */
internal class Interpreter(
    private val env: Handlebars,
    private val compile: CompileOptions,
    private val helpers: Map<String, Helper>,
    private val hooks: Map<String, Helper>,
    private val partials: MutableMap<String, Any?>,
    private val knownHelpers: Set<String>,
) {
    private val partialFrames: ArrayDeque<MutableMap<String, Any?>> = ArrayDeque()

    init {
        partialFrames.addLast(partials)
    }

    fun render(template: Template, context: Any?, data: DataFrame?): String =
        renderTemplate(template, context, data, null, partial = false)

    private fun renderTemplate(
        template: Template,
        context: Any?,
        data: DataFrame?,
        incomingDepths: List<Any?>?,
        partial: Boolean,
    ): String {
        val frame = if (!partial && template.useData) initData(context, data) else data
        val track = template.useDepths || compile.compat
        val depths = when {
            !track -> null
            incomingDepths == null -> listOf(context)
            sameContext(context, incomingDepths.firstOrNull()) -> incomingDepths
            else -> listOf(context) + incomingDepths
        }
        if ((template.useDepths || compile.compat) && depths == null) {
            throw HandlebarsException("must pass parent depths")
        }
        val scope = Scope(
            context,
            frame,
            depths,
            listOf(ExecFrame(template.program.blockParams, null)),
        )
        val extras = collectInline(template.program, scope)
        return withPartials(extras) { exec(template.program, scope) }
    }

    private fun exec(program: Program, scope: Scope): String {
        val buf = StringBuilder()
        for (stmt in program.body) renderStmt(scope, stmt, buf)
        return buf.toString()
    }

    private fun renderStmt(scope: Scope, stmt: Node, buf: StringBuilder) {
        when (stmt) {
            is ContentStatement -> if (stmt.value.isNotEmpty()) buf.append(stmt.value)
            is CommentStatement -> Unit
            is MustacheStatement -> {
                val value = evalSexpr(scope, stmt.path, stmt.params, stmt.hash, stmt, null, null, false)
                buf.append(if (stmt.escaped && !compile.noEscape) escapeExpression(value) else appendText(value))
            }
            is BlockStatement -> {
                val value = evalSexpr(scope, stmt.path, stmt.params, stmt.hash, stmt, stmt.program, stmt.inverse, true)
                buf.append(appendText(value))
            }
            is PartialStatement -> buf.append(
                renderPartial(scope, stmt.name, stmt.params, stmt.hash, null, stmt.indent, stmt.loc),
            )
            is PartialBlockStatement -> buf.append(
                renderPartial(scope, stmt.name, stmt.params, stmt.hash, stmt.program, "", stmt.loc),
            )
            is Decorator, is DecoratorBlock -> Unit
            else -> throw HandlebarsException("Unexpected statement", stmt)
        }
    }

    private fun evalSexpr(
        scope: Scope,
        rawPath: Node,
        params: List<Node>,
        hash: Hash?,
        node: Node,
        program: Program?,
        inverse: Program?,
        forBlock: Boolean,
    ): Any? {
        val path = asPath(rawPath)
        when (classify(scope, path, node)) {
            SexprKind.HELPER -> {
                if (path.parts.isEmpty()) throw HandlebarsException("Missing helper: \"${path.original}\"", node)
                val helperName = path.parts[0]
                if (compile.knownHelpersOnly && helperName !in knownHelpers) {
                    throw HandlebarsException(
                        "You specified knownHelpersOnly, but used the unknown helper $helperName",
                        node,
                    )
                }
                val pack = evalParams(scope, params)
                val hashes = evalHash(scope, hash)
                val options = helperOptions(
                    scope,
                    path.original,
                    pack.values,
                    hashes.values,
                    hashes.types,
                    pack.types,
                    program,
                    inverse,
                )
                if (helperName in knownHelpers) {
                    val fn = helpers[helperName]
                        ?: throw HandlebarsException("Missing helper: \"$helperName\"")
                    return fn.apply(callThis(scope.context), options)
                }
                return invokeHelper(scope, path, simpleId(path), options)
            }
            SexprKind.AMBIGUOUS -> {
                val options = helperOptions(
                    scope,
                    path.parts[0],
                    emptyList(),
                    emptyMap(),
                    if (compile.stringParams) emptyMap() else null,
                    if (compile.stringParams) emptyList() else null,
                    program,
                    inverse,
                )
                return invokeAmbiguous(scope, path, options, forBlock)
            }
            SexprKind.SIMPLE -> {
                val value = lambda(scope, resolvePath(scope, path, falsy = false, strictTerminal = true))
                return if (forBlock) callBlockMissing(scope, path.original, value, program, inverse) else value
            }
        }
    }

    private fun invokeHelper(scope: Scope, path: PathExpression, simple: Boolean, options: HelperOptions): Any? {
        if (simple) {
            val registered = helpers[path.original]
            if (registered != null) return registered.apply(callThis(scope.context), options)
        }
        val looked = resolvePath(scope, path, falsy = true, strictTerminal = true)
        val target = if (!compile.strict && isJsFalsy(looked)) hooks["helperMissing"] else looked
        if (target is Helper) return target.apply(callThis(scope.context), options)
        throw HandlebarsException("${path.original}.call is not a function")
    }

    private fun invokeAmbiguous(scope: Scope, path: PathExpression, options: HelperOptions, forBlock: Boolean): Any? {
        val name = path.parts[0]
        val registered = helpers[name]
        val chosen = if (registered != null) {
            registered
        } else {
            val looked = resolvePath(scope, path, falsy = false, strictTerminal = true)
            if (!compile.strict && isNullish(looked)) hooks["helperMissing"] else looked
        }
        val result = if (chosen is Helper) chosen.apply(callThis(scope.context), options) else chosen
        if (forBlock && registered == null) {
            return callBlockMissing(scope, path.original, result, options)
        }
        return result
    }

    private fun callBlockMissing(scope: Scope, name: String, value: Any?, program: Program?, inverse: Program?): Any? {
        val options = helperOptions(scope, name, listOf(value), emptyMap(), null, null, program, inverse)
        return callBlockMissing(scope, name, value, options)
    }

    private fun callBlockMissing(scope: Scope, name: String, value: Any?, options: HelperOptions): Any? {
        val hook = hooks["blockHelperMissing"] ?: throw HandlebarsException("Missing helper: \"blockHelperMissing\"")
        val blockOptions = HelperOptions(
            name = name,
            params = listOf(value),
            hash = options.hash,
            data = options.data,
            fn = options.fn,
            inverse = options.inverse,
            types = options.types,
            hashTypes = options.hashTypes,
        )
        return hook.apply(callThis(scope.context), blockOptions)
    }

    private fun classify(scope: Scope, path: PathExpression, node: Node): SexprKind {
        val isSimple = simpleId(path)
        val blockParam = isSimple && path.parts.isNotEmpty() && blockParam(scope, path.parts[0]) !== NotFound
        val helperExpr = when (node) {
            is SubExpression -> true
            is MustacheStatement -> node.params.isNotEmpty() || node.hash != null
            is BlockStatement -> node.params.isNotEmpty() || node.hash != null
            else -> false
        }
        var isHelper = !blockParam && helperExpr
        var eligible = !blockParam && (isHelper || isSimple)
        if (eligible && !isHelper && path.parts.isNotEmpty()) {
            val name = path.parts[0]
            if (name in knownHelpers) isHelper = true else if (compile.knownHelpersOnly) eligible = false
        }
        return when {
            isHelper -> SexprKind.HELPER
            eligible -> SexprKind.AMBIGUOUS
            else -> SexprKind.SIMPLE
        }
    }

    private fun resolvePath(scope: Scope, path: PathExpression, falsy: Boolean, strictTerminal: Boolean): Any? {
        if (path.data) {
            return walk(dataAt(scope.data, path.depth), path.parts, 0, true, strictTerminal, path)
        }
        if (path.parts.isEmpty()) return contextAt(scope, path.depth)
        val scoped = scopedId(path)
        if (path.depth == 0 && !scoped) {
            val param = blockParam(scope, path.parts[0])
            if (param !== NotFound) {
                return walk(param, path.parts, 1, false, false, path)
            }
        }
        if (!scoped && compile.compat && path.depth == 0) {
            return walk(compatLookup(scope, path.parts[0]), path.parts, 1, falsy, strictTerminal, path)
        }
        return walk(contextAt(scope, path.depth), path.parts, 0, falsy, strictTerminal, path)
    }

    private fun walk(
        base: Any?,
        parts: List<String>,
        start: Int,
        falsy: Boolean,
        strictTerminal: Boolean,
        path: PathExpression,
    ): Any? {
        var current = base
        for (i in start until parts.size) {
            val last = i == parts.lastIndex
            current = readProp(current, parts[i], falsy, last && strictTerminal, path.loc)
        }
        return current
    }

    private fun readProp(base: Any?, name: String, falsy: Boolean, terminalStrict: Boolean, loc: SourceLocation?): Any? {
        if (terminalStrict && compile.strict) return strictGet(base, name, loc)
        if (compile.strict || compile.assumeObjects) return directGet(base, name)
        if (falsy) {
            if (isJsFalsy(base)) return base
            return lookupOwn(base, name)
        }
        if (isNullish(base)) return base
        return lookupOwn(base, name)
    }

    private fun strictGet(base: Any?, name: String, loc: SourceLocation?): Any? {
        if (isJsFalsy(base) || !hasOwn(base, name)) {
            throw HandlebarsException("\"$name\" not defined in ${describe(base)}", loc)
        }
        return lookupOwn(base, name)
    }

    private fun directGet(base: Any?, name: String): Any? {
        if (isNullish(base)) {
            throw HandlebarsException("Cannot read properties of undefined (reading '$name')")
        }
        return lookupOwn(base, name)
    }

    private fun compatLookup(scope: Scope, name: String): Any? {
        val depths = scope.depths ?: listOf(scope.context)
        for (depth in depths) {
            val result = if (isJsFalsy(depth)) depth else lookupOwn(depth, name)
            if (!isNullish(result)) return result
        }
        return Undefined
    }

    private fun lambda(scope: Scope, value: Any?): Any? {
        if (value !is Helper) return value
        return value.apply(callThis(scope.context), blankOptions(scope, ""))
    }

    private fun eval(scope: Scope, node: Node): Any? = when (node) {
        is SubExpression -> evalSexpr(scope, node.path, node.params, node.hash, node, null, null, false)
        is PathExpression -> resolvePath(scope, node, falsy = node.data, strictTerminal = false)
        is StringLiteral -> node.value
        is NumberLiteral -> node.value
        is BooleanLiteral -> node.value
        is UndefinedLiteral -> Undefined
        is NullLiteral -> null
        else -> throw HandlebarsException("Unexpected expression", node)
    }

    private fun evalParams(scope: Scope, nodes: List<Node>): ParamPack {
        if (!compile.stringParams) return ParamPack(nodes.map { eval(scope, it) }, null)
        val values = ArrayList<Any?>(nodes.size)
        val types = ArrayList<String>(nodes.size)
        for (node in nodes) {
            types.add(typeName(node))
            values.add(if (node is SubExpression) eval(scope, node) else stringParamValue(node))
        }
        return ParamPack(values, types)
    }

    private fun evalHash(scope: Scope, hash: Hash?): HashPack {
        if (hash == null) {
            return HashPack(emptyMap(), if (compile.stringParams) emptyMap() else null)
        }
        // QUIRK Q251 (fixed): pairs are inserted in source order. The JS compiler assigns
        // them right-to-left, so Object.keys is reversed.
        val values = LinkedHashMap<String, Any?>()
        val types = if (compile.stringParams) LinkedHashMap<String, String>() else null
        for (pair in hash.pairs) {
            if (types != null) {
                types[pair.key] = typeName(pair.value)
                values[pair.key] = if (pair.value is SubExpression) eval(scope, pair.value) else stringParamValue(pair.value)
            } else {
                values[pair.key] = eval(scope, pair.value)
            }
        }
        return HashPack(values, types)
    }

    private fun renderPartial(
        scope: Scope,
        nameNode: Node,
        params: List<Node>,
        hash: Hash?,
        program: Program?,
        indent: String,
        loc: SourceLocation?,
    ): String {
        if (params.size > 1) {
            throw HandlebarsException("Unsupported number of partial arguments: ${params.size}", loc)
        }
        var context = when {
            params.size == 1 -> eval(scope, params[0])
            compile.explicitPartialContext -> Undefined
            else -> scope.context
        }
        if (hash != null) context = mergeHash(context, evalHash(scope, hash).values)
        val dynamic = nameNode is SubExpression
        var name: String? = null
        var partial: Any? = null
        if (dynamic) {
            val value = eval(scope, nameNode)
            when {
                value is Partial || value is Template || value is Helper || value is PartialBlockClosure -> partial = value
                isNullish(value) || (value is String && value.isEmpty()) -> name = stringify(value).ifEmpty { "undefined" }
                else -> {
                    name = stringify(value)
                    partial = findPartial(name)
                }
            }
        } else {
            name = staticPartialName(nameNode)
            partial = findPartial(name)
            if (partial == null && name == "@partial-block") partial = readPartialBlock(scope)
        }
        var data = scope.data
        var closure: PartialBlockClosure? = null
        if (program != null) {
            val previous = readPartialBlock(scope)
            data = DataFrame.create(scope.data)
            closure = PartialBlockClosure(makeBlock(program, scope), previous)
            data["partial-block"] = closure
            if (partial == null) partial = closure
        }
        if (partial == null) {
            throw HandlebarsException("The partial ${name ?: "undefined"} could not be found")
        }
        val extras = closure?.block?.inlinePartials ?: emptyMap()
        val rendered = withPartials(extras) { invokePartial(partial, name, context, data, scope.depths) }
        val pad = if (compile.preventIndent) "" else indent
        if (compile.preventIndent && indent.isNotEmpty()) {
            return indent + applyIndent(rendered, pad)
        }
        return applyIndent(rendered, pad)
    }

    private fun invokePartial(partial: Any, name: String?, context: Any?, data: DataFrame?, depths: List<Any?>?): String {
        val resolved = when (partial) {
            is String -> {
                val compiled = env.compile(partial, compile)
                if (name != null) replacePartial(name, compiled)
                compiled
            }
            else -> partial
        }
        val text: String? = when (resolved) {
            is Template -> {
                val incoming = if (compile.compat) depths else null
                renderTemplate(resolved, context, data, incoming, partial = true)
            }
            is Partial -> resolved.render(context)
            is Helper -> {
                val value = resolved.apply(callThis(context), blankOptions(Scope(context, data, depths, emptyList()), name ?: ""))
                if (value == null) null else appendText(value)
            }
            is PartialBlockClosure -> {
                val frame = DataFrame.create(data)
                if (resolved.previous != null && resolved.previous !== Undefined) {
                    frame["partial-block"] = resolved.previous
                }
                resolved.block.apply(context, BlockOptions(frame, null))
            }
            is BlockClosure -> invokeClosure(resolved, context, BlockOptions(data, null))
            else -> throw HandlebarsException(
                "The partial ${name ?: "undefined"} could not be compiled: partials must be strings or functions returning strings",
            )
        }
        if (text == null && (resolved is Partial || resolved is Helper)) {
            throw HandlebarsException(
                "The partial ${name ?: "undefined"} returned no output: partials must return a string",
            )
        }
        return text ?: ""
    }

    private fun makeBlock(program: Program, scope: Scope): BlockClosure {
        val extras = collectInline(program, scope)
        return BlockClosure(program, scope, extras)
    }

    private fun invokeClosure(block: BlockClosure, context: Any?, options: BlockOptions?): String =
        withPartials(block.inlinePartials) {
            val data = options?.data ?: block.scope.data
            val frames = listOf(ExecFrame(block.program.blockParams, options?.blockParams)) + block.scope.frames
            val depths = adjustDepths(block.scope.depths, context)
            exec(block.program, Scope(context, data, depths, frames))
        }

    /**
     * `*inline` decorators on this program only (not nested helper bodies).
     * Unknown decorator names throw here, when the program is wrapped, so an untaken branch still fails.
     *
     * Upstream: `lib/handlebars/decorators/inline.js`, `runtime.js` `executeDecorators`.
     */
    private fun collectInline(program: Program, scope: Scope): Map<String, BlockClosure> {
        val map = LinkedHashMap<String, BlockClosure>()
        for (stmt in program.body) {
            val (path, params, child) = when (stmt) {
                is Decorator -> Triple(stmt.path, stmt.params, null)
                is DecoratorBlock -> Triple(stmt.path, stmt.params, stmt.program)
                else -> continue
            }
            val name = decoratorName(path)
            if (name != "inline") throw HandlebarsException("Missing decorator: \"$name\"", stmt)
            val arg = if (params.isEmpty()) Undefined else eval(scope, params[0])
            val partialName = if (arg is String) arg else jsPropertyName(arg)
            val body = child ?: emptyProgram()
            map[partialName] = BlockClosure(body, scope, collectInline(body, scope))
        }
        return map
    }

    private fun findPartial(name: String): Any? {
        for (i in partialFrames.lastIndex downTo 0) {
            val frame = partialFrames[i]
            if (frame.containsKey(name)) return frame[name]
        }
        return null
    }

    private fun replacePartial(name: String, value: Any?) {
        for (i in partialFrames.lastIndex downTo 0) {
            val frame = partialFrames[i]
            if (frame.containsKey(name)) {
                frame[name] = value
                return
            }
        }
        partialFrames.last()[name] = value
    }

    private inline fun <T> withPartials(extra: Map<String, BlockClosure>, body: () -> T): T {
        if (extra.isEmpty()) return body()
        val frame = LinkedHashMap<String, Any?>(extra.size)
        for ((key, value) in extra) frame[key] = value
        partialFrames.addLast(frame)
        try {
            return body()
        } finally {
            partialFrames.removeLast()
        }
    }

    private fun helperOptions(
        scope: Scope,
        name: String,
        params: List<Any?>,
        hash: Map<String, Any?>,
        hashTypes: Map<String, String>?,
        types: List<String>?,
        program: Program?,
        inverse: Program?,
    ): HelperOptions {
        val hasBlock = program != null || inverse != null
        return HelperOptions(
            name = name,
            params = params,
            hash = hash,
            data = scope.data,
            fn = if (!hasBlock) null else if (program != null) makeBlock(program, scope) else NOOP,
            inverse = if (!hasBlock) null else if (inverse != null) makeBlock(inverse, scope) else NOOP,
            types = types,
            hashTypes = hashTypes,
        )
    }

    private fun blankOptions(scope: Scope, name: String): HelperOptions = HelperOptions(
        name = name,
        params = emptyList(),
        hash = emptyMap(),
        data = scope.data,
        fn = null,
        inverse = null,
    )

    private fun blockParam(scope: Scope, name: String): Any? {
        for (frame in scope.frames) {
            val names = frame.names ?: continue
            val index = names.indexOf(name)
            if (index >= 0) {
                val values = frame.values
                return if (values != null && index < values.size) values[index] else Undefined
            }
        }
        return NotFound
    }

    private fun contextAt(scope: Scope, depth: Int): Any? {
        val depths = scope.depths
        if (depths != null) return if (depth < depths.size) depths[depth] else Undefined
        if (depth == 0) return scope.context
        throw HandlebarsException("must pass parent depths")
    }

    private fun dataAt(data: DataFrame?, depth: Int): Any? {
        var value = data
        var left = depth
        while (value != null && left > 0) {
            value = value.parent
            left--
        }
        return if (value != null) value else Undefined
    }

    private fun readPartialBlock(scope: Scope): Any? {
        val data = scope.data ?: return null
        return if (data.contains("partial-block")) data.read("partial-block") else null
    }

    private fun initData(context: Any?, data: DataFrame?): DataFrame {
        if (data != null && data.contains("root")) return data
        val frame = DataFrame.create(data)
        frame["root"] = context
        return frame
    }

    private inner class BlockClosure(
        val program: Program,
        val scope: Scope,
        val inlinePartials: Map<String, BlockClosure>,
    ) : TemplateBlock, ProgramBlock {
        override val declaredBlockParams: Int
            get() = program.blockParams?.size ?: 0

        override fun apply(context: Any?, options: BlockOptions?): String = invokeClosure(this, context, options)
    }

    private class PartialBlockClosure(val block: BlockClosure, val previous: Any?)
}

private enum class SexprKind { HELPER, AMBIGUOUS, SIMPLE }

private class ExecFrame(val names: List<String>?, val values: List<Any?>?)

private class Scope(
    val context: Any?,
    val data: DataFrame?,
    val depths: List<Any?>?,
    val frames: List<ExecFrame>,
)

private class ParamPack(val values: List<Any?>, val types: List<String>?)

private class HashPack(val values: Map<String, Any?>, val types: Map<String, String>?)

/** Block program produced by the interpreter. [declaredBlockParams] is the `as |…|` count. */
internal interface ProgramBlock : TemplateBlock {
    public val declaredBlockParams: Int
}

private fun emptyProgram(): Program = Program(mutableListOf())

private object NotFound

private fun asPath(node: Node): PathExpression = when (node) {
    is PathExpression -> node
    is StringLiteral -> PathExpression(false, 0, listOf(node.value), node.value, node.loc)
    is NumberLiteral -> {
        val text = jsNumberToString(node.value)
        PathExpression(false, 0, listOf(text), text, node.loc)
    }
    is BooleanLiteral -> {
        val text = if (node.value) "true" else "false"
        PathExpression(false, 0, listOf(text), text, node.loc)
    }
    is UndefinedLiteral -> PathExpression(false, 0, listOf("undefined"), "undefined", node.loc)
    is NullLiteral -> PathExpression(false, 0, listOf("null"), "null", node.loc)
    else -> throw HandlebarsException("Unexpected path", node)
}

private fun callThis(context: Any?): Any? = if (context == null || context === Undefined) NullContext else context

private fun adjustDepths(depths: List<Any?>?, context: Any?): List<Any?>? {
    if (depths == null) return null
    val top = depths.firstOrNull()
    if (sameContext(context, top)) return depths
    // wrapProgram: `nullContext` against a null depth0 is the same frame.
    if (context === NullContext && top == null) return depths
    return listOf(context) + depths
}

private fun appendText(value: Any?): String = if (isNullish(value)) "" else stringify(value)

private fun mergeHash(context: Any?, hash: Map<String, Any?>): Map<String, Any?> {
    val out = LinkedHashMap<String, Any?>()
    val map = asStringMap(context)
    if (map != null) {
        for ((key, value) in map) out[key] = value
    }
    out.putAll(hash)
    return out
}

private fun applyIndent(text: String, indent: String): String {
    if (indent.isEmpty()) return text
    val lines = text.split('\n')
    return buildString {
        for (i in lines.indices) {
            if (i > 0) append('\n')
            if (lines[i].isEmpty() && i == lines.lastIndex) append(lines[i]) else append(indent).append(lines[i])
        }
    }
}

private fun staticPartialName(node: Node): String = when (node) {
    is PathExpression -> node.original
    is StringLiteral -> node.value
    is NumberLiteral -> jsNumberToString(node.value)
    is BooleanLiteral -> if (node.value) "true" else "false"
    else -> expressionOriginal(node)
}

private fun decoratorName(node: Node): String = when (node) {
    is PathExpression -> if (node.parts.isNotEmpty()) node.parts[0] else node.original
    else -> expressionOriginal(node)
}

private fun typeName(node: Node): String = when (node) {
    is SubExpression -> "SubExpression"
    is PathExpression -> "PathExpression"
    is StringLiteral -> "StringLiteral"
    is NumberLiteral -> "NumberLiteral"
    is BooleanLiteral -> "BooleanLiteral"
    is UndefinedLiteral -> "UndefinedLiteral"
    is NullLiteral -> "NullLiteral"
    else -> "undefined"
}

private val STRING_PARAM_PREFIX = Regex("^(\\.?\\./)*")

private fun stringParamValue(node: Node): Any? = when (node) {
    is PathExpression -> node.original.replace(STRING_PARAM_PREFIX, "").replace('/', '.')
    is StringLiteral -> node.value
    is NumberLiteral -> node.value
    is BooleanLiteral -> node.value
    is UndefinedLiteral -> ""
    is NullLiteral -> ""
    else -> ""
}
