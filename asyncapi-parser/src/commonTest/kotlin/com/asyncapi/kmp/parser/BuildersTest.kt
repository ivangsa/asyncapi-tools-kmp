package com.asyncapi.kmp.parser

import com.asyncapi.kmp.parser.bundle.BundleOptions
import kotlin.test.Test
import kotlin.test.assertEquals

/** Java builders (M6.016): `builder().build()` equals the Kotlin defaults; `toBuilder()` round-trips. */
class BuildersTest {
    @Test
    fun `builder defaults equal constructor defaults`() {
        assertEquals(AsyncApiParserOptions(), AsyncApiParserOptions.builder().build())
        assertEquals(TraitRule(listOf("$"), "message"), TraitRule.builder(listOf("$"), "message").build())
        assertEquals(BundleOptions(), BundleOptions.builder().build())
    }

    @Test
    fun `toBuilder round-trips`() {
        val options = AsyncApiParserOptions(invalidTraitHandling = InvalidTraitHandling.COLLECT_AND_SKIP)
        assertEquals(options, options.toBuilder().build())
        val rule = TraitRule(listOf("$"), "message", mode = TraitMode.REJECT)
        assertEquals(rule, rule.toBuilder().build())
        val bundle = BundleOptions(xOrigin = true, baseDir = "dir")
        assertEquals(bundle, bundle.toBuilder().build())
    }
}
