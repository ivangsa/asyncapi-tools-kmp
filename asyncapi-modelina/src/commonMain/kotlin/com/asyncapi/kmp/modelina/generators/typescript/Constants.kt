package com.asyncapi.kmp.modelina.generators.typescript

import com.asyncapi.kmp.modelina.constrain.checkForReservedKeyword
import com.asyncapi.kmp.modelina.generators.javascript.isReservedJavaScriptKeyword

// Upstream: src/generators/typescript/Constants.ts

internal val RESERVED_TYPESCRIPT_KEYWORDS: List<String> = listOf(
    "break",
    "case",
    "catch",
    "class",
    "const",
    "continue",
    "debugger",
    "default",
    "delete",
    "do",
    "else",
    "enum",
    "export",
    "extends",
    "false",
    "finally",
    "for",
    "function",
    "if",
    "import",
    "in",
    "instanceof",
    "new",
    "null",
    "return",
    "super",
    "switch",
    "this",
    "throw",
    "true",
    "try",
    "typeof",
    "var",
    "void",
    "while",
    "with",
    "any",
    "boolean",
    "constructor",
    "declare",
    "get",
    "module",
    "require",
    "number",
    "set",
    "string",
    "symbol",
    "type",
    "from",
    "of",
    // Strict mode reserved words
    "arguments",
    "as",
    "implements",
    "interface",
    "let",
    "package",
    "private",
    "protected",
    "public",
    "static",
    "yield",
)

/**
 * Not only do we need to check reserved TS keywords, but we have a transitive dependency
 * on JS keywords as well because of potential transpilation process.
 */
internal fun isReservedTypeScriptKeyword(
    word: String,
    forceLowerCase: Boolean = true,
    options: TypeScriptOptions?,
): Boolean {
    val isTsReserved = checkForReservedKeyword(word, RESERVED_TYPESCRIPT_KEYWORDS, forceLowerCase)
    val isJsReserved = options?.useJavascriptReservedKeywords == true && isReservedJavaScriptKeyword(word)
    return isTsReserved || isJsReserved
}
