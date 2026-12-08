package com.asyncapi.kmp.handlebars.runtime

import com.asyncapi.kmp.handlebars.BlockOptions
import com.asyncapi.kmp.handlebars.DataFrame
import com.asyncapi.kmp.handlebars.Handlebars
import com.asyncapi.kmp.handlebars.HandlebarsException
import com.asyncapi.kmp.handlebars.Helper
import com.asyncapi.kmp.handlebars.HelperOptions
import com.asyncapi.kmp.handlebars.TemplateBlock

/**
 * Built-in helpers installed on each render, before user and runtime helpers.
 *
 * Upstream: `lib/handlebars/helpers/if.js`, `each.js`, `with.js`, `lookup.js`, `log.js`.
 */
internal fun installBuiltins(target: MutableMap<String, Helper>, env: Handlebars) {
    target["if"] = ifHelper()
    target["unless"] = unlessHelper(target)
    target["each"] = eachHelper()
    target["with"] = withHelper()
    target["log"] = logHelper(env)
    target["lookup"] = lookupHelper
}

internal val BUILTIN_HELPER_NAMES: Set<String> = setOf("each", "if", "unless", "with", "log", "lookup")

private fun ifHelper(): Helper = Helper { thisCtx, options ->
    if (options.params.size != 1) {
        throw HandlebarsException("#if requires exactly one argument")
    }
    val conditional = callLambda(options.params[0], thisCtx, options.data)
    val includeZero = options.hash["includeZero"]
    val positive = options.fn ?: NOOP
    val negative = options.inverse ?: NOOP
    if ((isJsFalsy(includeZero) && isJsFalsy(conditional)) || isEmpty(conditional)) {
        negative.apply(thisCtx, null)
    } else {
        positive.apply(thisCtx, null)
    }
}

private fun unlessHelper(helpers: Map<String, Helper>): Helper = Helper { thisCtx, options ->
    if (options.params.size != 1) {
        throw HandlebarsException("#unless requires exactly one argument")
    }
    val target = helpers["if"] ?: throw HandlebarsException("Missing helper: \"if\"")
    // QUIRK Q254 (fixed): upstream builds `{fn, inverse, hash}` only, so a custom `if`
    // does not see `data`, `name`, or `lookupProperty`.
    target.apply(
        thisCtx,
        HelperOptions(
            name = "if",
            params = options.params,
            hash = options.hash,
            data = options.data,
            fn = options.inverse,
            inverse = options.fn,
            types = options.types,
            hashTypes = options.hashTypes,
        ),
    )
}

private fun eachHelper(): Helper = Helper { thisCtx, options ->
    // QUIRK Q255 (fixed): upstream's `function (context, options)` binds the second
    // positional argument as `options`, so `{{#each a b}}` treats `b` as the options
    // object. The runtime options are used and the first argument is the iterator.
    if (options.params.isEmpty()) {
        throw HandlebarsException("Must pass iterator to #each")
    }
    val context = callLambda(options.params[0], thisCtx, options.data)
    val fn = options.fn ?: NOOP
    val inverse = options.inverse ?: NOOP
    val frame = if (options.data != null) DataFrame.create(options.data) else null
    val buf = StringBuilder()
    var count = 0
    when (context) {
        is List<*> -> {
            val last = context.lastIndex
            for (i in context.indices) {
                iterate(buf, fn, frame, i, i, i == last, context[i])
                count++
            }
        }
        is Map<*, *> -> {
            val entries = context.entries.toList()
            for (i in entries.indices) {
                val key = entries[i].key
                val field: Any? = if (key is String) key else jsPropertyName(key)
                iterate(buf, fn, frame, field, i, i == entries.lastIndex, entries[i].value)
                count++
            }
        }
    }
    if (count == 0) inverse.apply(thisCtx, null) else buf.toString()
}

private fun iterate(
    buf: StringBuilder,
    fn: TemplateBlock,
    frame: DataFrame?,
    field: Any?,
    index: Int,
    last: Boolean,
    value: Any?,
) {
    if (frame != null) {
        frame["key"] = field
        frame["index"] = index
        frame["first"] = index == 0
        frame["last"] = last
    }
    buf.append(fn.apply(value, BlockOptions(frame, listOf(value, field))))
}

private fun withHelper(): Helper = Helper { thisCtx, options ->
    if (options.params.size != 1) {
        throw HandlebarsException("#with requires exactly one argument")
    }
    val context = callLambda(options.params[0], thisCtx, options.data)
    if (!isEmpty(context)) {
        (options.fn ?: NOOP).apply(context, BlockOptions(options.data, listOf(context)))
    } else {
        (options.inverse ?: NOOP).apply(thisCtx, null)
    }
}

private val lookupHelper: Helper = Helper { _, options ->
    val obj = options.params.getOrNull(0)
    // QUIRK Q253 (fixed): `if (!obj) return obj` treats 0, false, and "" as missing.
    if (isNullish(obj)) return@Helper obj
    options.lookupProperty(obj, options.params.getOrNull(1))
}

private fun logHelper(env: Handlebars): Helper = Helper { _, options ->
    val hashLevel = options.hash["level"]
    val dataLevel = options.data?.read("level")
    val level: Any? = when {
        !isNullish(hashLevel) -> hashLevel
        !isNullish(dataLevel) -> dataLevel
        else -> 1
    }
    env.logger.log(level, options.params)
    Undefined
}

/** `fn.call(this)` for a helper parameter. Blank options, data preserved. Called once. */
private fun callLambda(value: Any?, thisCtx: Any?, data: DataFrame?): Any? {
    if (value !is Helper) return value
    return value.apply(
        thisCtx,
        HelperOptions(
            name = "",
            params = emptyList(),
            hash = emptyMap(),
            data = data,
            fn = null,
            inverse = null,
        ),
    )
}
