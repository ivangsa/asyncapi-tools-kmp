package com.asyncapi.kmp.modelina.util

// Port of `utils/Partials.ts`.
// `DeepPartial<T>` (TS mapped type) has no Kotlin equivalent: values are plain JS-like objects
// (map-contract model: Map = plain object, List = array, null = JS null, absent key = undefined).

/**
 * Return true or false based on whether the input object is a regular object or a class.
 * Kotlin: Map/List/primitives/functions are not class instances; any other object is.
 */
private fun isClass(obj: Any?): Boolean {
    // QUIRK Q6 (fixed): upstream reads `obj.constructor` unguarded ⇒ TypeError on null/undefined partial values.
    return when (obj) {
        null -> false
        is Map<*, *>, is List<*>, is String, is Number, is Boolean, is Function<*> -> false
        else -> true
    }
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
        // typeof prop === 'object' && prop !== null && target[propName] !== undefined
        // QUIRK Q6 (fixed): null excluded, so an explicit null overrides the default (upstream: TypeError).
        val isObjectOrClass = prop != null && prop !is String && prop !is Number && prop !is Boolean && prop !is Function<*> &&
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
        } else {
            // QUIRK Q7 (fixed): upstream `else if (prop)` ⇒ falsy partial values (false, 0, "") never override the default.
            // Ours: `prop !== undefined`; every map entry is defined (absent key = undefined).
            target[propName] = prop
        }
    }

    return target
}
