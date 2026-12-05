package com.asyncapi.kmp.modelina.testing

import com.asyncapi.kmp.modelina.metamodel.JsPropsObject

// Port of test/TestUtils/GeneralUtils.ts (`removeEmptyPropertiesFromObjects`; `execCommand` not needed).

/**
 * Ensure object does not contain undefined properties when matching outputs
 * (objects = mutable Map or [JsPropsObject]; arrays = List, recursed but never shrunk).
 */
internal fun removeEmptyPropertiesFromObjects(obj: Any?): Any? {
    @Suppress("UNCHECKED_CAST")
    val props: MutableMap<Any?, Any?> = when (obj) {
        is JsPropsObject -> obj.props as MutableMap<Any?, Any?>
        is MutableMap<*, *> -> obj as MutableMap<Any?, Any?>
        is List<*> -> {
            obj.forEach { removeEmptyPropertiesFromObjects(it) }
            return obj
        }
        else -> return obj
    }
    for (key in props.keys.toList()) {
        val value = props[key]
        if (value is JsPropsObject || value is Map<*, *> || value is List<*>) {
            removeEmptyPropertiesFromObjects(value)
            if (keyCount(value) == 0) {
                props.remove(key)
            }
        }
        // (`obj[key] === undefined` -> delete: absent keys only, JS null is kept)
    }
    return obj
}

private fun keyCount(value: Any?): Int = when (value) {
    is JsPropsObject -> value.props.size
    is Map<*, *> -> value.size
    is List<*> -> value.size
    else -> 0
}
