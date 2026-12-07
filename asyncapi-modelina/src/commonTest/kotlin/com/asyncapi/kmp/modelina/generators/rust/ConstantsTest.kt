package com.asyncapi.kmp.modelina.generators.rust

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// Port of test/generators/rust/Constants.spec.ts.
class ConstantsTest {
    @Test
    fun `shoud return true if the word is a reserved keyword`() {
        val keywords = listOf(
            "as", "async", "await", "break", "const", "continue", "crate", "dyn", "else", "enum", "extern", "false",
            "fn", "for", "if", "impl", "in", "let", "loop", "match", "mod", "move", "mut", "pub", "ref", "return",
            "self", "Self", "static", "struct", "super", "trait", "true", "try", "type", "unsafe", "use", "where",
            "while", "union", "'static", "macro_rules", "abstract", "become", "box", "do", "final", "macro",
            "override", "priv", "typeof", "unsized", "yield",
        )
        for (keyword in keywords) assertTrue(isReservedRustKeyword(keyword), keyword)
    }

    @Test
    fun `should return false if the word is not a reserved keyword`() {
        assertFalse(isReservedRustKeyword("dinosaur"))
        assertFalse(isReservedRustKeyword("class"))
    }
}
