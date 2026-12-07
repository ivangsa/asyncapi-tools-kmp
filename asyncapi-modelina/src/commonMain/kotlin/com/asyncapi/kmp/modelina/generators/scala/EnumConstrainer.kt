@file:JvmName("ScalaConstrainers")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.scala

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

// Upstream: src/generators/scala/constrainer/EnumConstrainer.ts (`ModelEnumKeyConstraints` +
// `DefaultEnumKeyConstraints` -> data class with defaults).

/** Steps of the Scala enum key constraint. */
public data class ScalaEnumKeyConstraints @JvmOverloads constructor(
    //Exclude ` ` because it gets formatted by NAMING_FORMATTER
    //Exclude '_' because they are allowed as enum keys
    val noSpecialChar: (String) -> String = {
        FormatHelpers.replaceSpecialCharacters(it, ReplaceSpecialCharactersOptions(exclude = listOf(" ", "_"), separator = "_"))
    },
    val noNumberStartChar: (String) -> String = ::constrainNoNumberStartChar,
    val noDuplicateKeys: (ConstrainedEnumModel, EnumModel, String, (String) -> String) -> String =
        { constrainedEnumModel, enumModel, value, namingFormatter ->
            noDuplicateEnumKeys(constrainedEnumModel, enumModel, value, namingFormatter)
        },
    val noEmptyValue: (String) -> String = ::constrainNoEmptyValue,
    val namingFormatter: (String) -> String = { FormatHelpers.toConstantCase(it) },
    val noReservedKeywords: (String) -> String = { constrainNoReservedKeywords(it) { word -> isReservedScalaKeyword(word) } },
)

/** Scala enum key constraint built from [constraints]. Upstream: `defaultEnumKeyConstraints`. */
@JvmOverloads
public fun scalaEnumKeyConstraint(
    constraints: ScalaEnumKeyConstraints = ScalaEnumKeyConstraints(),
): EnumKeyConstraint<ScalaOptions> = { context ->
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
 * Scala enum value constraint: strings and booleans double-quoted, numbers as is (the enum type mapping reads their
 * kind), objects/arrays/`null` as a quoted, escaped JSON string. Upstream: `defaultEnumValueConstraints` (`typeof`
 * switch; `typeof null === 'object'`).
 */
public fun scalaEnumValueConstraint(): EnumValueConstraint<ScalaOptions> = { context ->
    when (val enumValue = context.enumValue) {
        is String, is Boolean -> "\"$enumValue\""
        is Number -> enumValue
        else -> "\"${jsonStringify(enumValue).replace("\"", "\\\"")}\""
    }
}
