@file:JvmName("ScalaConstrainers")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.scala

import com.asyncapi.kmp.modelina.constrain.ConstantConstraint
import com.asyncapi.kmp.modelina.constrain.Constraints
import com.asyncapi.kmp.modelina.constrain.TypeMapping
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumValueModel
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName
import kotlin.math.floor

// Upstream: src/generators/scala/ScalaConstrainer.ts, src/generators/scala/constrainer/ConstantConstrainer.ts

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

/** Scala type of an enum value, by its kind (upstream: `typeof` of the constrained value). */
private fun fromEnumValueToScalaType(enumValueModel: ConstrainedEnumValueModel, format: String?): String =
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

private fun collectionType(options: ScalaOptions, valueType: String): String =
    if (options.collectionType == ScalaCollectionType.LIST) "List[$valueType]" else "Array[$valueType]"

public val ScalaDefaultTypeMapping: ScalaTypeMapping = TypeMapping(
    Object = { it.constrainedModel.name },
    // a reference to an enumeration is typed by its `Value` type
    Reference = { if (it.constrainedModel.ref is ConstrainedEnumModel) "${it.constrainedModel.name}.Value" else it.constrainedModel.name },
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
            "binary" -> "Array[Byte]"
            else -> "String"
        }
    },
    Boolean = { "Boolean" },
    // Since there are not tuples in Scala, we have to return a collection of `Any`
    Tuple = { collectionType(it.options, "Any") },
    Array = { collectionType(it.options, it.constrainedModel.valueModel.type) },
    Enum = { context ->
        val model = context.constrainedModel
        val uniqueTypes = model.values.map { fromEnumValueToScalaType(it, model.options.format) }.toSet()
        // Enums cannot handle union types, default to a loose type (an enum without values cannot be interpreted)
        if (uniqueTypes.size > 1) interpretUnionValueType(uniqueTypes) else uniqueTypes.firstOrNull() ?: "Any"
    },
    // No Unions in Scala, use Any for now.
    Union = { "Any" },
    Dictionary = { "Map[${it.constrainedModel.key.type}, ${it.constrainedModel.value.type}]" },
)

/** Default Scala constant constraint: Scala renders no constants (`null`). */
public fun scalaConstantConstraint(): ConstantConstraint<ScalaOptions> = { null }

public val ScalaDefaultConstraints: ScalaConstraints = Constraints(
    enumKey = scalaEnumKeyConstraint(),
    enumValue = scalaEnumValueConstraint(),
    modelName = scalaModelNameConstraint(),
    propertyKey = scalaPropertyKeyConstraint(),
    constant = scalaConstantConstraint(),
)
