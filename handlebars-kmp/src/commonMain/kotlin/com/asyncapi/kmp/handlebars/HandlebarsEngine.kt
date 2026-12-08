package com.asyncapi.kmp.handlebars

/**
 * Engine entry point (stub until H.003). The spec-suite runners (H.001) are written against this contract.
 *
 * Upstream: handlebars.js `lib/handlebars/{compiler/compiler,runtime}.js`
 */
internal class HandlebarsEngine {
    /**
     * Compiles [template] and renders it with [context] (plain Kotlin `Map`/`List`/primitives).
     * [helpers] and [partials] are the runtime registrations; [compileOptions]/[runtimeOptions] mirror handlebars.js
     * option names (`compat`, `strict`, `knownHelpers`, `data`, ...). Helper value types are fixed by H.004.
     * Throws on compile or render errors.
     */
    fun render(
        template: String,
        context: Any?,
        helpers: Map<String, Any?> = emptyMap(),
        partials: Map<String, String> = emptyMap(),
        compileOptions: Map<String, Any?> = emptyMap(),
        runtimeOptions: Map<String, Any?> = emptyMap(),
    ): String = TODO("H.003: engine")
}
