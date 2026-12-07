package com.asyncapi.kmp.modelina.util

import com.asyncapi.kmp.modelina.jscompat.CaseOptions
import com.asyncapi.kmp.modelina.jscompat.CaseTransform
import com.asyncapi.kmp.modelina.jscompat.JsCircularStructureException
import com.asyncapi.kmp.modelina.jscompat.camelCase
import com.asyncapi.kmp.modelina.jscompat.constantCase
import com.asyncapi.kmp.modelina.jscompat.jsCodePoints
import com.asyncapi.kmp.modelina.jscompat.jsSplit
import com.asyncapi.kmp.modelina.jscompat.jsToString
import com.asyncapi.kmp.modelina.jscompat.jsonStringify
import com.asyncapi.kmp.modelina.jscompat.paramCase
import com.asyncapi.kmp.modelina.jscompat.pascalCase
import com.asyncapi.kmp.modelina.jscompat.pascalCaseTransformMerge
import com.asyncapi.kmp.modelina.jscompat.snakeCase as changeCaseSnakeCase
import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic

public enum class IndentationTypes(public val value: String) {
    TABS("tabs"),
    SPACES("spaces"),
}

private val specialCharacterReplacements: Map<String, String> = linkedMapOf(
    " " to "space",
    "!" to "exclamation",
    "\"" to "quotation",
    "#" to "hash",
    "$" to "dollar",
    "%" to "percent",
    "&" to "ampersand",
    "'" to "apostrophe",
    "(" to "roundleft",
    ")" to "roundright",
    "*" to "asterisk",
    "+" to "plus",
    "," to "comma",
    "-" to "minus",
    "." to "dot",
    "/" to "slash",
    ":" to "colon",
    ";" to "semicolon",
    "<" to "less",
    "=" to "equal",
    ">" to "greater",
    "?" to "question",
    "@" to "at",
    "[" to "squareleft",
    "\\" to "backslash",
    "]" to "squareright",
    "^" to "circumflex",
    "_" to "underscore",
    "`" to "graveaccent",
    "{" to "curlyleft",
    "|" to "vertical",
    "}" to "curlyright",
    "~" to "tilde",
)

/** Upstream `ReplaceSpecialCharactersOptions` (not exported upstream; public here because the method is). */
public data class ReplaceSpecialCharactersOptions @JvmOverloads constructor(
    val separator: String? = null,
    val exclude: List<String>? = null,
) {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: ReplaceSpecialCharactersOptions) {
        public fun separator(separator: String?): Builder = apply { built = built.copy(separator = separator) }
        public fun exclude(exclude: List<String>?): Builder = apply { built = built.copy(exclude = exclude) }
        public fun build(): ReplaceSpecialCharactersOptions = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(ReplaceSpecialCharactersOptions())
    }
}

private val CAMEL_SPLIT = Regex("([0-9]_)")
private val CAMEL_PART = Regex("[0-9]_")

// JS `\W` without `u` flag is ASCII-only: spelled out so JVM and JS agree.
private val NON_WORD = Regex("[^A-Za-z0-9_]+")
private val SNAKE_SPLIT = Regex(" |\\B(?=[A-Z])")

public object FormatHelpers {
    /** Upper first char in given string value. */
    @JvmStatic
    public fun upperFirst(value: String): String = jsCharAt0(value).uppercase() + jsSlice1(value)

    /** Lower first char in given string value. */
    @JvmStatic
    public fun lowerFirst(value: String): String = jsCharAt0(value).lowercase() + jsSlice1(value)

    /** Transform into a string with the separator denoted by the next word capitalized. */
    @JvmStatic
    public fun toCamelCase(renderName: String): String {
        val splt = jsSplit(renderName, CAMEL_SPLIT)
        if (splt.size > 1) {
            return splt.joinToString("") { part ->
                // captures of ([0-9]_) are always defined
                val p = part!!
                if (CAMEL_PART.containsMatchIn(p)) p else camelCase(p)
            }
        }
        return camelCase(renderName)
    }

    /** Transform into a string of capitalized words without separators. */
    @JvmStatic
    public fun toPascalCase(value: String): String = pascalCase(value)

    /** Transform into a string of capitalized words without separators merging numbers. */
    @JvmStatic
    public fun toPascalCaseMergingNumbers(value: String): String =
        pascalCase(value, CaseOptions(transform = CaseTransform { s, _ -> pascalCaseTransformMerge(s) }))

    /** Transform into a lower cased string with dashes between words. */
    @JvmStatic
    public fun toParamCase(value: String): String = paramCase(value)

    /** Transform into upper case string with an underscore between words. */
    @JvmStatic
    public fun toConstantCase(value: String): String = constantCase(value)

    /** Transform into lower case string with an underscore between words. */
    @JvmStatic
    public fun toSnakeCase(value: String): String = changeCaseSnakeCase(value)

    /** Replace special characters (Not 0-9,a-z,A-Z) with character names. */
    @JvmStatic
    @JvmOverloads
    public fun replaceSpecialCharacters(
        string: String,
        options: ReplaceSpecialCharactersOptions? = null,
    ): String {
        val separator = options?.separator ?: ""
        val sb = StringBuilder()
        // QUIRK Q2 (fixed): upstream compares code-point index with UTF-16 `string.length` ⇒ trailing separator after astral chars.
        val codePoints = jsCodePoints(string)
        codePoints.forEachIndexed { i, c ->
            if (options?.exclude?.contains(c) == true) {
                sb.append(c)
                return@forEachIndexed
            }
            val replacement = specialCharacterReplacements[c]
            if (replacement == null) {
                sb.append(c)
                return@forEachIndexed
            }
            val sum = sb.toString()
            sb.append(if (sum.endsWith(separator) || sum.isEmpty()) "" else separator)
                .append(replacement)
                .append(if (i == codePoints.size - 1) "" else separator)
        }
        return sb.toString()
    }

    /** Ensures breaking text into new lines according to newline char (`\n`) in text. */
    @JvmStatic
    public fun breakLines(lines: String): List<String> = breakLines(listOf(lines))

    /** Ensures breaking text into new lines according to newline char (`\n`) in text. */
    @JvmStatic
    public fun breakLines(lines: List<String>): List<String> = lines.flatMap { it.split("\n") }

    /** Ensures indentations are prepended to content. */
    @JvmStatic
    @JvmOverloads
    public fun indent(
        content: String = "",
        size: Int = 1,
        type: IndentationTypes = IndentationTypes.SPACES,
    ): String {
        if (size < 1) {
            return content
        }

        // if the content includes new lines ensure that they have the added indentation as well.
        if (content.contains("\n")) {
            val newLineArray = content.split("\n")
            // QUIRK Q3 (fixed): upstream checks `accumulator === ''` ⇒ leading blank lines dropped.
            return newLineArray.foldIndexed("") { index, accumulator, value ->
                // NOTE: Kotlin trim() vs JS trim() whitespace sets differ (U+001C..U+001F, U+FEFF); D15.
                val newValue = if (value.trim() == "") value else "${getIndentation(size, type)}$value"
                if (index == 0) newValue else "$accumulator\n$newValue"
            }
        }
        return "${getIndentation(size, type)}$content"
    }

    /** Get the indentation string based on how many and which type of indentation are requested. */
    private fun getIndentation(size: Int = 0, type: IndentationTypes = IndentationTypes.SPACES): String {
        val whitespaceChar = if (type == IndentationTypes.SPACES) " " else "\t"
        return whitespaceChar.repeat(size)
    }

    /**
     * Render given JSON Schema example to string.
     * Non-list input renders "" (`Array.isArray` check).
     */
    @JvmStatic
    public fun renderJSONExamples(examples: Any?): String {
        var renderedExamples = ""
        if (examples is List<*>) {
            for (example in examples) {
                if (renderedExamples != "") {
                    renderedExamples += ", "
                }
                // typeof null === 'object'
                if (example == null || example is Map<*, *> || example is List<*>) {
                    renderedExamples += try {
                        jsonStringify(example)
                    } catch (ignore: JsCircularStructureException) {
                        jsToString(example)
                    }
                } else {
                    renderedExamples += jsToString(example)
                }
            }
        }
        return renderedExamples
    }

    @JvmStatic
    public fun snakeCase(renderName: String): String =
        jsSplit(NON_WORD.replace(renderName, " "), SNAKE_SPLIT)
            .joinToString("_") { word -> word!!.lowercase() }
}

/** JS `str.charAt(0)`. */
private fun jsCharAt0(s: String): String = if (s.isEmpty()) "" else s.substring(0, 1)

/** JS `str.slice(1)`. */
private fun jsSlice1(s: String): String = if (s.length <= 1) "" else s.substring(1)
