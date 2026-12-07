package com.asyncapi.kmp.modelina.generators.go

import com.asyncapi.kmp.modelina.constrain.checkForReservedKeyword

// Upstream: src/generators/go/Constants.ts

internal val RESERVED_GO_KEYWORDS: List<String> = listOf(
    "break",
    "case",
    "chan",
    "const",
    "continue",
    "default",
    "defer",
    "else",
    "fallthrough",
    "for",
    "func",
    "go",
    "goto",
    "if",
    "import",
    "interface",
    "map",
    "package",
    "range",
    "return",
    "select",
    "struct",
    "switch",
    "type",
    "var",
)

internal fun isReservedGoKeyword(word: String, forceLowerCase: Boolean = true): Boolean =
    checkForReservedKeyword(word, RESERVED_GO_KEYWORDS, forceLowerCase)
