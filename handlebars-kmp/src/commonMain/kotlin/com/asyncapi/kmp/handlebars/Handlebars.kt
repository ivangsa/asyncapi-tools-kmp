package com.asyncapi.kmp.handlebars

import com.asyncapi.kmp.handlebars.parser.Node
import com.asyncapi.kmp.handlebars.parser.ParseOptions
import com.asyncapi.kmp.handlebars.parser.PathExpression
import com.asyncapi.kmp.handlebars.parser.Program
import com.asyncapi.kmp.handlebars.parser.parse
import com.asyncapi.kmp.handlebars.runtime.BUILTIN_HELPER_NAMES
import com.asyncapi.kmp.handlebars.runtime.Interpreter
import com.asyncapi.kmp.handlebars.runtime.blockHelperMissingHook
import com.asyncapi.kmp.handlebars.runtime.helperMissingHook
import com.asyncapi.kmp.handlebars.runtime.installBuiltins
import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic

/**
 * Handlebars environment: compile templates, register helpers and partials.
 *
 * The runtime is an AST interpreter. It does not generate JavaScript.
 *
 * Upstream: `lib/handlebars/base.js`, `lib/handlebars/runtime.js`.
 */
public class Handlebars {
    private val helpers: MutableMap<String, Helper> = LinkedHashMap()
    private val partials: MutableMap<String, Any?> = LinkedHashMap()
    private val disabledBuiltins: MutableSet<String> = LinkedHashSet()

    /** `log` helper output. Read at render time. Default sink is a no-op. */
    public var logger: HandlebarsLogger = FilteringHandlebarsLogger()

    @JvmOverloads
    public fun compile(template: String, options: CompileOptions = CompileOptions()): Template {
        val program = parse(template, ParseOptions(options.srcName, options.ignoreStandalone))
        return Template(
            this,
            program,
            options,
            useData = options.data || mentionsData(program),
            useDepths = options.compat || mentionsDepth(program),
        )
    }

    public fun registerHelper(name: String, helper: Helper) {
        helpers[name] = helper
        disabledBuiltins.remove(name)
    }

    public fun registerHelpers(helpers: Map<String, Helper>) {
        for ((name, helper) in helpers) registerHelper(name, helper)
    }

    public fun unregisterHelper(name: String) {
        helpers.remove(name)
        if (name in BUILTIN_HELPER_NAMES) disabledBuiltins.add(name)
    }

    /** Throws when [partial] is null (Java callers can pass null). */
    public fun registerPartial(name: String, partial: String?) {
        if (partial == null) {
            throw HandlebarsException("Attempting to register a partial called \"$name\" as undefined")
        }
        partials[name] = partial
    }

    public fun registerPartial(name: String, partial: Partial) {
        partials[name] = partial
    }

    public fun registerPartials(partials: Map<String, String>) {
        for ((name, partial) in partials) registerPartial(name, partial)
    }

    public fun unregisterPartial(name: String) {
        partials.remove(name)
    }

    internal fun helpersView(): Map<String, Helper> = helpers

    internal fun partialsView(): Map<String, Any?> = partials

    internal fun disabledBuiltinsView(): Set<String> = disabledBuiltins

    public companion object {
        @JvmStatic
        public fun create(): Handlebars = Handlebars()

        /** Copy of [parent]'s own keys, linked for `@../`. */
        @JvmStatic
        @JvmOverloads
        public fun createFrame(parent: DataFrame? = null): DataFrame = DataFrame.create(parent)
    }
}

/**
 * A compiled template. [apply] resolves helpers and partials from the environment at render time.
 *
 * Upstream: `lib/handlebars/runtime.js` `template`.
 */
public class Template internal constructor(
    internal val env: Handlebars,
    internal val program: Program,
    internal val options: CompileOptions,
    internal val useData: Boolean,
    internal val useDepths: Boolean,
) {
    @JvmOverloads
    public fun apply(context: Any? = null, runtime: RuntimeOptions = RuntimeOptions()): String {
        val merged = LinkedHashMap<String, Helper>()
        installBuiltins(merged, env)
        for (name in env.disabledBuiltinsView()) merged.remove(name)
        merged.putAll(env.helpersView())
        merged.putAll(runtime.helpers)
        val hooks = LinkedHashMap<String, Helper>()
        val helperMissing = merged["helperMissing"] ?: helperMissingHook
        val blockMissing = merged["blockHelperMissing"] ?: blockHelperMissingHook(merged)
        hooks["helperMissing"] = helperMissing
        hooks["blockHelperMissing"] = blockMissing
        if (runtime.allowCallsToHelperMissing) {
            merged["helperMissing"] = helperMissing
            merged["blockHelperMissing"] = blockMissing
        } else {
            merged.remove("helperMissing")
            merged.remove("blockHelperMissing")
        }
        val partials = LinkedHashMap<String, Any?>()
        partials.putAll(env.partialsView())
        for ((name, partial) in runtime.partials) {
            if (partial == null) {
                throw HandlebarsException("Attempting to register a partial called \"$name\" as undefined")
            }
            partials[name] = partial
        }
        val known = LinkedHashSet<String>()
        known.addAll(BUILTIN_KNOWN_HELPERS)
        for ((name, on) in options.knownHelpers) if (on) known.add(name)
        return Interpreter(env, options, merged, hooks, partials, known).render(this, context, runtime.data)
    }
}

internal val BUILTIN_KNOWN_HELPERS: Set<String> = setOf(
    "helperMissing",
    "blockHelperMissing",
    "each",
    "if",
    "unless",
    "with",
    "log",
    "lookup",
)

private fun mentionsData(node: Node): Boolean = walk(node) { it is PathExpression && it.data }

private fun mentionsDepth(node: Node): Boolean = walk(node) { it is PathExpression && it.depth > 0 }

private fun walk(node: Node, pred: (Node) -> Boolean): Boolean {
    if (pred(node)) return true
    for (child in children(node)) if (walk(child, pred)) return true
    return false
}

private fun children(node: Node): List<Node> = when (node) {
    is Program -> node.body
    is com.asyncapi.kmp.handlebars.parser.MustacheStatement -> paramsOf(node.path, node.params, node.hash)
    is com.asyncapi.kmp.handlebars.parser.BlockStatement -> blockChildren(node.path, node.params, node.hash, node.program, node.inverse)
    is com.asyncapi.kmp.handlebars.parser.Decorator -> paramsOf(node.path, node.params, node.hash)
    is com.asyncapi.kmp.handlebars.parser.DecoratorBlock -> blockChildren(node.path, node.params, node.hash, node.program, node.inverse)
    is com.asyncapi.kmp.handlebars.parser.PartialStatement -> paramsOf(node.name, node.params, node.hash)
    is com.asyncapi.kmp.handlebars.parser.PartialBlockStatement -> paramsOf(node.name, node.params, node.hash) + node.program
    is com.asyncapi.kmp.handlebars.parser.SubExpression -> paramsOf(node.path, node.params, node.hash)
    is com.asyncapi.kmp.handlebars.parser.Hash -> node.pairs
    is com.asyncapi.kmp.handlebars.parser.HashPair -> listOf(node.value)
    else -> emptyList()
}

private fun paramsOf(path: Node, params: List<Node>, hash: com.asyncapi.kmp.handlebars.parser.Hash?): List<Node> {
    val out = ArrayList<Node>(params.size + 2)
    out.add(path)
    out.addAll(params)
    if (hash != null) out.add(hash)
    return out
}

private fun blockChildren(
    path: Node,
    params: List<Node>,
    hash: com.asyncapi.kmp.handlebars.parser.Hash?,
    program: Program?,
    inverse: Program?,
): List<Node> {
    val out = ArrayList<Node>()
    out.addAll(paramsOf(path, params, hash))
    if (program != null) out.add(program)
    if (inverse != null) out.add(inverse)
    return out
}
