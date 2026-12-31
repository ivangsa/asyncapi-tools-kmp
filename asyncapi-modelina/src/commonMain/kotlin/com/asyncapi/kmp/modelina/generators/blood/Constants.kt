package com.asyncapi.kmp.modelina.generators.blood

/** The Blood version that the generated code is written for (`docs/blood/README.md`). */
internal const val BLOOD_VERSION: String = "0.0.28"

/**
 * Reserved words. The Blood documentation has no list: this one comes from the compiler (every word of the compiler
 * binary and of its guides, tried as a field name). Blood 0.0.25 and 0.0.28 give the same words.
 */
internal val RESERVED_BLOOD_KEYWORDS: Set<String> = setOf(
    "Self", "_", "break", "const", "continue", "else", "ensures", "enum", "false", "fn", "for", "if", "let", "loop",
    "match", "move", "mut", "namespace", "priv", "pub", "recur", "region", "requires", "return", "self", "struct",
    "test", "true", "while",
)

/**
 * Type names that a model cannot have: `Self` is never a type name, and the others are prelude names that the generated
 * code uses, which a model with the same name would hide in the whole namespace.
 */
internal val RESERVED_BLOOD_TYPES: Set<String> = setOf("Self", "Option", "Vec", "Map", "Copy", "Eq", "Show")

/**
 * File names (without extension) that mean something else: `package.blood` and `workspace.blood` are manifests, and
 * Windows keeps the others for devices.
 */
private val RESERVED_FILES: Set<String> =
    setOf("package", "workspace", "con", "prn", "aux", "nul") + (1..9).flatMap { listOf("com$it", "lpt$it") }

internal fun isReservedBloodKeyword(word: String): Boolean = word in RESERVED_BLOOD_KEYWORDS

/** Blood compiles `*_tests.blood` as tests only. */
internal fun isReservedBloodFile(name: String): Boolean = name in RESERVED_FILES || name.endsWith("_tests") || name == "tests"
