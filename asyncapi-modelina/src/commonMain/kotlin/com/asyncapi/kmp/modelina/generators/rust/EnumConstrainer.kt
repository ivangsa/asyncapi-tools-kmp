@file:JvmName("RustConstrainers")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.rust

import com.asyncapi.kmp.modelina.constrain.EnumKeyConstraint
import com.asyncapi.kmp.modelina.constrain.EnumValueConstraint
import com.asyncapi.kmp.modelina.constrain.noDuplicateEnumKeys
import com.asyncapi.kmp.modelina.constrain.noEmptyValue as constrainNoEmptyValue
import com.asyncapi.kmp.modelina.constrain.noNumberStartChar as constrainNoNumberStartChar
import com.asyncapi.kmp.modelina.constrain.noReservedKeywords as constrainNoReservedKeywords
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumModel
import com.asyncapi.kmp.modelina.metamodel.EnumModel
import com.asyncapi.kmp.modelina.util.FormatHelpers
import com.asyncapi.kmp.modelina.util.ReplaceSpecialCharactersOptions
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName
import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic

// Upstream: src/generators/rust/constrainer/EnumConstrainer.ts (`ModelEnumKeyConstraints` +
// `DefaultEnumKeyConstraints` -> data class with defaults).

/** Steps of the Rust enum key constraint. */
public data class RustEnumKeyConstraints @JvmOverloads constructor(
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
    val namingFormatter: (String) -> String = { FormatHelpers.toPascalCase(it) },
    val noReservedKeywords: (String) -> String = { constrainNoReservedKeywords(it, ::isReservedRustKeyword) },
) {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: RustEnumKeyConstraints) {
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
        public fun build(): RustEnumKeyConstraints = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(RustEnumKeyConstraints())
    }
}

/** Rust enum key constraint built from [constraints]. Upstream: `defaultEnumKeyConstraints`. */
@JvmOverloads
public fun rustEnumKeyConstraint(
    constraints: RustEnumKeyConstraints = RustEnumKeyConstraints(),
): EnumKeyConstraint<RustOptions> = { context ->
    val enumKey = context.enumKey
    var constrainedEnumKey = enumKey
    constrainedEnumKey = constraints.noSpecialChar(constrainedEnumKey)
    constrainedEnumKey = constraints.noNumberStartChar(constrainedEnumKey)
    constrainedEnumKey = constraints.noEmptyValue(constrainedEnumKey)
    //If the enum key has been manipulated, lets make sure it don't clash with existing keys
    if (constrainedEnumKey != enumKey) {
        constrainedEnumKey = constraints.noDuplicateKeys(
            context.constrainedEnumModel,
            context.enumModel,
            constrainedEnumKey,
            constraints.namingFormatter,
        )
    }
    constrainedEnumKey = constraints.namingFormatter(constrainedEnumKey)

    constrainedEnumKey = constraints.noReservedKeywords(constrainedEnumKey)
    // If the name is a reserved keyword, make sure to format it afterwards
    constraints.namingFormatter(constrainedEnumKey)
}

/** Rust enum value constraint: the JSON value as is (renderers read its kind). Upstream: `defaultEnumValueConstraints`. */
public fun rustEnumValueConstraint(): EnumValueConstraint<RustOptions> = { it.enumValue }
