package com.asyncapi.kmp.modelina.generators.rust

import com.asyncapi.kmp.modelina.constrain.checkForReservedKeyword

// Upstream: src/generators/rust/Constants.ts

internal val RESERVED_RUST_KEYWORDS: List<String> = listOf(
    // strict keywords can only be used in correct context, and are therefore invalid as:
    // Items, variables and function parameters, fields and vairants, type parameters, lifetime parameters, loop labels, macros or attributes, macro placeholders
    // https://doc.rust-lang.org/reference/keywords.html#strict-keywords
    "as",
    "async",
    "await",
    "break",
    "const",
    "continue",
    "crate",
    "dyn",
    "else",
    "enum",
    "extern",
    "false",
    "fn",
    "for",
    "if",
    "impl",
    "in",
    "let",
    "loop",
    "match",
    "mod",
    "move",
    "mut",
    "pub",
    "ref",
    "return",
    "self",
    "Self",
    "static",
    "struct",
    "super",
    "trait",
    "true",
    "try",
    "type",
    "unsafe",
    "use",
    "where",
    "while",
    // weak keywrods
    // these keywords have special meaning only in certain contexts, but are included as reserved keywords here for simplicity
    "union",
    "'static",
    "macro_rules",
    // keywords reserved for future use
    // https://doc.rust-lang.org/reference/keywords.html#reserved-keywords
    "abstract",
    "become",
    "box",
    "do",
    "final",
    "macro",
    "override",
    "priv",
    "typeof",
    "unsized",
    "yield",
)

/** Case-sensitive (`Self` is reserved, `SELF` is not). */
internal fun isReservedRustKeyword(word: String): Boolean = checkForReservedKeyword(word, RESERVED_RUST_KEYWORDS, false)
