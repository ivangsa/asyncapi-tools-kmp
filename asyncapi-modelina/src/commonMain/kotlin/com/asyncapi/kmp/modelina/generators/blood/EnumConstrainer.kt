@file:JvmName("BloodConstrainers")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.blood

import com.asyncapi.kmp.modelina.constrain.EnumKeyConstraint
import com.asyncapi.kmp.modelina.constrain.EnumValueConstraint
import com.asyncapi.kmp.modelina.constrain.noEmptyValue as constrainNoEmptyValue
import com.asyncapi.kmp.modelina.constrain.noNumberStartChar as constrainNoNumberStartChar
import com.asyncapi.kmp.modelina.constrain.noReservedKeywords as constrainNoReservedKeywords
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumModel
import com.asyncapi.kmp.modelina.metamodel.EnumModel
import com.asyncapi.kmp.modelina.util.FormatHelpers
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName
import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic

/**
 * `reserved_` until no earlier variant has the name. Compared after formatting: `a-b` and `a_b` are both `AB`
 * ([com.asyncapi.kmp.modelina.constrain.noDuplicateEnumKeys] does not see that).
 */
private fun uniqueVariant(model: ConstrainedEnumModel, key: String, format: (String) -> String): String {
    var unique = key
    while (model.values.any { it.key == unique }) unique = format("reserved_$unique")
    return unique
}

/** Steps of the Blood enum key (variant name) constraint. */
public data class BloodEnumKeyConstraints @JvmOverloads constructor(
    val noSpecialChar: (String) -> String = ::spellSpecialCharacters,
    val noNumberStartChar: (String) -> String = ::constrainNoNumberStartChar,
    val noDuplicateKeys: (ConstrainedEnumModel, EnumModel, String, (String) -> String) -> String =
        { constrainedEnumModel, _, value, namingFormatter -> uniqueVariant(constrainedEnumModel, value, namingFormatter) },
    val noEmptyValue: (String) -> String = ::constrainNoEmptyValue,
    val namingFormatter: (String) -> String = { name -> formatIdentifier(name) { FormatHelpers.toPascalCaseMergingNumbers(it) } },
    val noReservedKeywords: (String) -> String = { constrainNoReservedKeywords(it, ::isReservedBloodKeyword) },
) {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: BloodEnumKeyConstraints) {
        public fun noSpecialChar(noSpecialChar: (String) -> String): Builder =
            apply { built = built.copy(noSpecialChar = noSpecialChar) }
        public fun noNumberStartChar(noNumberStartChar: (String) -> String): Builder =
            apply { built = built.copy(noNumberStartChar = noNumberStartChar) }
        public fun noDuplicateKeys(noDuplicateKeys: (ConstrainedEnumModel, EnumModel, String, (String) -> String) -> String): Builder =
            apply { built = built.copy(noDuplicateKeys = noDuplicateKeys) }
        public fun noEmptyValue(noEmptyValue: (String) -> String): Builder =
            apply { built = built.copy(noEmptyValue = noEmptyValue) }
        public fun namingFormatter(namingFormatter: (String) -> String): Builder =
            apply { built = built.copy(namingFormatter = namingFormatter) }
        public fun noReservedKeywords(noReservedKeywords: (String) -> String): Builder =
            apply { built = built.copy(noReservedKeywords = noReservedKeywords) }
        public fun build(): BloodEnumKeyConstraints = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(BloodEnumKeyConstraints())
    }
}

/** Blood enum key constraint built from [constraints]: UpperCamel. */
@JvmOverloads
public fun bloodEnumKeyConstraint(
    constraints: BloodEnumKeyConstraints = BloodEnumKeyConstraints(),
): EnumKeyConstraint<BloodOptions> = { context ->
    var key = context.enumKey
    key = constraints.noSpecialChar(key)
    key = constraints.noNumberStartChar(key)
    key = constraints.noEmptyValue(key)
    key = constraints.namingFormatter(key)
    key = constraints.namingFormatter(constraints.noReservedKeywords(key))
    constraints.noDuplicateKeys(context.constrainedEnumModel, context.enumModel, key, constraints.namingFormatter)
}

/** Blood enum value constraint: the JSON value as is (the renderer writes it). */
public fun bloodEnumValueConstraint(): EnumValueConstraint<BloodOptions> = { it.enumValue }
