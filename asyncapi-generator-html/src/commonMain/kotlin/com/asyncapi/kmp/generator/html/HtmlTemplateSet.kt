package com.asyncapi.kmp.generator.html

import com.asyncapi.kmp.generator.HelperLibrary
import com.asyncapi.kmp.generator.loader.BuiltInTemplateSets
import kotlin.jvm.JvmField
import kotlin.jvm.JvmStatic

/**
 * Built-in `html` template set (G.011, D39): HTML shell + embedded document + vendored `@asyncapi/react-component`
 * standalone bundle (~3 MB, hence its own module). Use both parts:
 *
 * ```kotlin
 * val loader = TemplateSetLoader(builtIns = HtmlTemplateSet.register(BuiltInTemplateSets.DEFAULT))
 * val generator = TemplateGenerator(listOf(HtmlTemplateSet.HELPERS))
 * ```
 */
public object HtmlTemplateSet {
    /** Built-in set name. */
    public const val NAME: String = "html"

    /** The set's embed helpers (`includeFile`, `inlineScript`, `inlineStyle`, `documentJson`, ...). */
    @JvmField
    public val HELPERS: HelperLibrary = EmbedHelpers

    /** Names [HELPERS] installs: this module's part of [com.asyncapi.kmp.generator.TemplateGenerator.builtInHelperNames]. */
    @JvmField
    public val HELPER_NAMES: Set<String> = EmbedHelpers.NAMES

    /** [builtIns] plus the `html` set (files decoded on first use). */
    @JvmStatic
    public fun register(builtIns: BuiltInTemplateSets): BuiltInTemplateSets = builtIns.withLazy(NAME) { BuiltInHtmlSet.files() }
}
