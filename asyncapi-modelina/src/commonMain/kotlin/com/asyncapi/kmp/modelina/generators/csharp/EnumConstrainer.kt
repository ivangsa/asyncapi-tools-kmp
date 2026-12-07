@file:JvmName("CSharpConstrainers")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.csharp

import com.asyncapi.kmp.modelina.constrain.EnumKeyConstraint
import com.asyncapi.kmp.modelina.constrain.EnumValueConstraint
import com.asyncapi.kmp.modelina.constrain.noDuplicateEnumKeys
import com.asyncapi.kmp.modelina.constrain.noEmptyValue as constrainNoEmptyValue
import com.asyncapi.kmp.modelina.constrain.noNumberStartChar as constrainNoNumberStartChar
import com.asyncapi.kmp.modelina.constrain.noReservedKeywords as constrainNoReservedKeywords
import com.asyncapi.kmp.modelina.jscompat.jsToString
import com.asyncapi.kmp.modelina.jscompat.jsonStringify
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumModel
import com.asyncapi.kmp.modelina.metamodel.EnumModel
import com.asyncapi.kmp.modelina.util.FormatHelpers
import com.asyncapi.kmp.modelina.util.ReplaceSpecialCharactersOptions
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName
import kotlin.jvm.JvmOverloads

// Upstream: src/generators/csharp/constrainer/EnumConstrainer.ts (`*Constraints` type + `Default*Constraints` ->
// data class with defaults; partial override = named args).

/** Steps of the C# enum key constraint. */
public data class CSharpEnumKeyConstraints @JvmOverloads constructor(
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
    // We don't care about comparing values in lowercase as we are using constant case
    // This means the reserved keywords technically never clashes
    val noReservedKeywords: (String) -> String = { value ->
        constrainNoReservedKeywords(value) { isReservedCSharpKeyword(it, forceLowerCase = false) }
    },
)

/** C# enum key constraint built from [constraints]. Upstream: `defaultEnumKeyConstraints`. */
@JvmOverloads
public fun csharpEnumKeyConstraint(
    constraints: CSharpEnumKeyConstraints = CSharpEnumKeyConstraints(),
): EnumKeyConstraint<CSharpOptions> = { context ->
    val enumKey = context.enumKey
    var constrainedEnumKey = enumKey
    constrainedEnumKey = constraints.noSpecialChar(constrainedEnumKey)
    constrainedEnumKey = constraints.noNumberStartChar(constrainedEnumKey)
    constrainedEnumKey = constraints.noEmptyValue(constrainedEnumKey)
    constrainedEnumKey = constraints.noReservedKeywords(constrainedEnumKey)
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
 * C# enum value constraint: booleans and numbers as is, strings double-quoted, objects/arrays/`null` as
 * double-quoted escaped JSON. Upstream: `defaultEnumValueConstraints` (`typeof` switch; `typeof null === 'object'`).
 */
public fun csharpEnumValueConstraint(): EnumValueConstraint<CSharpOptions> = { context ->
    when (val enumValue = context.enumValue) {
        is Boolean, is Number -> enumValue
        null, is Map<*, *>, is List<*> -> "\"${jsonStringify(enumValue).replace("\"", "\\\"")}\""
        else -> "\"${jsToString(enumValue)}\""
    }
}
