package com.asyncapi.kmp.generator.markdown

/**
 * Text primitives of the markdown set, as `@asyncapi/generator-react-sdk` renders them: `<Text>` = content +
 * `newLines` line breaks, then `indent` spaces on every non-blank line.
 *
 * Upstream: markdown-template 2.0.0 `components/common.js`, `helpers/format.js`; generator-react-sdk 1.2.0
 * `components/Text.js`, `utils/withIndendation.js`.
 */
internal object Md {
    /** `<Text indent newLines>`. */
    fun text(content: String, newLines: Int = 1, indent: Int = 0): String = indent(content + "\n".repeat(newLines), indent)

    /** `withIndendation`: [size] spaces before every line that is not blank. */
    fun indent(content: String, size: Int): String {
        if (size < 1) return content
        val pad = " ".repeat(size)
        if ('\n' !in content) return pad + content
        return content.split('\n').joinToString("\n") { if (it.trim().isEmpty()) it else pad + it }
    }

    fun header(type: Int, content: String): String = text("#".repeat(type) + " " + content, newLines = 2)

    fun listItem(content: String): String = text("* $content")

    fun link(href: String, content: String): String = "[$content]($href)"

    fun tableHead(headers: List<String>): String =
        text("| ${headers.joinToString(" | ")} |") + text("|" + "---|".repeat(headers.size))

    fun tableRow(cells: List<String>): String = text("| ${cells.joinToString(" | ") { escapePipes(it) }} |")

    fun table(headers: List<String>, rows: List<List<String>>): String = tableHead(headers) + rows.joinToString("") { tableRow(it) }

    fun codeBlock(content: String, language: String = "json"): String = text("```$language\n$content\n```")

    fun blockQuote(content: String): String = text("> $content", newLines = 2)

    /** `FormatHelpers.escapePipes`. */
    fun escapePipes(text: String): String = text.replace("|", "\\|")

    /** `FormatHelpers.inlineCode`: empty for null, objects and `""`. */
    fun inlineCode(value: Any?): String = when (value) {
        null, is Map<*, *>, is List<*> -> ""
        is String -> if (value.isEmpty()) "" else "`$value`"
        else -> if (value === com.asyncapi.kmp.generator.sampler.Undefined) "" else "`${JsText.string(value)}`"
    }

    private val MARKDOWN_LINK = Regex("^\\[[^\\]]+\\]\\(")
    private val LINK_TITLE = Regex("^\\[([^\\]]+)\\]")
    private val TAB = Regex("\\t")
    private val HTML_TAG = Regex("</?[^>]{1,100}>")
    private val SPECIAL_ASCII = Regex("[|$&`~=\\\\/@+*!?({\\[\\]})<>.,;:'\"^]")
    private val SPECIAL_CJK = Regex("[。？！，、；：【】（）〔〕［］﹃﹄“ ”‘’﹁﹂—…－～《》〈〉「」]")

    /** `FormatHelpers.slugify`: anchor of a heading. */
    fun slugify(value: String): String {
        var str = value
        if (MARKDOWN_LINK.containsMatchIn(str)) LINK_TITLE.find(str)?.let { str = it.groupValues[1] }
        str = str.lowercase()
        str = str.split(" ").joinToString("-")
        str = str.split(TAB).joinToString("--")
        str = str.split(HTML_TAG).joinToString("")
        str = str.split(SPECIAL_ASCII).joinToString("")
        str = str.split(SPECIAL_CJK).joinToString("")
        return str
    }
}
