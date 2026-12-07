@file:JvmName("JavaConstrainers")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.java

import com.asyncapi.kmp.modelina.constrain.Constraints
import com.asyncapi.kmp.modelina.constrain.TypeMapping
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumValueModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectPropertyModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedReferenceModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedUnionModel
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

// Upstream: src/generators/java/JavaConstrainer.ts

private fun isInteger(value: Number): Boolean = value.toDouble().let { it.isFinite() && it == kotlin.math.floor(it) }

private fun enumFormatToNumberType(enumValueModel: ConstrainedEnumValueModel, format: String?): String = when (format) {
    "integer", "int32" -> "int"
    "long", "int64" -> "long"
    "float" -> "float"
    "double" -> "double"
    else -> if (isInteger(enumValueModel.value as Number)) "int" else "double"
}

/** Upstream `typeof` switch on the constrained enum value. */
private fun fromEnumValueToType(enumValueModel: ConstrainedEnumValueModel, format: String?): String =
    when (enumValueModel.value) {
        is Boolean -> "boolean"
        is Number -> enumFormatToNumberType(enumValueModel, format)
        is String -> "String"
        else -> "Object"
    }

/**
 * Converts union of different number types to the most strict type it can be.
 *
 * int + double = double (long + double, float + double can never happen, otherwise this would be converted to double)
 * int + float = float (long + float can never happen, otherwise this would be the case as well)
 * int + long = long
 */
private fun interpretUnionValueType(types: List<String>): String = when {
    "double" in types -> "double"
    "float" in types -> "float"
    "long" in types -> "long"
    else -> "Object"
}

/** Whether a union has members that are not (references to) objects; Java only strongly types unions of objects. */
internal fun unionIncludesBuiltInTypes(model: ConstrainedUnionModel): Boolean = !model.union.all {
    it is ConstrainedObjectModel || (it is ConstrainedReferenceModel && it.ref is ConstrainedObjectModel)
}

/** Boxed type for nullable models and models that are not a required property, primitive otherwise. */
private fun getType(
    constrainedModel: ConstrainedMetaModel,
    partOfProperty: ConstrainedObjectPropertyModel?,
    typeWhenNullableOrOptional: String,
    type: String,
): String = if (constrainedModel.options.isNullable || partOfProperty?.required != true) typeWhenNullableOrOptional else type

public val JavaDefaultTypeMapping: JavaTypeMapping = TypeMapping(
    Object = { it.constrainedModel.name },
    Reference = { context ->
        val ref = context.constrainedModel.ref
        //We only have partial strong typed support for union models
        //Use object if the union includes built-in Java types
        if (ref is ConstrainedUnionModel && unionIncludesBuiltInTypes(ref)) "Object" else context.constrainedModel.name
    },
    Any = { "Object" },
    Float = { context ->
        val model = context.constrainedModel
        when (model.options.format) {
            "float" -> getType(model, context.partOfProperty, "Float", "float")
            else -> getType(model, context.partOfProperty, "Double", "double")
        }
    },
    Integer = { context ->
        val model = context.constrainedModel
        when (model.options.format) {
            "long", "int64" -> getType(model, context.partOfProperty, "Long", "long")
            else -> getType(model, context.partOfProperty, "Integer", "int")
        }
    },
    String = { context ->
        when (context.constrainedModel.options.format) {
            "date" -> "LocalDate"
            "time" -> "OffsetTime"
            "dateTime", "date-time" -> "java.time.OffsetDateTime"
            "duration" -> "Duration"
            "binary" -> "byte[]"
            "uuid" -> "UUID"
            else -> "String"
        }
    },
    Boolean = { getType(it.constrainedModel, it.partOfProperty, "Boolean", "boolean") },
    Tuple = { context ->
        //Because Java have no notion of tuples (and no custom implementation), we have to render it as a list of any value.
        val tupleType = "Object"
        if (context.options.collectionType == JavaCollectionType.LIST) {
            context.dependencyManager.addDependency("import java.util.List;")
            "List<$tupleType>"
        } else {
            "$tupleType[]"
        }
    },
    Array = { context ->
        val model = context.constrainedModel
        val isUnique = (model.originalInput as? Map<*, *>)?.get("uniqueItems") == true
        when {
            context.options.collectionType == JavaCollectionType.LIST && !isUnique -> {
                context.dependencyManager.addDependency("import java.util.List;")
                "List<${model.valueModel.type}>"
            }
            isUnique -> {
                context.dependencyManager.addDependency("import java.util.Set;")
                "Set<${model.valueModel.type}>"
            }
            else -> "${model.valueModel.type}[]"
        }
    },
    Enum = { context ->
        val model = context.constrainedModel
        val uniqueTypes = model.values.map { fromEnumValueToType(it, model.options.format) }.distinct()
        //Enums cannot handle union types, default to a loose type
        // an empty enum renders `undefined` upstream
        if (uniqueTypes.size > 1) interpretUnionValueType(uniqueTypes) else uniqueTypes.firstOrNull() ?: "Object"
    },
    Union = { context ->
        //We only have partial strong typed support for union models
        //Use object if the union includes built-in Java types
        if (unionIncludesBuiltInTypes(context.constrainedModel)) "Object" else context.constrainedModel.name
    },
    Dictionary = { context ->
        val model = context.constrainedModel
        //Limitations to Java is that maps cannot have specific value types...
        if (model.value.type == "int") {
            model.value.type = "Integer"
        }
        context.dependencyManager.addDependency("import java.util.Map;")
        "Map<${model.key.type}, ${model.value.type}>"
    },
)

public val JavaDefaultConstraints: JavaConstraints = Constraints(
    enumKey = javaEnumKeyConstraint(),
    enumValue = javaEnumValueConstraint(),
    modelName = javaModelNameConstraint(),
    propertyKey = javaPropertyKeyConstraint(),
    constant = javaConstantConstraint(),
)
