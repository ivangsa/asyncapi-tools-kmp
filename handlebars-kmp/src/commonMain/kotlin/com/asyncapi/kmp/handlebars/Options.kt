package com.asyncapi.kmp.handlebars

import kotlin.jvm.JvmOverloads

/**
 * Compile-time flags. Defaults match handlebars.js (`data` on, everything else off).
 *
 * Upstream: `lib/handlebars/compiler/compiler.js` `compile` options.
 */
public class CompileOptions @JvmOverloads constructor(
    public val data: Boolean = true,
    public val strict: Boolean = false,
    public val assumeObjects: Boolean = false,
    public val compat: Boolean = false,
    public val knownHelpers: Map<String, Boolean> = emptyMap(),
    public val knownHelpersOnly: Boolean = false,
    public val noEscape: Boolean = false,
    public val preventIndent: Boolean = false,
    public val explicitPartialContext: Boolean = false,
    public val ignoreStandalone: Boolean = false,
    public val stringParams: Boolean = false,
    public val srcName: String? = null,
)

/**
 * Per-render options. Not a data class: [data] can form a parent cycle.
 *
 * Upstream: `lib/handlebars/runtime.js` template `options`.
 */
public class RuntimeOptions @JvmOverloads constructor(
    public val data: DataFrame? = null,
    public val helpers: Map<String, Helper> = emptyMap(),
    public val partials: Map<String, Any?> = emptyMap(),
    public val allowCallsToHelperMissing: Boolean = false,
)
