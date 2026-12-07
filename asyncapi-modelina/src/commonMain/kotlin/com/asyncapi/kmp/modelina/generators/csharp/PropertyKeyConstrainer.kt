@file:JvmName("CSharpConstrainers")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.csharp

import com.asyncapi.kmp.modelina.constrain.PropertyKeyConstraint
import com.asyncapi.kmp.modelina.constrain.noDuplicateProperties as constrainNoDuplicateProperties
import com.asyncapi.kmp.modelina.constrain.noEmptyValue as constrainNoEmptyValue
import com.asyncapi.kmp.modelina.constrain.noNumberStartChar as constrainNoNumberStartChar
import com.asyncapi.kmp.modelina.constrain.noReservedKeywords as constrainNoReservedKeywords
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.ObjectModel
import com.asyncapi.kmp.modelina.util.FormatHelpers
import com.asyncapi.kmp.modelina.util.ReplaceSpecialCharactersOptions
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName
import kotlin.jvm.JvmOverloads

// Upstream: src/generators/csharp/constrainer/PropertyKeyConstrainer.ts (`*Constraints` type + `Default*Constraints` ->
// data class with defaults; partial override = named args).

/** Steps of the C# property key constraint. */
public data class CSharpPropertyKeyConstraints @JvmOverloads constructor(
    //Exclude ` ` and `_` because it gets formatted by NAMING_FORMATTER
    val noSpecialChar: (String) -> String = {
        FormatHelpers.replaceSpecialCharacters(it, ReplaceSpecialCharactersOptions(exclude = listOf(" ", "_"), separator = "_"))
    },
    val noNumberStartChar: (String) -> String = ::constrainNoNumberStartChar,
    val noDuplicateProperties: (ConstrainedObjectModel, ObjectModel, String, (String) -> String) -> String =
        { constrainedObjectModel, objectModel, propertyName, namingFormatter ->
            constrainNoDuplicateProperties(constrainedObjectModel, objectModel, propertyName, namingFormatter)
        },
    val noEmptyValue: (String) -> String = ::constrainNoEmptyValue,
    val namingFormatter: (String) -> String = { FormatHelpers.toCamelCase(it) },
    val noReservedKeywords: (String) -> String = { value -> constrainNoReservedKeywords(value) { isReservedCSharpKeyword(it) } },
    /** A property may not be named like its enclosing type (case-insensitive): prefixed with `reserved_`. */
    val noEnclosingNames: (ConstrainedObjectModel, String) -> String = { constrainedObjectModel, value ->
        if (constrainedObjectModel.name.lowercase() == value.lowercase()) "reserved_$value" else value
    },
)

/** C# property key constraint built from [constraints]. Upstream: `defaultPropertyKeyConstraints`. */
@JvmOverloads
public fun csharpPropertyKeyConstraint(
    constraints: CSharpPropertyKeyConstraints = CSharpPropertyKeyConstraints(),
): PropertyKeyConstraint<CSharpOptions> = { context ->
    val propertyName = context.objectPropertyModel.propertyName
    var constrainedPropertyKey = propertyName
    constrainedPropertyKey = constraints.noSpecialChar(constrainedPropertyKey)
    constrainedPropertyKey = constraints.noNumberStartChar(constrainedPropertyKey)
    constrainedPropertyKey = constraints.noEmptyValue(constrainedPropertyKey)
    constrainedPropertyKey = constraints.noReservedKeywords(constrainedPropertyKey)
    constrainedPropertyKey = constraints.namingFormatter(constrainedPropertyKey)
    constrainedPropertyKey = constraints.noEnclosingNames(context.constrainedObjectModel, constrainedPropertyKey)
    //If the property name has been manipulated, lets make sure it don't clash with existing properties
    if (constrainedPropertyKey != propertyName) {
        constrainedPropertyKey = constraints.noDuplicateProperties(
            context.constrainedObjectModel,
            context.objectModel,
            constrainedPropertyKey,
            constraints.namingFormatter,
        )
    }
    constraints.namingFormatter(constrainedPropertyKey)
}
