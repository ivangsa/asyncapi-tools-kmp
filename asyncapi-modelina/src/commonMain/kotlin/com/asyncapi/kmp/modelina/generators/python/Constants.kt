package com.asyncapi.kmp.modelina.generators.python

import com.asyncapi.kmp.modelina.constrain.checkForReservedKeyword

// Upstream: src/generators/python/Constants.ts

internal val RESERVED_PYTHON_KEYWORDS: List<String> = listOf(
    "False",
    "def",
    "if",
    "raise",
    "None",
    "del",
    "import",
    "return",
    "True",
    "elif",
    "in",
    "try",
    "and",
    "else",
    "is",
    "while",
    "as",
    "except",
    "lambda",
    "with",
    "assert",
    "finally",
    "nonlocal",
    "yield",
    "break",
    "for",
    "not",
    "class",
    "from",
    "or",
    "continue",
    "global",
    "pass",
    "exec",
)

internal fun isReservedPythonKeyword(word: String, forceLowerCase: Boolean = true): Boolean =
    checkForReservedKeyword(word, RESERVED_PYTHON_KEYWORDS, forceLowerCase)
