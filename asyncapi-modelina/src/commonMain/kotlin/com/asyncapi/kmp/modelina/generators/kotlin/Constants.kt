package com.asyncapi.kmp.modelina.generators.kotlin

import com.asyncapi.kmp.modelina.constrain.checkForReservedKeyword

// Upstream: src/generators/kotlin/Constants.ts
// Full list of Kotlin keywords: https://kotlinlang.org/docs/keyword-reference.html

internal val RESERVED_KEYWORDS_ILLEGAL_AS_PARAMETER: List<String> = listOf(
    "as",
    "as?",
    "break",
    "class",
    "continue",
    "do",
    "else",
    "false",
    "for",
    "fun",
    "if",
    "in",
    "!in",
    "interface",
    "is",
    "!is",
    "null",
    "object",
    "package",
    "return",
    "super",
    "this",
    "throw",
    "true",
    "try",
    "typealias",
    "typeof",
    "val",
    "var",
    "when",
    "while",
)

internal val ILLEGAL_ENUM_FIELDS: List<String> = listOf("as?", "!in", "!is")

internal fun isInvalidKotlinEnumKey(word: String): Boolean = checkForReservedKeyword(word, ILLEGAL_ENUM_FIELDS, true)

internal fun isReservedKotlinKeyword(word: String, forceLowerCase: Boolean = true): Boolean =
    checkForReservedKeyword(word, RESERVED_KEYWORDS_ILLEGAL_AS_PARAMETER, forceLowerCase)
