package com.asyncapi.kmp.generator.loader

import kotlin.jvm.JvmField
import kotlin.jvm.JvmStatic

/**
 * Registry of built-in template sets (embedded resources, D36): name → files (path → text).
 * [DEFAULT] holds the sets shipped in `asyncapi-generator`: `markdown` (G.010, D39: port of markdown-template 2.0.0,
 * from `asyncapi-generator/template-sets/`), embedded at build time. `html` (G.011) lives in module
 * `asyncapi-generator-html`: `HtmlTemplateSet.register(DEFAULT)`. [RESERVED] names the built-in sets.
 */
public class BuiltInTemplateSets private constructor(private val sets: Map<String, Lazy<Map<String, ByteArray>>>) {
    /** Registered names, sorted. */
    public val names: List<String> get() = sets.keys.sorted()

    public fun contains(name: String): Boolean = name in sets

    /** Files of the set (path → bytes, sorted by path), `null` when not registered. */
    public fun files(name: String): Map<String, ByteArray>? = sets[name]?.value

    /** A copy with [name] registered ([files] are UTF-8 text). */
    public fun with(name: String, files: Map<String, String>): BuiltInTemplateSets =
        withLazy(name) { files }

    /** Like [with]; [files] runs on first use (large sets are not decoded at startup). */
    public fun withLazy(name: String, files: () -> Map<String, String>): BuiltInTemplateSets =
        BuiltInTemplateSets(sets + (name to lazy { files().entries.sortedBy { it.key }.associate { it.key to it.value.encodeToByteArray() } }))

    public companion object {
        /** Names reserved for built-in sets (G.010, G.011). */
        @JvmField
        public val RESERVED: List<String> = listOf("markdown", "html")

        /** The sets shipped in `asyncapi-generator` (`markdown`, G.010). `html`: `HtmlTemplateSet.register(DEFAULT)`. */
        @JvmField
        public val DEFAULT: BuiltInTemplateSets = BuiltInSetFiles.sets.entries
            .fold(BuiltInTemplateSets(emptyMap())) { r, (name, files) -> r.with(name, files) }

        /** A registry without sets. */
        @JvmStatic
        public fun empty(): BuiltInTemplateSets = BuiltInTemplateSets(emptyMap())
    }
}
