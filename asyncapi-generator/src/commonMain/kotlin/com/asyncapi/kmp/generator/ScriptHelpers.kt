package com.asyncapi.kmp.generator

import com.asyncapi.kmp.generator.loader.HelperScript
import com.asyncapi.kmp.generator.loader.TemplateSetLoader
import com.asyncapi.kmp.handlebars.Handlebars
import com.asyncapi.kmp.handlebars.HandlebarsException
import com.asyncapi.kmp.handlebars.Helper
import com.asyncapi.kmp.handlebars.HelperOptions
import com.asyncapi.kmp.handlebars.SafeString
import com.asyncapi.kmp.parser.AsyncApiDiagnostic
import com.asyncapi.kmp.parser.AsyncApiDiagnosticSeverity
import io.zenwave360.js.JsEngine
import io.zenwave360.js.JsException

/**
 * Script helpers of a set (D38, G.012): its `helpers/` scripts (`.js`) evaluated once, in path order, in one sandboxed
 * [JsEngine] (no `require`, I/O, timers or `console`); every top-level `function` not starting with `_` becomes a
 * Handlebars helper of the same name. Contract: `porting/rules/generator.md` (shared with ZenWave SDK).
 *
 * Call: `name(...params, options)` with `options` = `{hash, data: {root}, name}`; maps and lists are the engine's
 * live read-only views (lazy, identity-based: cyclic documents are never copied or walked). Result:
 * [JsEngine.callHelper] (string as is, boolean/number as values, `undefined`/`null` → empty, other values → JS
 * `String()`); Handlebars escapes strings in `{{ }}`. Block use (`{{#name}}`) is an error (v1).
 *
 * Every `eval` and each call runs under [MAX_STEPS] and [TIMEOUT_MILLIS].
 *
 * Upstream: none (ZenWave SDK `{{{{js}}}}` blocks: same contract).
 */
internal object ScriptHelpers {
    /** Loop iterations + function calls per script evaluation or helper call. */
    const val MAX_STEPS: Long = 10_000_000L

    /** Wall clock per script evaluation or helper call. */
    const val TIMEOUT_MILLIS: Long = 10_000L

    /** Core Handlebars helpers and hooks: a script may not replace them either. */
    val HANDLEBARS_CORE: Set<String> = setOf("each", "if", "unless", "with", "log", "lookup", "helperMissing", "blockHelperMissing")

    /**
     * Evaluates [scripts] and registers their helpers on [handlebars]. Untrusted scripts, script errors and names in
     * [reserved] are [diagnostics]; nothing is registered then. Returns `false` on any error.
     */
    fun register(
        handlebars: Handlebars,
        scripts: List<HelperScript>,
        reserved: Set<String>,
        diagnostics: MutableList<AsyncApiDiagnostic>,
        maxSteps: Long = MAX_STEPS,
        timeoutMillis: Long = TIMEOUT_MILLIS,
    ): Boolean {
        if (scripts.isEmpty()) return true
        val untrusted = scripts.filter { !it.trusted }
        if (untrusted.isNotEmpty()) {
            diagnostics += error(
                TemplateSetLoader.SCRIPTS_UNTRUSTED,
                "the template set is remote and has helper scripts (${untrusted.joinToString { it.path }}): " +
                    "they run only with --trust-template-scripts (D38)",
            )
            return false
        }
        warmUp
        val engine = JsEngine()
        engine.maxSteps = maxSteps
        engine.timeoutMillis = timeoutMillis
        val origin = LinkedHashMap<String, String>()
        var ok = true
        for (script in scripts) {
            try {
                engine.eval(script.source, script.path)
            } catch (e: JsException) {
                diagnostics += error(TemplateGenerator.SCRIPT_FAILED, "${script.path}: ${e.message ?: e}", source = script.path)
                ok = false
                continue
            }
            for (name in engine.functionNames()) if (name !in origin) origin[name] = script.path
        }
        if (!ok) return false
        val helpers = engine.functionNames().filter { !it.startsWith("_") }
        for (name in helpers) {
            if (name in reserved) {
                val source = origin[name]
                diagnostics += error(
                    TemplateGenerator.SCRIPT_HELPER_CLASH,
                    "$source: helper '$name' clashes with a built-in helper; rename it (or prefix it with '_' to keep it private)",
                    source = source,
                )
                ok = false
            }
        }
        if (!ok) return false
        for (name in helpers) handlebars.registerHelper(name, scriptHelper(engine, name))
        return true
    }

    private fun scriptHelper(engine: JsEngine, name: String) = Helper { _, options ->
        if (options.fn != null) {
            throw HandlebarsException("script helper '$name' cannot be used as a block helper (inline helpers only)")
        }
        val hash = LinkedHashMap<String, Any?>()
        for ((key, value) in options.hash) hash[key] = hostValue(value)
        val jsOptions = linkedMapOf<String, Any?>(
            "hash" to hash,
            "data" to linkedMapOf("root" to options.data?.get("root")),
            "name" to name,
        )
        val args = arrayOfNulls<Any?>(options.params.size + 1)
        options.params.forEachIndexed { i, value -> args[i] = hostValue(value) }
        args[options.params.size] = jsOptions
        val result = engine.callHelper(name, *args)
        // Handlebars prints a Double with Kotlin toString: on the JVM `1.0E21` / `1.0E-4` instead of JS `1e+21` /
        // `0.0001`. Only those (exponent form) become JS `String()`; other numbers stay numbers.
        if (result is Double && 'E' in result.toString()) engine.call("String", result) else result
    }

    /**
     * Engine gap (js-interpreter-kmp 0.1.0-SNAPSHOT): the engine's JS error class is initialized on first use; when
     * that first use is a stack overflow, its initializer fails and every later JS error in the JVM is a
     * `NoClassDefFoundError`. A caught `TypeError` on a shallow stack initializes it first.
     */
    private val warmUp: Unit by lazy {
        JsEngine().eval("try { null.x; } catch (e) {}", "warm-up")
        Unit
    }

    /** Handlebars' `undefined` → `null`; a [SafeString] → its text; anything else as is (maps/lists become views). */
    private fun hostValue(value: Any?): Any? = when {
        HelperOptions.isUndefined(value) -> null
        value is SafeString -> value.string
        else -> value
    }

    private fun error(code: String, message: String, source: String? = null) =
        AsyncApiDiagnostic(code, AsyncApiDiagnosticSeverity.ERROR, message, source = source)
}
