package com.asyncapi.kmp.modelina.interpreter

import com.asyncapi.kmp.modelina.jscompat.jsNumberToString
import com.asyncapi.kmp.modelina.jscompat.jsOr
import com.asyncapi.kmp.modelina.jscompat.jsTruthy
import com.asyncapi.kmp.modelina.metamodel.CommonModel
import com.asyncapi.kmp.modelina.metamodel.isJsObject
import com.asyncapi.kmp.modelina.metamodel.typeIncludes
import com.asyncapi.kmp.modelina.metamodel.jsGet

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
        if (type is List<*> && type.size == 7) {
            return false
        }
        // QUIRK Q9 (fixed): string type -> equality, upstream substring (`'xobjecty'.includes('object')`)
        return typeIncludes(type, "object")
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
 * Find the name for simplified version of schema
 *
 * @param schema to find the name (map-contract `Map`, [com.asyncapi.kmp.modelina.metamodel.JsPropsObject] or `boolean`)
 */
internal fun interpretName(schema: Any?): String? {
    if (jsTruthy(schema) && isJsObject(schema)) {
        val name = jsOr(jsOr(jsGet(schema, "title")) { jsGet(schema, "\$id") }) { jsGet(schema, "x-modelgen-inferred-name") }
        // TS says `string | undefined`; a truthy non-string (e.g. numeric title) is returned as is upstream
        return when (name) {
            null -> null
            is String -> name
            is Number -> jsNumberToString(name)
            is Boolean -> name.toString()
            else -> throw IllegalArgumentException("interpretName: non-string name")
        }
    }
    return null
}
