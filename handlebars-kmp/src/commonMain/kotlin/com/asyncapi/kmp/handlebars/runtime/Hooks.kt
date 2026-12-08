package com.asyncapi.kmp.handlebars.runtime

import com.asyncapi.kmp.handlebars.HandlebarsException
import com.asyncapi.kmp.handlebars.Helper
import com.asyncapi.kmp.handlebars.HelperOptions
import com.asyncapi.kmp.handlebars.TemplateBlock

/**
 * `helperMissing` / `blockHelperMissing`. Registered helpers replace these; the runtime
 * moves them to hooks unless `allowCallsToHelperMissing` is set.
 *
 * Upstream: `lib/handlebars/helpers/helper-missing.js`, `lib/handlebars/helpers/block-helper-missing.js`.
 */
internal val helperMissingHook: Helper = Helper { _, options ->
    if (options.params.isEmpty()) {
        Undefined
    } else {
        throw HandlebarsException("Missing helper: \"${options.name}\"")
    }
}

internal fun blockHelperMissingHook(helpers: Map<String, Helper>): Helper = Helper { thisCtx, options ->
    // QUIRK Q252 (fixed): a positional argument is not the options object. `fn` is only
    // the block passed by the runtime, so `{{blockHelperMissing "abc" .}}` does not call
    // a function stored on the context.
    val context = options.params.firstOrNull()
    val fn = options.fn ?: NOOP
    val inverse = options.inverse ?: NOOP
    when {
        context == true -> fn.apply(thisCtx, null)
        context == false || isNullish(context) -> inverse.apply(thisCtx, null)
        context is List<*> -> if (context.isNotEmpty()) {
            val each = helpers["each"] ?: throw HandlebarsException("Missing helper: \"each\"")
            each.apply(
                thisCtx,
                HelperOptions(
                    name = options.name,
                    params = listOf(context),
                    hash = options.hash,
                    data = options.data,
                    fn = options.fn,
                    inverse = options.inverse,
                    types = options.types,
                    hashTypes = options.hashTypes,
                ),
            )
        } else {
            inverse.apply(thisCtx, null)
        }
        else -> fn.apply(context, null)
    }
}

internal val NOOP: TemplateBlock = TemplateBlock { _, _ -> "" }
