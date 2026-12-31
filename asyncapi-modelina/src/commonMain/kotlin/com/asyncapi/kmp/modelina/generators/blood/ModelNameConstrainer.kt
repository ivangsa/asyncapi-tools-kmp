@file:JvmName("BloodConstrainers")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.blood

import com.asyncapi.kmp.modelina.constrain.ModelNameConstraint
import com.asyncapi.kmp.modelina.constrain.noEmptyValue as constrainNoEmptyValue
import com.asyncapi.kmp.modelina.constrain.noNumberStartChar as constrainNoNumberStartChar
import com.asyncapi.kmp.modelina.constrain.noReservedKeywords as constrainNoReservedKeywords
import com.asyncapi.kmp.modelina.util.FormatHelpers
import com.asyncapi.kmp.modelina.util.ReplaceSpecialCharactersOptions
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName
import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic

private val HYPHEN = Regex("([A-Za-z0-9])-(?=[A-Za-z0-9])")
private val SEPARATOR = Regex("([A-Za-z])[./:](?=[A-Za-z0-9])")

/**
 * Spells the characters that a Blood name cannot have: `$ref` is `dollar_ref`. Not those that separate words, which
 * the naming formatter joins: ` `, `_`, and `-`, `.`, `/` and `:` in the middle of a name (`user.created`).
 */
internal fun spellSpecialCharacters(name: String): String =
    FormatHelpers.replaceSpecialCharacters(name.replace(HYPHEN, "$1_").replace(SEPARATOR, "$1_"), ReplaceSpecialCharactersOptions(exclude = listOf(" ", "_"), separator = "_"))

/** [format], also for names such as `_1st` that start with a digit only once they are formatted. */
internal fun formatIdentifier(name: String, format: (String) -> String): String {
    // A name of only unknown letters (`日本`) has nothing left.
    val formatted = format(name).ifEmpty { format("empty") }
    return if (formatted[0] in '0'..'9') format("number_$formatted") else formatted
}

/** Steps of the Blood model name constraint. */
public data class BloodModelNameConstraints @JvmOverloads constructor(
    val noSpecialChar: (String) -> String = ::spellSpecialCharacters,
    val noNumberStartChar: (String) -> String = ::constrainNoNumberStartChar,
    val noEmptyValue: (String) -> String = ::constrainNoEmptyValue,
    val namingFormatter: (String) -> String = { name -> formatIdentifier(name) { FormatHelpers.toPascalCaseMergingNumbers(it) } },
    val noReservedKeywords: (String) -> String = { name -> constrainNoReservedKeywords(name) { it in RESERVED_BLOOD_TYPES } },
) {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: BloodModelNameConstraints) {
        public fun noSpecialChar(noSpecialChar: (String) -> String): Builder =
            apply { built = built.copy(noSpecialChar = noSpecialChar) }
        public fun noNumberStartChar(noNumberStartChar: (String) -> String): Builder =
            apply { built = built.copy(noNumberStartChar = noNumberStartChar) }
        public fun noEmptyValue(noEmptyValue: (String) -> String): Builder =
            apply { built = built.copy(noEmptyValue = noEmptyValue) }
        public fun namingFormatter(namingFormatter: (String) -> String): Builder =
            apply { built = built.copy(namingFormatter = namingFormatter) }
        public fun noReservedKeywords(noReservedKeywords: (String) -> String): Builder =
            apply { built = built.copy(noReservedKeywords = noReservedKeywords) }
        public fun build(): BloodModelNameConstraints = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(BloodModelNameConstraints())
    }
}

/** Blood model name constraint built from [constraints]: UpperCamel. */
@JvmOverloads
public fun bloodModelNameConstraint(
    constraints: BloodModelNameConstraints = BloodModelNameConstraints(),
): ModelNameConstraint<BloodOptions> = { context ->
    var name = context.modelName
    name = constraints.noSpecialChar(name)
    name = constraints.noNumberStartChar(name)
    name = constraints.noEmptyValue(name)
    name = constraints.namingFormatter(name)
    // `reserved_Option` is formatted again.
    constraints.namingFormatter(constraints.noReservedKeywords(name))
}
