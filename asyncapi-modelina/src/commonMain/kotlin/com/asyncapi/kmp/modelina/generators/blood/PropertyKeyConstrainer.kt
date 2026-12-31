@file:JvmName("BloodConstrainers")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.blood

import com.asyncapi.kmp.modelina.constrain.PropertyKeyConstraint
import com.asyncapi.kmp.modelina.constrain.noDuplicateProperties as constrainNoDuplicateProperties
import com.asyncapi.kmp.modelina.constrain.noEmptyValue as constrainNoEmptyValue
import com.asyncapi.kmp.modelina.constrain.noNumberStartChar as constrainNoNumberStartChar
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.ObjectModel
import com.asyncapi.kmp.modelina.util.FormatHelpers
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName
import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic

/** Steps of the Blood property key constraint. */
public data class BloodPropertyKeyConstraints @JvmOverloads constructor(
    val noSpecialChar: (String) -> String = ::spellSpecialCharacters,
    val noNumberStartChar: (String) -> String = ::constrainNoNumberStartChar,
    val noDuplicateProperties: (ConstrainedObjectModel, ObjectModel, String, (String) -> String) -> String =
        { constrainedObjectModel, objectModel, propertyName, namingFormatter ->
            constrainNoDuplicateProperties(constrainedObjectModel, objectModel, propertyName, namingFormatter)
        },
    val noEmptyValue: (String) -> String = ::constrainNoEmptyValue,
    val namingFormatter: (String) -> String = { name -> formatIdentifier(name) { FormatHelpers.toSnakeCase(it) } },
    /** A reserved word keeps its name: `r#type`. */
    val noReservedKeywords: (String) -> String = { if (isReservedBloodKeyword(it)) "r#$it" else it },
) {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: BloodPropertyKeyConstraints) {
        public fun noSpecialChar(noSpecialChar: (String) -> String): Builder =
            apply { built = built.copy(noSpecialChar = noSpecialChar) }
        public fun noNumberStartChar(noNumberStartChar: (String) -> String): Builder =
            apply { built = built.copy(noNumberStartChar = noNumberStartChar) }
        public fun noDuplicateProperties(noDuplicateProperties: (ConstrainedObjectModel, ObjectModel, String, (String) -> String) -> String): Builder =
            apply { built = built.copy(noDuplicateProperties = noDuplicateProperties) }
        public fun noEmptyValue(noEmptyValue: (String) -> String): Builder =
            apply { built = built.copy(noEmptyValue = noEmptyValue) }
        public fun namingFormatter(namingFormatter: (String) -> String): Builder =
            apply { built = built.copy(namingFormatter = namingFormatter) }
        public fun noReservedKeywords(noReservedKeywords: (String) -> String): Builder =
            apply { built = built.copy(noReservedKeywords = noReservedKeywords) }
        public fun build(): BloodPropertyKeyConstraints = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(BloodPropertyKeyConstraints())
    }
}

/** Blood property key constraint built from [constraints]: snake_case. */
@JvmOverloads
public fun bloodPropertyKeyConstraint(
    constraints: BloodPropertyKeyConstraints = BloodPropertyKeyConstraints(),
): PropertyKeyConstraint<BloodOptions> = { context ->
    val propertyName = context.objectPropertyModel.propertyName
    var key = propertyName
    key = constraints.noSpecialChar(key)
    key = constraints.noNumberStartChar(key)
    key = constraints.noEmptyValue(key)
    key = constraints.namingFormatter(key)
    //If the property name has been manipulated, lets make sure it don't clash with existing properties
    if (key != propertyName) {
        key = constraints.noDuplicateProperties(context.constrainedObjectModel, context.objectModel, key, constraints.namingFormatter)
    }
    constraints.noReservedKeywords(key)
}
