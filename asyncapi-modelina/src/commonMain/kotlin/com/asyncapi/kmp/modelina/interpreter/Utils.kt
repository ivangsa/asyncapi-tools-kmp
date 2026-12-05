package com.asyncapi.kmp.modelina.interpreter

import com.asyncapi.kmp.modelina.metamodel.CommonModel
import com.asyncapi.kmp.modelina.metamodel.TypeSpec

/**
 * Check if CommonModel is an enum
 *
 * @param model
 */
internal fun isEnum(model: CommonModel): Boolean {
    if (model.enum != null) {
        return true
    }
    return false
}

/**
 * Check if CommonModel is a separate model or a simple model.
 * @param model
 */
internal fun isModelObject(model: CommonModel): Boolean {
    val type = model.type
    if (type != null) {
        // If all possible JSON types are defined, don't split it even if it does contain object.
        if (type is TypeSpec.Many && type.names.size == 7) {
            return false
        }
        // QUIRK Q9 (fixed): string type -> equality, upstream substring (`'xobjecty'.includes('object')`)
        return "object" in type
    }
    return false
}

/**
 * Infers the JSON Schema type from value
 *
 * JS `typeof` over map-contract values: Long/Double -> `number` (JSON numbers are never `bigint`, so the
 * upstream `bigint -> integer` branch is unreachable).
 *
 * @param value to infer type of
 */
internal fun inferTypeFromValue(value: Any?): String {
    if (value is List<*>) {
        return "array"
    }
    if (value == null) {
        return "null"
    }
    return when (value) {
        is String -> "string"
        is Number -> "number"
        is Boolean -> "boolean"
        is Function<*> -> "function"
        else -> "object"
    }
}

/**
 * Find the name for simplified version of schema: first non-empty of `title`, `$id`, `x-modelgen-inferred-name`.
 *
 * @param schema map-contract schema (`Map`), `Boolean` or anything else (no name)
 */
internal fun interpretName(schema: Any?): String? {
    val s = schema.asSchema() ?: return null
    return sequenceOf("title", "\$id", "x-modelgen-inferred-name")
        .mapNotNull { s.string(it)?.takeIf { name -> name.isNotEmpty() } }
        .firstOrNull()
}
