package com.asyncapi.kmp.generator

/**
 * ZenWave `NamingUtils` casing (not Modelina change-case). Words split on whitespace, `.` and `-` only: `HTMLParser`
 * stays one word. An all-caps word is lowercased before it is capitalized (`ID` → `Id`).
 *
 * Upstream: zenwave-sdk `utils/NamingUtils.java` (`camelCase`, `asJavaTypeName`, `asInstanceName`, `kebabCase`,
 * `snakeCase`, `asPackageFolder`).
 */
internal fun pascalWords(name: String): String =
    name.replace(WORD_SEPARATORS, " ").split(" ").joinToString("") { word ->
        val w = if (word.isNotEmpty() && word.all { it.isUpperCase() }) word.lowercase() else word
        w.replaceFirstChar { it.uppercaseChar() }
    }

/** [pascalWords] with a leading digit run removed (`1customer-order` → `CustomerOrder`). Service names use this. */
internal fun serviceTypeName(name: String): String = pascalWords(name).replace(LEADING_DIGITS, "")

/** First character lowercased; the rest unchanged. */
internal fun uncapitalize(text: String): String = text.replaceFirstChar { it.lowercaseChar() }

/**
 * Instance name: [pascalWords] (leading digits kept), first character lowercased, `<` and `>` removed.
 * `tratra-tratra` → `tratraTratra`.
 */
internal fun instanceName(name: String): String = uncapitalize(pascalWords(name)).replace("<", "").replace(">", "")

/** `someCamelCase` → `some-camel-case`, spaces → `-`, one non-overlapping pass of `--` → `-`, then lowercased. */
internal fun kebabCase(value: String): String =
    CAMEL_BOUNDARY.replace(value) { it.groupValues[1] + "-" + it.groupValues[2] }
        .replace(" ", "-")
        .replace(DOUBLE_DASH, "-")
        .lowercase()

/** [kebabCase] with `-` replaced by `_`. */
internal fun snakeCase(value: String): String = kebabCase(value).replace("-", "_")

/** Dotted name → slash path (`io.example.api` → `io/example/api`). */
internal fun dotPath(value: String): String = value.replace(".", "/")

// Java `\s` plus `.` and `-` (D15: ASCII class, same on JVM and JS).
private val WORD_SEPARATORS = Regex("[ \\t\\n\\u000B\\f\\r.-]")
private val LEADING_DIGITS = Regex("^\\d+")
private val CAMEL_BOUNDARY = Regex("([a-z])([A-Z])")
private val DOUBLE_DASH = Regex("--")
