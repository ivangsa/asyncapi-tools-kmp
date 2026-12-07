@file:JvmName("PhpConstrainers")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.php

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

// Upstream: src/generators/php/constrainer/PropertyKeyConstrainer.ts (`PropertyKeyConstraintOptions` +
// `DefaultPropertyKeyConstraints` -> data class with defaults).

/** Steps of the PHP property key constraint. */
public data class PhpPropertyKeyConstraints @JvmOverloads constructor(
    //Exclude ` ` because it gets formatted by NAMING_FORMATTER
    //Exclude '_' because they are allowed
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
    val noReservedKeywords: (String) -> String = { constrainNoReservedKeywords(it) { word -> isReservedPhpKeyword(word) } },
)

/** PHP property key constraint built from [constraints]. Upstream: `defaultPropertyKeyConstraints`. */
@JvmOverloads
public fun phpPropertyKeyConstraint(
    constraints: PhpPropertyKeyConstraints = PhpPropertyKeyConstraints(),
): PropertyKeyConstraint<PhpOptions> = { context ->
    val propertyName = context.objectPropertyModel.propertyName
    var constrainedPropertyKey = propertyName
    constrainedPropertyKey = constraints.noSpecialChar(constrainedPropertyKey)
    constrainedPropertyKey = constraints.noNumberStartChar(constrainedPropertyKey)
    constrainedPropertyKey = constraints.noEmptyValue(constrainedPropertyKey)
    constrainedPropertyKey = constraints.noReservedKeywords(constrainedPropertyKey)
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
