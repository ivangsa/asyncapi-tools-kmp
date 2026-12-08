package com.asyncapi.kmp.handlebars

/**
 * Spec-suite entry point. Delegates to [Handlebars].
 *
 * Upstream: handlebars.js `lib/handlebars/{compiler/compiler,runtime}.js`
 */
internal class HandlebarsEngine {
    /**
     * Compiles [template] and renders it with [context] (plain Kotlin `Map`/`List`/primitives).
     * Helper values are [Helper] instances. [compileOptions]/[runtimeOptions] use handlebars.js
     * option names (`compat`, `strict`, `knownHelpers`, `data`, ...).
     */
    fun render(
        template: String,
        context: Any?,
        helpers: Map<String, Any?> = emptyMap(),
        partials: Map<String, String> = emptyMap(),
        compileOptions: Map<String, Any?> = emptyMap(),
        runtimeOptions: Map<String, Any?> = emptyMap(),
    ): String {
        val env = Handlebars.create()
        for ((name, helper) in helpers) {
            if (helper !is Helper) throw HandlebarsException("Helper \"$name\" is not a Helper")
            env.registerHelper(name, helper)
        }
        env.registerPartials(partials)
        val runtimeHelpers = runtimeMap(runtimeOptions["helpers"])
        val runtimePartials = stringMap(runtimeOptions["partials"])
        val data = when (val raw = runtimeOptions["data"]) {
            null -> null
            is DataFrame -> raw
            is Map<*, *> -> frameFrom(raw)
            else -> null
        }
        val compiled = env.compile(template, compileFrom(compileOptions))
        return compiled.apply(
            context,
            RuntimeOptions(
                data = data,
                helpers = runtimeHelpers,
                partials = runtimePartials,
                allowCallsToHelperMissing = runtimeOptions["allowCallsToHelperMissing"] == true,
            ),
        )
    }
}

private fun compileFrom(raw: Map<String, Any?>): CompileOptions = CompileOptions(
    data = raw["data"] as? Boolean ?: true,
    strict = raw["strict"] == true,
    assumeObjects = raw["assumeObjects"] == true,
    compat = raw["compat"] == true,
    knownHelpers = boolMap(raw["knownHelpers"]),
    knownHelpersOnly = raw["knownHelpersOnly"] == true,
    noEscape = raw["noEscape"] == true,
    preventIndent = raw["preventIndent"] == true,
    explicitPartialContext = raw["explicitPartialContext"] == true,
    ignoreStandalone = raw["ignoreStandalone"] == true,
    stringParams = raw["stringParams"] == true,
    srcName = raw["srcName"] as? String,
)

@Suppress("UNCHECKED_CAST")
private fun boolMap(value: Any?): Map<String, Boolean> {
    val map = value as? Map<*, *> ?: return emptyMap()
    val out = LinkedHashMap<String, Boolean>()
    for ((key, on) in map) if (key is String && on is Boolean) out[key] = on
    return out
}

@Suppress("UNCHECKED_CAST")
private fun runtimeMap(value: Any?): Map<String, Helper> {
    val map = value as? Map<*, *> ?: return emptyMap()
    val out = LinkedHashMap<String, Helper>()
    for ((key, helper) in map) {
        if (key is String && helper is Helper) out[key] = helper
    }
    return out
}

@Suppress("UNCHECKED_CAST")
private fun stringMap(value: Any?): Map<String, String> {
    val map = value as? Map<*, *> ?: return emptyMap()
    val out = LinkedHashMap<String, String>()
    for ((key, text) in map) if (key is String && text is String) out[key] = text
    return out
}

@Suppress("UNCHECKED_CAST")
private fun frameFrom(raw: Map<*, *>): DataFrame {
    val frame = DataFrame.create(null)
    for ((key, value) in raw) if (key is String) frame[key] = value
    return frame
}
