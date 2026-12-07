package com.asyncapi.kmp.modelina.generators.dart

import com.asyncapi.kmp.modelina.constrain.ModelNameConstraint
import com.asyncapi.kmp.modelina.constrain.noEmptyValue as constrainNoEmptyValue
import com.asyncapi.kmp.modelina.constrain.noNumberStartChar as constrainNoNumberStartChar
import com.asyncapi.kmp.modelina.constrain.noReservedKeywords as constrainNoReservedKeywords
import com.asyncapi.kmp.modelina.util.FormatHelpers
import com.asyncapi.kmp.modelina.util.ReplaceSpecialCharactersOptions

// Upstream: src/generators/dart/constrainer/ModelNameConstrainer.ts (`ModelNameConstraints` +
// `DefaultModelNameConstraints` -> data class with defaults; partial override = named args).

/** Steps of the Dart model name constraint (reserved keywords checked before the formatter). */
public data class DartModelNameConstraints(
    val noSpecialChar: (String) -> String = {
        FormatHelpers.replaceSpecialCharacters(it, ReplaceSpecialCharactersOptions(exclude = emptyList(), separator = "_"))
    },
    val noNumberStartChar: (String) -> String = ::constrainNoNumberStartChar,
    val noEmptyValue: (String) -> String = ::constrainNoEmptyValue,
    val namingFormatter: (String) -> String = { FormatHelpers.toPascalCase(it) },
    val noReservedKeywords: (String) -> String = { constrainNoReservedKeywords(it) { word -> isReservedDartKeyword(word) } },
)

/** Dart model name constraint built from [constraints]. Upstream: `defaultModelNameConstraints`. */
public fun dartModelNameConstraint(
    constraints: DartModelNameConstraints = DartModelNameConstraints(),
): ModelNameConstraint<DartOptions> = { context ->
    var constrainedValue = context.modelName
    constrainedValue = constraints.noSpecialChar(constrainedValue)
    constrainedValue = constraints.noNumberStartChar(constrainedValue)
    constrainedValue = constraints.noEmptyValue(constrainedValue)
    constrainedValue = constraints.noReservedKeywords(constrainedValue)
    constraints.namingFormatter(constrainedValue)
}
