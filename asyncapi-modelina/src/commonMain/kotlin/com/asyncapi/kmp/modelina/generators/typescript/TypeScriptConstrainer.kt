@file:JvmName("TypeScriptConstrainers")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.typescript

import com.asyncapi.kmp.modelina.constrain.Constraints
import com.asyncapi.kmp.modelina.constrain.TypeMapping
import com.asyncapi.kmp.modelina.jscompat.jsToString
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedUnionModel
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

// Upstream: src/generators/typescript/TypeScriptConstrainer.ts. `Logger.error` -> `options.logger` (D21).

private fun applyNullable(model: ConstrainedMetaModel, type: String): String =
    if (model.options.isNullable) "$type | null" else type

/** Rendered `const` value of [model], if any (upstream: truthy `options.const?.value`; custom constraints may return any value). */
internal fun constValueOf(model: ConstrainedMetaModel): String? = when (val value = model.options.const?.value) {
    null, false, "" -> null
    is Number -> value.toDouble().let { if (it == 0.0 || it.isNaN()) null else jsToString(value) }
    else -> jsToString(value)
}

public val TypeScriptDefaultTypeMapping: TypeScriptTypeMapping = TypeMapping(
    Object = { it.constrainedModel.name },
    Reference = { it.constrainedModel.name },
    Any = { "any" },
    Float = { applyNullable(it.constrainedModel, "number") },
    Integer = { applyNullable(it.constrainedModel, "number") },
    String = { applyNullable(it.constrainedModel, "string") },
    Boolean = { applyNullable(it.constrainedModel, "boolean") },
    Tuple = { context ->
        val tupleTypes = context.constrainedModel.tuple.map { it.value.type }
        applyNullable(context.constrainedModel, "[${tupleTypes.joinToString(", ")}]")
    },
    Array = { context ->
        val valueModel = context.constrainedModel.valueModel
        val arrayType = if (valueModel is ConstrainedUnionModel) "(${valueModel.type})" else valueModel.type
        applyNullable(context.constrainedModel, "$arrayType[]")
    },
    Enum = { it.constrainedModel.name },
    Union = { context ->
        val unionTypes = context.constrainedModel.union.map { constValueOf(it) ?: it.type }
        applyNullable(context.constrainedModel, unionTypes.joinToString(" | "))
    },
    Dictionary = { context ->
        val model = context.constrainedModel
        //There is some restrictions on what can be used as keys for dictionaries.
        val keyType = if (model.key is ConstrainedUnionModel) {
            context.options.logger.error("Key for dictionary is not allowed to be union type, falling back to any model.")
            "any"
        } else {
            model.key.type
        }
        val valueType = model.value.type
        val dictionaryType = when (context.options.mapType) {
            TsMapType.INDEXED_OBJECT -> "{ [name: $keyType]: $valueType }"
            TsMapType.RECORD -> "Record<$keyType, $valueType>"
            TsMapType.MAP -> "Map<$keyType, $valueType>"
        }
        applyNullable(model, dictionaryType)
    },
)

public val TypeScriptDefaultConstraints: TypeScriptConstraints = Constraints(
    enumKey = typeScriptEnumKeyConstraint(),
    enumValue = typeScriptEnumValueConstraint(),
    modelName = typeScriptModelNameConstraint(),
    propertyKey = typeScriptPropertyKeyConstraint(),
    constant = typeScriptConstantConstraint(),
)
