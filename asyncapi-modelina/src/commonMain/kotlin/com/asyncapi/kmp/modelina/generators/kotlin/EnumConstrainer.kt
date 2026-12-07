@file:JvmName("KotlinConstrainers")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.kotlin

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
import kotlin.jvm.JvmStatic

// Upstream: src/generators/kotlin/constrainer/EnumConstrainer.ts (`ModelEnumKeyConstraints` +
// `DefaultEnumKeyConstraints` -> data class with defaults).

/** Steps of the Kotlin enum key constraint. */
public data class KotlinEnumKeyConstraints @JvmOverloads constructor(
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
    val noReservedKeywords: (String) -> String = { constrainNoReservedKeywords(it) { word -> isInvalidKotlinEnumKey(word) } },
) {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: KotlinEnumKeyConstraints) {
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
        public fun build(): KotlinEnumKeyConstraints = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(KotlinEnumKeyConstraints())
    }
}

/** Kotlin enum key constraint built from [constraints]. Upstream: `defaultEnumKeyConstraints`. */
@JvmOverloads
public fun kotlinEnumKeyConstraint(
    constraints: KotlinEnumKeyConstraints = KotlinEnumKeyConstraints(),
): EnumKeyConstraint<KotlinOptions> = { context ->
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
 * Kotlin enum value constraint: strings double-quoted, numbers and booleans as is (non-string values: the enum type
 * mapping reads their kind), objects/arrays/`null` as a quoted, escaped JSON string. Upstream:
 * `defaultEnumValueConstraints` (`typeof` switch; `typeof null === 'object'`).
 */
public fun kotlinEnumValueConstraint(): EnumValueConstraint<KotlinOptions> = { context ->
    when (val enumValue = context.enumValue) {
        is String -> "\"$enumValue\""
        is Boolean, is Number -> enumValue
        null, is Map<*, *>, is List<*> -> "\"${jsonStringify(enumValue).replace("\"", "\\\"")}\""
        else -> "\"${jsToString(enumValue)}\""
    }
}
