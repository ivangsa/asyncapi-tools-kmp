package com.asyncapi.kmp.modelina.generators.cplusplus

import com.asyncapi.kmp.modelina.constrain.ModelNameConstraint
import com.asyncapi.kmp.modelina.constrain.noEmptyValue as constrainNoEmptyValue
import com.asyncapi.kmp.modelina.constrain.noNumberStartChar as constrainNoNumberStartChar
import com.asyncapi.kmp.modelina.constrain.noReservedKeywords as constrainNoReservedKeywords
import com.asyncapi.kmp.modelina.util.FormatHelpers
import com.asyncapi.kmp.modelina.util.ReplaceSpecialCharactersOptions

// Upstream: src/generators/cplusplus/constrainer/ModelNameConstrainer.ts (`ModelNameConstraints` +
// `DefaultModelNameConstraints` -> data class with defaults; partial override = named args).

/** Steps of the C++ model name constraint (snake_case names), applied in declaration order (formatter last). */
public data class CplusplusModelNameConstraints(
    //Exclude '_' because they are allowed
    val noSpecialChar: (String) -> String = {
        FormatHelpers.replaceSpecialCharacters(it, ReplaceSpecialCharactersOptions(exclude = listOf("_"), separator = "_"))
    },
    val noNumberStartChar: (String) -> String = ::constrainNoNumberStartChar,
    val noEmptyValue: (String) -> String = ::constrainNoEmptyValue,
    val namingFormatter: (String) -> String = { FormatHelpers.toSnakeCase(it) },
    val noReservedKeywords: (String) -> String = { constrainNoReservedKeywords(it) { word -> isReservedCplusplusKeyword(word) } },
)

/** C++ model name constraint built from [constraints]. Upstream: `defaultModelNameConstraints`. */
public fun cplusplusModelNameConstraint(
    constraints: CplusplusModelNameConstraints = CplusplusModelNameConstraints(),
): ModelNameConstraint<CplusplusOptions> = { context ->
    var constrainedValue = context.modelName
    constrainedValue = constraints.noSpecialChar(constrainedValue)
    constrainedValue = constraints.noNumberStartChar(constrainedValue)
    constrainedValue = constraints.noEmptyValue(constrainedValue)
    constrainedValue = constraints.noReservedKeywords(constrainedValue)
    constraints.namingFormatter(constrainedValue)
}
