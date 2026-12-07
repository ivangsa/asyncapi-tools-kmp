package com.asyncapi.kmp.modelina.generators.scala

import com.asyncapi.kmp.modelina.constrain.checkForReservedKeyword

// Upstream: src/generators/scala/Constants.ts

internal val RESERVED_SCALA_KEYWORDS: List<String> = listOf(
    "abstract",
    "case",
    "catch",
    "class",
    "def",
    "do",
    "else",
    "extends",
    "false",
    "final",
    "finally",
    "for",
    "forSome",
    "if",
    "implicit",
    "import",
    "lazy",
    "match",
    "new",
    "null",
    "object",
    "override",
    "package",
    "private",
    "protected",
    "return",
    "sealed",
    "super",
    "this",
    "throw",
    "trait",
    "true",
    "try",
    "type",
    "val",
    "var",
    "while",
    "with",
    "yield",
)

internal fun isReservedScalaKeyword(word: String, forceLowerCase: Boolean = true): Boolean =
    checkForReservedKeyword(word, RESERVED_SCALA_KEYWORDS, forceLowerCase)
