package com.asyncapi.kmp.generator.loader

import kotlin.jvm.JvmField
import kotlin.jvm.JvmStatic

/**
 * Registry of built-in template sets (embedded resources, D36): name → files (path → text).
 * Names [RESERVED] are for G.010 (`markdown`) and G.011 (`html`); the registry has no sets until they land.
 */
public class BuiltInTemplateSets private constructor(private val sets: Map<String, Map<String, ByteArray>>) {
    /** Registered names, sorted. */
    public val names: List<String> get() = sets.keys.sorted()

    public fun contains(name: String): Boolean = name in sets

    /** Files of the set (path → bytes, sorted by path), `null` when not registered. */
    public fun files(name: String): Map<String, ByteArray>? = sets[name]

    /** A copy with [name] registered ([files] are UTF-8 text). */
    public fun with(name: String, files: Map<String, String>): BuiltInTemplateSets =
        BuiltInTemplateSets(sets + (name to files.entries.sortedBy { it.key }.associate { it.key to it.value.encodeToByteArray() }))

    public companion object {
        /** Names reserved for built-in sets (G.010, G.011). */
        @JvmField
        public val RESERVED: List<String> = listOf("markdown", "html")

        /** The default registry: empty until G.010/G.011. */
        @JvmField
        public val DEFAULT: BuiltInTemplateSets = BuiltInTemplateSets(emptyMap())

        @JvmStatic
        public fun empty(): BuiltInTemplateSets = DEFAULT
    }
}
