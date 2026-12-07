@file:JvmName("GoConstrainers")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.go

import com.asyncapi.kmp.modelina.constrain.EnumKeyConstraint
import com.asyncapi.kmp.modelina.constrain.EnumValueConstraint
import com.asyncapi.kmp.modelina.constrain.noDuplicateEnumKeys
import com.asyncapi.kmp.modelina.constrain.noEmptyValue as constrainNoEmptyValue
import com.asyncapi.kmp.modelina.constrain.noNumberStartChar as constrainNoNumberStartChar
import com.asyncapi.kmp.modelina.constrain.noReservedKeywords as constrainNoReservedKeywords
import com.asyncapi.kmp.modelina.jscompat.jsonStringify
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumModel
import com.asyncapi.kmp.modelina.metamodel.EnumModel
import com.asyncapi.kmp.modelina.util.FormatHelpers
import com.asyncapi.kmp.modelina.util.ReplaceSpecialCharactersOptions
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName
import kotlin.jvm.JvmOverloads

// Upstream: src/generators/go/constrainer/EnumConstrainer.ts (`ModelEnumKeyConstraints` +
// `DefaultEnumKeyConstraints` -> data class with defaults).

/**
 * Duplicate-key step of [GoEnumKeyConstraints]: `(constrainedEnumModel, enumModel, newEnumKey, namingFormatter,
 * enumKeyToCheck, onNameChange, onNameChangeToCheck) -> key`, see [noDuplicateEnumKeys].
 */
public typealias GoNoDuplicateEnumKeys = (
    ConstrainedEnumModel,
    EnumModel,
    String,
    (String) -> String,
    String,
    (String) -> String,
    (String) -> String,
) -> String

/** Steps of the Go enum key constraint; keys are prefixed with the enum name (`<Enum>_<key>`, then formatted). */
public data class GoEnumKeyConstraints @JvmOverloads constructor(
    //Exclude '_', '$' because they are allowed as enum keys
    val noSpecialChar: (String) -> String = {
        FormatHelpers.replaceSpecialCharacters(it, ReplaceSpecialCharactersOptions(exclude = listOf("_", "$"), separator = "_"))
    },
    val noNumberStartChar: (String) -> String = ::constrainNoNumberStartChar,
    val noDuplicateKeys: GoNoDuplicateEnumKeys = ::noDuplicateEnumKeys,
    val noEmptyValue: (String) -> String = ::constrainNoEmptyValue,
    val namingFormatter: (String) -> String = { FormatHelpers.toPascalCase(it) },
    val noReservedKeywords: (String) -> String = { constrainNoReservedKeywords(it) { word -> isReservedGoKeyword(word) } },
)

/** Go enum key constraint built from [constraints]. Upstream: `defaultEnumKeyConstraints`. */
@JvmOverloads
public fun goEnumKeyConstraint(
    constraints: GoEnumKeyConstraints = GoEnumKeyConstraints(),
): EnumKeyConstraint<GoOptions> = { context ->
    val enumKey = context.enumKey
    val enumName = context.constrainedEnumModel.name
    var constrainedEnumKey = enumKey
    constrainedEnumKey = constraints.noSpecialChar(constrainedEnumKey)
    constrainedEnumKey = constraints.noNumberStartChar(constrainedEnumKey)
    constrainedEnumKey = constraints.noEmptyValue(constrainedEnumKey)
    constrainedEnumKey = constraints.noReservedKeywords(constrainedEnumKey)
    //If the enum key has been manipulated, lets make sure it don't clash with existing keys
    if (constrainedEnumKey != enumKey) {
        //Must check against the enum key with the constrained enum model name
        constrainedEnumKey = constraints.noDuplicateKeys(
            context.constrainedEnumModel,
            context.enumModel,
            constrainedEnumKey,
            constraints.namingFormatter,
            "${enumName}_$constrainedEnumKey",
            // QUIRK Q90 (fixed): upstream callbacks ignore the current key, so a second clash recurses forever
            { currentKey -> "reserved_$currentKey" },
            { currentKeyToCheck -> "${enumName}_reserved_${currentKeyToCheck.removePrefix("${enumName}_")}" },
        )
    }
    constraints.namingFormatter("${enumName}_$constrainedEnumKey")
}

/**
 * Go enum value constraint: strings double-quoted (not escaped), numbers as is, anything else as JSON text
 * (`true`, `null`, `{"a":1}`). Upstream: `defaultEnumValueConstraints` (`typeof` switch).
 */
public fun goEnumValueConstraint(): EnumValueConstraint<GoOptions> = { context ->
    when (val enumValue = context.enumValue) {
        is String -> "\"$enumValue\""
        is Number -> enumValue
        else -> jsonStringify(enumValue)
    }
}
