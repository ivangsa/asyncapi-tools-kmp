@file:JvmName("TypeScriptConstrainers")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.typescript

import com.asyncapi.kmp.modelina.constrain.EnumKeyConstraint
import com.asyncapi.kmp.modelina.constrain.EnumValueConstraint
import com.asyncapi.kmp.modelina.constrain.noDuplicateEnumKeys
import com.asyncapi.kmp.modelina.constrain.noEmptyValue as constrainNoEmptyValue
import com.asyncapi.kmp.modelina.constrain.noNumberStartChar as constrainNoNumberStartChar
import com.asyncapi.kmp.modelina.constrain.noReservedKeywords as constrainNoReservedKeywords
import com.asyncapi.kmp.modelina.jscompat.jsNumberToString
import com.asyncapi.kmp.modelina.jscompat.jsToString
import com.asyncapi.kmp.modelina.jscompat.jsonStringify
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumModel
import com.asyncapi.kmp.modelina.metamodel.EnumModel
import com.asyncapi.kmp.modelina.util.FormatHelpers
import com.asyncapi.kmp.modelina.util.ReplaceSpecialCharactersOptions
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName
import kotlin.jvm.JvmOverloads

// Upstream: src/generators/typescript/constrainer/EnumConstrainer.ts (`ModelEnumKeyConstraints` +
// `DefaultEnumKeyConstraints` -> data class with defaults).

/** Steps of the TypeScript enum key constraint. */
public data class TsEnumKeyConstraints @JvmOverloads constructor(
    //Exclude '_', '$' because they are allowed as enum keys
    val noSpecialChar: (String) -> String = {
        FormatHelpers.replaceSpecialCharacters(it, ReplaceSpecialCharactersOptions(exclude = listOf("_", "$"), separator = "_"))
    },
    val noNumberStartChar: (String) -> String = ::constrainNoNumberStartChar,
    val noDuplicateKeys: (ConstrainedEnumModel, EnumModel, String, (String) -> String) -> String =
        { constrainedEnumModel, enumModel, value, namingFormatter ->
            noDuplicateEnumKeys(constrainedEnumModel, enumModel, value, namingFormatter)
        },
    val noEmptyValue: (String) -> String = ::constrainNoEmptyValue,
    val namingFormatter: (String) -> String = { FormatHelpers.toConstantCase(it) },
    val noReservedKeywords: (String, TypeScriptOptions) -> String = { value, options ->
        constrainNoReservedKeywords(value) { word -> isReservedTypeScriptKeyword(word, true, options) }
    },
)

/** TypeScript enum key constraint built from [constraints]. Upstream: `defaultEnumKeyConstraints`. */
@JvmOverloads
public fun typeScriptEnumKeyConstraint(
    constraints: TsEnumKeyConstraints = TsEnumKeyConstraints(),
): EnumKeyConstraint<TypeScriptOptions> = { context ->
    val enumKey = context.enumKey
    var constrainedEnumKey = enumKey
    constrainedEnumKey = constraints.noSpecialChar(constrainedEnumKey)
    constrainedEnumKey = constraints.noNumberStartChar(constrainedEnumKey)
    constrainedEnumKey = constraints.noEmptyValue(constrainedEnumKey)
    constrainedEnumKey = constraints.noReservedKeywords(constrainedEnumKey, context.options)
    //If the enum key has been manipulated, lets make sure it don't clash with existing keys
    if (constrainedEnumKey != enumKey) {
        constrainedEnumKey = constraints.noDuplicateKeys(
            context.constrainedEnumModel,
            context.enumModel,
            constrainedEnumKey,
            constraints.namingFormatter,
        )
    }
    constraints.namingFormatter(constrainedEnumKey)
}

/**
 * TypeScript enum value constraint: strings and booleans double-quoted, numbers as is, objects/arrays/`null` as
 * single-quoted JSON. Upstream: `defaultEnumValueConstraints` (`typeof` switch; `typeof null === 'object'`).
 */
public fun typeScriptEnumValueConstraint(): EnumValueConstraint<TypeScriptOptions> = { context ->
    when (val enumValue = context.enumValue) {
        is String, is Boolean -> "\"$enumValue\""
        is Number -> jsNumberToString(enumValue)
        null, is Map<*, *>, is List<*> -> "'${jsonStringify(enumValue)}'"
        else -> jsToString(enumValue)
    }
}
