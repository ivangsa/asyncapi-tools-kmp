@file:JvmName("CSharpConstrainers")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.csharp

import com.asyncapi.kmp.modelina.constrain.Constraints
import com.asyncapi.kmp.modelina.constrain.TypeMapping
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumValueModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectPropertyModel
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName
import kotlin.math.floor

// Upstream: src/generators/csharp/CSharpConstrainer.ts

/** Optional properties get the nullable suffix `?`; models outside a property are never nullable. */
private fun fullTypeDefinition(typeName: String, partOfProperty: ConstrainedObjectPropertyModel?): String =
    if (partOfProperty?.required ?: true) typeName else "$typeName?"

/** C# type of a constrained enum value (upstream `typeof` switch on the constrained value). */
private fun enumValueType(enumValueModel: ConstrainedEnumValueModel): String = when (val value = enumValueModel.value) {
    is Boolean -> "bool"
    is Number -> value.toDouble().let { if (it.isFinite() && it == floor(it)) "int" else "double" }
    is String -> "string"
    else -> "dynamic"
}

public val CSharpDefaultTypeMapping: CSharpTypeMapping = TypeMapping(
    Object = { fullTypeDefinition(it.constrainedModel.name, it.partOfProperty) },
    Reference = { fullTypeDefinition(it.constrainedModel.name, it.partOfProperty) },
    Any = { fullTypeDefinition("dynamic", it.partOfProperty) },
    Float = { fullTypeDefinition("double", it.partOfProperty) },
    Integer = { context ->
        val type = if (context.constrainedModel.options.format == "int64") "long" else "int"
        fullTypeDefinition(type, context.partOfProperty)
    },
    String = { context ->
        val type = when (context.constrainedModel.options.format) {
            "time" -> "System.TimeSpan"
            "date" -> "System.DateTime"
            "dateTime", "date-time" -> "System.DateTimeOffset"
            "uuid" -> "System.Guid"
            else -> "string"
        }
        fullTypeDefinition(type, context.partOfProperty)
    },
    Boolean = { fullTypeDefinition("bool", it.partOfProperty) },
    Tuple = { context ->
        val tupleTypes = context.constrainedModel.tuple.map { it.value.type }
        fullTypeDefinition("(${tupleTypes.joinToString(", ")})", context.partOfProperty)
    },
    Array = { context ->
        val valueType = context.constrainedModel.valueModel.type
        val type = if (context.options.collectionType == CSharpCollectionType.LIST) "IEnumerable<$valueType>" else "$valueType[]"
        fullTypeDefinition(type, context.partOfProperty)
    },
    Enum = { context ->
        val typesForValues = context.constrainedModel.values.mapTo(LinkedHashSet(), ::enumValueType)
        // If there exist more then 1 unique type, then default to dynamic
        // QUIRK Q61 (fixed): upstream renders `undefined` for an enum without values; ours `dynamic`.
        if (typesForValues.size > 1) "dynamic" else fullTypeDefinition(typesForValues.firstOrNull() ?: "dynamic", context.partOfProperty)
    },
    //Because renderPrivateType( CSharp , partOfProperty) have no notion of unions (and no custom implementation), we have to render it as any value.
    Union = { fullTypeDefinition("dynamic", it.partOfProperty) },
    Dictionary = { context ->
        val model = context.constrainedModel
        fullTypeDefinition("Dictionary<${model.key.type}, ${model.value.type}>", context.partOfProperty)
    },
)

public val CSharpDefaultConstraints: CSharpConstraints = Constraints(
    enumKey = csharpEnumKeyConstraint(),
    enumValue = csharpEnumValueConstraint(),
    modelName = csharpModelNameConstraint(),
    propertyKey = csharpPropertyKeyConstraint(),
    constant = csharpConstantConstraint(),
)
