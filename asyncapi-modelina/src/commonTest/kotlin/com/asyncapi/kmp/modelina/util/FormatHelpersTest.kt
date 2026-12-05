package com.asyncapi.kmp.modelina.util

import kotlin.test.Test
import kotlin.test.assertEquals

/** Port of `test/helpers/FormatHelpers.spec.ts`. */
class FormatHelpersTest {
    // describe('lowerFirst')
    @Test
    fun `should convert first char to lowercase`() {
        val returnedText = FormatHelpers.lowerFirst("Test")
        assertEquals("test", returnedText)
    }

    // describe('breakLines')
    @Test
    fun `should break single text`() {
        val breakedTexts = FormatHelpers.breakLines("text1\ntext2\ntext3")
        assertEquals(3, breakedTexts.size)
        assertEquals(listOf("text1", "text2", "text3"), breakedTexts)
    }

    @Test
    fun `should support multiple lines`() {
        val breakedTexts = FormatHelpers.breakLines(listOf("text1", "text2", "text3"))
        assertEquals(3, breakedTexts.size)
        assertEquals(listOf("text1", "text2", "text3"), breakedTexts)
    }

    // describe('indent')
    @Test
    fun `should make default indentation (with spaces)`() {
        val content = FormatHelpers.indent("Test", 2)
        assertEquals("  Test", content)
    }

    @Test
    fun `should make default indentation`() {
        val content = FormatHelpers.indent()
        assertEquals(" ", content)
    }

    @Test
    fun `should make indentation with no spaces`() {
        val content = FormatHelpers.indent("Test", -1, IndentationTypes.SPACES)
        assertEquals("Test", content)
    }

    @Test
    fun `should make indentation with spaces`() {
        val content = FormatHelpers.indent("Test", 4, IndentationTypes.SPACES)
        assertEquals("    Test", content)
    }

    @Test
    fun `should make indentation with tabs`() {
        val content = FormatHelpers.indent("Test", 2, IndentationTypes.TABS)
        assertEquals("\t\tTest", content)
    }

    @Test
    fun `should be able to make nest indentation`() {
        var content = FormatHelpers.indent("Test", 4, IndentationTypes.SPACES)
        content = FormatHelpers.indent(content, 2, IndentationTypes.TABS)
        assertEquals("\t\t    Test", content)
    }

    // describe('replaceSpecialCharacters')
    @Test
    fun `should replace any special character`() {
        val content = FormatHelpers.replaceSpecialCharacters(" !\"#$%")
        assertEquals("spaceexclamationquotationhashdollarpercent", content)
    }

    @Test
    fun `should surround replaced parts with separators from each other`() {
        val content = FormatHelpers.replaceSpecialCharacters("&'()*+", ReplaceSpecialCharactersOptions(separator = "_"))
        assertEquals("ampersand_apostrophe_roundleft_roundright_asterisk_plus", content)
    }

    @Test
    fun `should surround replaced parts with separators from text`() {
        val content = FormatHelpers.replaceSpecialCharacters(",-.test/:;", ReplaceSpecialCharactersOptions(separator = "_"))
        assertEquals("comma_minus_dot_test_slash_colon_semicolon", content)
    }

    @Test
    fun `should surround replaced parts with separators from text at the beginning`() {
        val content = FormatHelpers.replaceSpecialCharacters("test<=>?@[", ReplaceSpecialCharactersOptions(separator = "_"))
        assertEquals("test_less_equal_greater_question_at_squareleft", content)
    }

    @Test
    fun `should surround replaced parts with separators from text at the end`() {
        val content = FormatHelpers.replaceSpecialCharacters("\\]^_`test", ReplaceSpecialCharactersOptions(separator = "_"))
        assertEquals("backslash_squareright_circumflex_underscore_graveaccent_test", content)
    }

    @Test
    fun `should exclude one special characters if defined`() {
        val content = FormatHelpers.replaceSpecialCharacters(
            "{|}~_",
            ReplaceSpecialCharactersOptions(separator = " ", exclude = listOf("_")),
        )
        assertEquals("curlyleft vertical curlyright tilde _", content)
    }

    @Test
    fun `should exclude many special characters if defined`() {
        val content = FormatHelpers.replaceSpecialCharacters(
            "{?_",
            ReplaceSpecialCharactersOptions(separator = " ", exclude = listOf("_", "?", "{")),
        )
        assertEquals("{?_", content)
    }

    // QUIRK Q2 (fixed): upstream appends a trailing separator after astral chars ("😀_space_").
    @Test
    fun `should not append separator after last replacement with astral chars`() {
        val content = FormatHelpers.replaceSpecialCharacters("😀 ", ReplaceSpecialCharactersOptions(separator = "_"))
        assertEquals("😀_space", content)
    }

    // QUIRK Q3 (fixed): upstream drops leading blank lines ("\n\nfoo" -> "  foo").
    @Test
    fun `should keep leading blank lines when indenting`() {
        assertEquals("\n\n  foo\n\n  bar", FormatHelpers.indent("\n\nfoo\n\nbar", 2))
        assertEquals("\n  foo", FormatHelpers.indent("\nfoo", 2))
    }
}
