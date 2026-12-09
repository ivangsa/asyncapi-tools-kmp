package com.asyncapi.kmp.handlebars

import kotlin.jvm.JvmOverloads

/**
 * A helper or a callable context value. [context] is the JS `this` (the current template context).
 * Parameters, hash, and block programs live on [options].
 *
 * Upstream: helper functions invoked by `lib/handlebars/compiler/javascript-compiler.js`.
 */
public fun interface Helper {
    public fun apply(context: Any?, options: HelperOptions): Any?
}

/**
 * Arguments after the helper's `this`. Not a data class: values may be cyclic.
 *
 * [fn] and [inverse] are null for a plain mustache. When either block is present, both are
 * non-null (the missing side renders nothing). [types] and [hashTypes] are set only for
 * `stringParams`.
 */
public class HelperOptions(
    public val name: String,
    public val params: List<Any?>,
    public val hash: Map<String, Any?>,
    public val data: DataFrame?,
    public val fn: TemplateBlock?,
    public val inverse: TemplateBlock?,
    public val types: List<String>? = null,
    public val hashTypes: Map<String, String>? = null,
) {
    /**
     * Own-key read. Missing is undefined (empty output). Property names follow JS
     * (`null` → `"null"`, numbers via their JS string).
     *
     * Upstream: `lib/handlebars/runtime.js` `lookupProperty` (own keys only; no prototype walk).
     */
    public fun lookupProperty(base: Any?, property: Any?): Any? =
        com.asyncapi.kmp.handlebars.runtime.lookupProperty(base, property)

    public companion object {
        /**
         * True for the JS `undefined` a helper receives for a missing path or the `undefined` literal (distinct from
         * an explicit null). Lets helper libraries treat a missing value as absent.
         */
        @kotlin.jvm.JvmStatic
        public fun isUndefined(value: Any?): Boolean = value === com.asyncapi.kmp.handlebars.runtime.Undefined
    }
}

/** Passed to [TemplateBlock.apply] when a helper renders its body. */
public class BlockOptions @JvmOverloads constructor(
    public val data: DataFrame? = null,
    public val blockParams: List<Any?>? = null,
)

/** A block body or inverse. [options] overrides the data frame and block params captured at the call. */
public fun interface TemplateBlock {
    public fun apply(context: Any?, options: BlockOptions?): String
}

/**
 * A partial registered as a function. Return null to signal "no output" (a render error).
 *
 * Upstream: `lib/handlebars/runtime.js` `invokePartial` function partials.
 */
public fun interface Partial {
    public fun render(context: Any?): String?
}
