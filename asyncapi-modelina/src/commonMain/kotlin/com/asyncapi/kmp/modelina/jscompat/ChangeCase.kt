package com.asyncapi.kmp.modelina.jscompat

/*
 * Literal port of the `change-case` 4.1.2 family as resolved by Modelina's package-lock:
 * no-case 3.0.4, camel-case 4.1.2, pascal-case 3.1.2, param-case 3.0.4, constant-case 3.0.4,
 * snake-case 3.0.4, dot-case 3.0.4, upper-case 2.0.2, lower-case 2.0.2 (D15).
 *
 * JS details kept on purpose:
 * - `/[^A-Z0-9]+/gi` (no `u` flag) is ASCII-only case-insensitive: written as `[^A-Za-z0-9]+`
 *   because Kotlin/JVM IGNORE_CASE implies UNICODE_CASE (would treat e.g. U+212A KELVIN as a letter).
 * - Replacements use lambdas, not "$1" replacement strings, to avoid platform syntax differences.
 * - `charAt`/`substr` are UTF-16 based, as are Kotlin strings.
 */

/** Signature of change-case `transform` option: (word, index) -> String. */
internal fun interface CaseTransform {
    fun transform(input: String, index: Int): String
}

internal data class CaseOptions(
    val splitRegexp: List<Regex>? = null,
    val stripRegexp: Regex? = null,
    val delimiter: String? = null,
    val transform: CaseTransform? = null,
)

private val DEFAULT_SPLIT_REGEXP = listOf(Regex("([a-z0-9])([A-Z])"), Regex("([A-Z])([A-Z][a-z])"))
private val DEFAULT_STRIP_REGEXP = Regex("[^A-Za-z0-9]+")
private const val NUL = '\u0000'

private fun splitReplace(input: String, res: List<Regex>): String =
    res.fold(input) { acc, re -> re.replace(acc) { m -> m.groupValues[1] + NUL + m.groupValues[2] } }

/** no-case `noCase`. */
internal fun noCase(input: String, options: CaseOptions = CaseOptions()): String {
    val splitRegexp = options.splitRegexp ?: DEFAULT_SPLIT_REGEXP
    val stripRegexp = options.stripRegexp ?: DEFAULT_STRIP_REGEXP
    val transform = options.transform ?: CaseTransform { s, _ -> lowerCase(s) }
    val delimiter = options.delimiter ?: " "
    val result = stripRegexp.replace(splitReplace(input, splitRegexp), NUL.toString())
    var start = 0
    var end = result.length
    while (start < result.length && result[start] == NUL) start++
    while (end > 0 && end - 1 >= start && result[end - 1] == NUL) end--
    // JS: result.slice(start, end) -> "" when start >= end
    val sliced = if (start < end) result.substring(start, end) else ""
    return sliced.split(NUL).mapIndexed { i, w -> transform.transform(w, i) }.joinToString(delimiter)
}

/** lower-case `lowerCase`: JS `toLowerCase()` (locale-independent). */
internal fun lowerCase(str: String): String = str.lowercase()

/** upper-case `upperCase`: JS `toUpperCase()` (locale-independent). */
internal fun upperCase(str: String): String = str.uppercase()

/** JS `str.charAt(0)`. */
private fun charAt0(s: String): String = if (s.isEmpty()) "" else s.substring(0, 1)

/** JS `str.substr(1)` / `str.slice(1)`. */
private fun from1(s: String): String = if (s.length <= 1) "" else s.substring(1)

/** pascal-case `pascalCaseTransform`. */
internal fun pascalCaseTransform(input: String, index: Int): String {
    val firstChar = charAt0(input)
    val lowerChars = from1(input).lowercase()
    // JS string comparison `firstChar >= "0" && firstChar <= "9"` on a 0/1-char string
    if (index > 0 && firstChar.isNotEmpty() && firstChar[0] in '0'..'9') {
        return "_$firstChar$lowerChars"
    }
    return firstChar.uppercase() + lowerChars
}

/** pascal-case `pascalCaseTransformMerge`. */
internal fun pascalCaseTransformMerge(input: String): String =
    charAt0(input).uppercase() + from1(input).lowercase()

/** pascal-case `pascalCase`. Options override defaults like JS `__assign(defaults, options)`. */
internal fun pascalCase(input: String, options: CaseOptions = CaseOptions()): String =
    noCase(
        input,
        options.copy(
            delimiter = options.delimiter ?: "",
            transform = options.transform ?: CaseTransform(::pascalCaseTransform),
        ),
    )

/** camel-case `camelCaseTransform`. */
internal fun camelCaseTransform(input: String, index: Int): String =
    if (index == 0) input.lowercase() else pascalCaseTransform(input, index)

/** camel-case `camelCaseTransformMerge`. */
internal fun camelCaseTransformMerge(input: String, index: Int): String =
    if (index == 0) input.lowercase() else pascalCaseTransformMerge(input)

/** camel-case `camelCase`. */
internal fun camelCase(input: String, options: CaseOptions = CaseOptions()): String =
    pascalCase(input, options.copy(transform = options.transform ?: CaseTransform(::camelCaseTransform)))

/** dot-case `dotCase`. */
internal fun dotCase(input: String, options: CaseOptions = CaseOptions()): String =
    noCase(input, options.copy(delimiter = options.delimiter ?: "."))

/** param-case `paramCase`. */
internal fun paramCase(input: String, options: CaseOptions = CaseOptions()): String =
    dotCase(input, options.copy(delimiter = options.delimiter ?: "-"))

/** snake-case `snakeCase`. */
internal fun snakeCase(input: String, options: CaseOptions = CaseOptions()): String =
    dotCase(input, options.copy(delimiter = options.delimiter ?: "_"))

/** constant-case `constantCase`. */
internal fun constantCase(input: String, options: CaseOptions = CaseOptions()): String =
    noCase(
        input,
        options.copy(
            delimiter = options.delimiter ?: "_",
            transform = options.transform ?: CaseTransform { s, _ -> upperCase(s) },
        ),
    )
