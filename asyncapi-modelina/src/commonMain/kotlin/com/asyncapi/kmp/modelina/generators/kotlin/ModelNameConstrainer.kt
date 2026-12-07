@file:JvmName("KotlinConstrainers")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.kotlin

import com.asyncapi.kmp.modelina.constrain.ModelNameConstraint
import com.asyncapi.kmp.modelina.constrain.noEmptyValue as constrainNoEmptyValue
import com.asyncapi.kmp.modelina.constrain.noNumberStartChar as constrainNoNumberStartChar
import com.asyncapi.kmp.modelina.constrain.noReservedKeywords as constrainNoReservedKeywords
import com.asyncapi.kmp.modelina.util.FormatHelpers
import com.asyncapi.kmp.modelina.util.ReplaceSpecialCharactersOptions
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName
import kotlin.jvm.JvmOverloads

// Upstream: src/generators/kotlin/constrainer/ModelNameConstrainer.ts (`ModelNameConstraints` +
// `DefaultModelNameConstraints` -> data class with defaults; partial override = named args).

/** Steps of the Kotlin model name constraint, applied in declaration order (formatter last). */
public data class KotlinModelNameConstraints @JvmOverloads constructor(
    //Exclude ` ` because it gets formatted by NAMING_FORMATTER
    //Exclude '_' because they are allowed
    val noSpecialChar: (String) -> String = {
        FormatHelpers.replaceSpecialCharacters(it, ReplaceSpecialCharactersOptions(exclude = listOf(" ", "_"), separator = "_"))
    },
    val noNumberStartChar: (String) -> String = ::constrainNoNumberStartChar,
    val noEmptyValue: (String) -> String = ::constrainNoEmptyValue,
    val namingFormatter: (String) -> String = { FormatHelpers.toPascalCase(it) },
    val noReservedKeywords: (String) -> String = { constrainNoReservedKeywords(it) { word -> isReservedKotlinKeyword(word) } },
)

/** Kotlin model name constraint built from [constraints]. Upstream: `defaultModelNameConstraints`. */
@JvmOverloads
public fun kotlinModelNameConstraint(
    constraints: KotlinModelNameConstraints = KotlinModelNameConstraints(),
): ModelNameConstraint<KotlinOptions> = { context ->
    var constrainedValue = context.modelName
    constrainedValue = constraints.noSpecialChar(constrainedValue)
    constrainedValue = constraints.noNumberStartChar(constrainedValue)
    constrainedValue = constraints.noEmptyValue(constrainedValue)
    constrainedValue = constraints.noReservedKeywords(constrainedValue)
    constraints.namingFormatter(constrainedValue)
}
