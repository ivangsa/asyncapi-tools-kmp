package com.asyncapi.kmp.modelina.util

// Port of `utils/Partials.ts`.
// `DeepPartial<T>` (TS mapped type) has no Kotlin equivalent: values are plain JS-like objects
// (map-contract model: Map = plain object, List = array, null = JS null, absent key = undefined).

/**
 * Return true or false based on whether the input object is a regular object or a class.
 * Kotlin: Map/List/primitives/functions are not class instances; any other object is.
 */
private fun isClass(obj: Any?): Boolean {
    // QUIRK Q6 upstream reads `obj.constructor` unguarded: TypeError on null/undefined partial values.
    if (obj == null) throw IllegalArgumentException("Cannot read properties of null (reading 'constructor')")
    return when (obj) {
        is Map<*, *>, is List<*>, is String, is Number, is Boolean, is Function<*> -> false
        else -> true
    }
}

/** JS truthiness of `if (prop)`. */
private fun isTruthy(value: Any?): Boolean = when (value) {
    null -> false
    is Boolean -> value
    is String -> value.isNotEmpty()
    is Double -> !(value == 0.0 || value.isNaN())
    is Float -> !(value == 0.0f || value.isNaN())
    is Number -> value.toLong() != 0L
    else -> true
}

/** `Object.assign({}, value)` for the supported value model. */
private fun assignToNewObject(value: Any?): MutableMap<String, Any?> {
    val target = LinkedHashMap<String, Any?>()
    when (value) {
        is Map<*, *> -> value.forEach { (k, v) -> target[k.toString()] = v }
        is String -> value.forEachIndexed { i, c -> target[i.toString()] = c.toString() }
        // null/primitives: no own enumerable props. Class instances: Kotlin cannot enumerate own props.
        else -> {}
    }
    return target
}

/** `[...value]` (spread of an iterable). */
private fun spread(value: Any?): List<Any?> = when (value) {
    is List<*> -> value
    is String -> value.map { it.toString() }
    else -> throw IllegalArgumentException("$value is not iterable")
}

/**
 * Merge a non optional value with custom optional values to form a full value that has all properties sat.
 */
internal fun mergePartialAndDefault(
    defaultNonOptional: Map<String, Any?>,
    customOptional: Map<String, Any?>? = null,
): MutableMap<String, Any?> {
    if (customOptional == null) {
        return assignToNewObject(defaultNonOptional)
    }
    // create a new object
    val target = assignToNewObject(defaultNonOptional)

    // deep merge the object into the target object
    for ((propName, prop) in customOptional) {
        // typeof prop === 'object' (null included) && target[propName] !== undefined
        val isObjectOrClass = (prop == null || (prop !is String && prop !is Number && prop !is Boolean && prop !is Function<*>)) &&
            target.containsKey(propName)
        val isRegularObject = !isClass(prop)
        val isArray = prop is List<*>
        if (isArray) {
            // merge array into target with a new array instance so we dont touch the default value
            val current = target[propName]
            target[propName] = ArrayList<Any?>().apply {
                addAll(if (current == null) emptyList() else spread(current))
                addAll(prop as List<*>)
            }
        } else if (isObjectOrClass && isRegularObject) {
            target[propName] = mergePartialAndDefault(assignToNewObject(target[propName]), prop as Map<String, Any?>)
        } else if (isTruthy(prop)) {
            // QUIRK Q7 falsy partial values (false, 0, "") never override the default.
            target[propName] = prop
        }
    }

    return target
}
