package com.asyncapi.kmp.handlebars.runtime

import com.asyncapi.kmp.handlebars.CompileOptions
import com.asyncapi.kmp.handlebars.Handlebars
import com.asyncapi.kmp.handlebars.HandlebarsLogger
import com.asyncapi.kmp.handlebars.Helper
import com.asyncapi.kmp.handlebars.Partial
import com.asyncapi.kmp.handlebars.RuntimeOptions
import kotlin.test.assertFails
import kotlin.test.assertTrue

internal fun render(
    template: String,
    context: Any? = emptyMap<String, Any?>(),
    helpers: Map<String, Helper> = emptyMap(),
    partials: Map<String, String> = emptyMap(),
    partialFns: Map<String, Partial> = emptyMap(),
    options: CompileOptions = CompileOptions(),
    runtime: RuntimeOptions = RuntimeOptions(),
    logger: HandlebarsLogger? = null,
): String {
    val env = Handlebars.create()
    if (logger != null) env.logger = logger
    env.registerHelpers(helpers)
    env.registerPartials(partials)
    for ((name, partial) in partialFns) env.registerPartial(name, partial)
    return env.compile(template, options).apply(context, runtime)
}

internal fun assertMessage(fragment: String, block: () -> Unit) {
    val error = assertFails(block)
    assertTrue(error.message?.contains(fragment) == true, "message '${error.message}' lacks '$fragment'")
}
