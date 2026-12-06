package com.asyncapi.kmp.modelina.generators.csharp

import com.asyncapi.kmp.modelina.constrain.checkForReservedKeyword
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectPropertyModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedReferenceModel

// Upstream: src/generators/csharp/Constants.ts

internal val RESERVED_CSHARP_KEYWORDS: List<String> = listOf(
    "abstract", "as", "base", "bool", "break", "byte", "case", "catch", "char", "checked", "class", "const",
    "continue", "decimal", "default", "delegate", "do", "double", "else", "enum", "event", "explicit", "extern",
    "false", "finally", "fixed", "float", "for", "foreach", "goto", "if", "implicit", "in", "int", "interface",
    "internal", "is", "lock", "long", "namespace", "new", "null", "object", "operator", "out", "override",
    "params", "private", "protected", "public", "readonly", "record", "ref", "return", "sbyte", "sealed", "short",
    "sizeof", "stackalloc", "static", "string", "struct", "switch", "this", "throw", "true", "try", "typeof",
    "uint", "ulong", "unchecked", "unsafe", "ushort", "using", "virtual", "void", "volatile", "while",
)

internal fun isReservedCSharpKeyword(word: String, forceLowerCase: Boolean = true): Boolean =
    checkForReservedKeyword(word, RESERVED_CSHARP_KEYWORDS, forceLowerCase)

private val STRING_RENDERING_TYPES = listOf("System.TimeSpan", "System.DateTime", "System.DateTimeOffset", "System.Guid")

private val PRIMITIVES = listOf("bool", "byte", "sbyte", "char", "decimal", "double", "float", "int", "uint", "long", "ulong", "short", "ushort")

/** The property type is a struct rendered from a string (date/time/uuid formats). */
internal fun isStringRenderingType(property: ConstrainedObjectPropertyModel): Boolean =
    property.property.type in STRING_RENDERING_TYPES

/** The property type is a C# primitive value type. */
internal fun isPrimitive(property: ConstrainedObjectPropertyModel): Boolean = property.property.type in PRIMITIVES

/** The property references an enum model. */
internal fun isEnum(property: ConstrainedObjectPropertyModel): Boolean {
    val model = property.property
    return model is ConstrainedReferenceModel && model.ref is ConstrainedEnumModel
}
