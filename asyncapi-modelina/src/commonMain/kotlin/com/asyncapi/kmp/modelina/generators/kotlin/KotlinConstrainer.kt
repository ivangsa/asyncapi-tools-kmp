@file:JvmName("KotlinConstrainers")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.kotlin

import com.asyncapi.kmp.modelina.constrain.ConstantConstraint
import com.asyncapi.kmp.modelina.constrain.Constraints
import com.asyncapi.kmp.modelina.constrain.TypeMapping
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumValueModel
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName
import kotlin.math.floor

// Upstream: src/generators/kotlin/KotlinConstrainer.ts, src/generators/kotlin/constrainer/ConstantConstrainer.ts

private fun enumFormatToNumberType(enumValueModel: ConstrainedEnumValueModel, format: String?): String = when (format) {
    "integer", "int32" -> "Int"
    "long", "int64" -> "Long"
    "float" -> "Float"
    "double" -> "Double"
    else -> if (isInteger(enumValueModel.value)) "Int" else "Double"
}

/** JS `Number.isInteger`. */
private fun isInteger(value: Any?): Boolean = when (value) {
    is Double -> value.isFinite() && floor(value) == value
    is Float -> value.isFinite() && floor(value) == value
    is Number -> true
    else -> false
}

/** Kotlin type of an enum value, by its kind (upstream: `typeof` of the constrained value). */
private fun fromEnumValueToKotlinType(enumValueModel: ConstrainedEnumValueModel, format: String?): String =
    when (enumValueModel.value) {
        is Boolean -> "Boolean"
        is Number -> enumFormatToNumberType(enumValueModel, format)
        is String -> "String"
        else -> "Any"
    }

/**
 * Converts union of different number types to the most strict type it can be.
 *
 * int + double = double (long + double, float + double can never happen, otherwise this would be converted to double)
 * int + float = float (long + float can never happen, otherwise this would be the case as well)
 * int + long = long
 */
private fun interpretUnionValueType(types: Collection<String>): String = when {
    "Double" in types -> "Double"
    "Float" in types -> "Float"
    "Long" in types -> "Long"
    else -> "Any"
}

private fun collectionType(options: KotlinOptions, valueType: String): String =
    if (options.collectionType == KotlinCollectionType.LIST) "List<$valueType>" else "Array<$valueType>"

public val KotlinDefaultTypeMapping: KotlinTypeMapping = TypeMapping(
    Object = { it.constrainedModel.name },
    Reference = { it.constrainedModel.name },
    Any = { "Any" },
    Float = { if (it.constrainedModel.options.format == "float") "Float" else "Double" },
    Integer = {
        val format = it.constrainedModel.options.format
        if (format == "long" || format == "int64") "Long" else "Int"
    },
    String = {
        when (it.constrainedModel.options.format) {
            "date" -> "java.time.LocalDate"
            "time" -> "java.time.OffsetTime"
            "dateTime", "date-time" -> "java.time.OffsetDateTime"
            "binary" -> "ByteArray"
            else -> "String"
        }
    },
    Boolean = { "Boolean" },
    // Since there are not tuples in Kotlin, we have to return a collection of `Any`
    Tuple = { collectionType(it.options, "Any") },
    Array = { collectionType(it.options, it.constrainedModel.valueModel.type) },
    Enum = { context ->
        val model = context.constrainedModel
        val uniqueTypes = model.values.map { fromEnumValueToKotlinType(it, model.options.format) }.toSet()
        // Enums cannot handle union types, default to a loose type (an enum without values cannot be interpreted)
        if (uniqueTypes.size > 1) interpretUnionValueType(uniqueTypes) else uniqueTypes.firstOrNull() ?: "Any"
    },
    // No Unions in Kotlin, use Any for now.
    Union = { "Any" },
    Dictionary = { "Map<${it.constrainedModel.key.type}, ${it.constrainedModel.value.type}>" },
)

/** Default Kotlin constant constraint: Kotlin renders no constants (`null`). */
public fun kotlinConstantConstraint(): ConstantConstraint<KotlinOptions> = { null }

public val KotlinDefaultConstraints: KotlinConstraints = Constraints(
    enumKey = kotlinEnumKeyConstraint(),
    enumValue = kotlinEnumValueConstraint(),
    modelName = kotlinModelNameConstraint(),
    propertyKey = kotlinPropertyKeyConstraint(),
    constant = kotlinConstantConstraint(),
)
