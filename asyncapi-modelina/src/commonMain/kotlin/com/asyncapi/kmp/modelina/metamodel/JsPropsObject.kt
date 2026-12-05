package com.asyncapi.kmp.modelina.metamodel

import com.asyncapi.kmp.modelina.util.IdentityMap
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

/**
 * JS class instance with arbitrary own properties (CommonModel, Draft4/6/7Schema, ...).
 *
 * [props] holds them in insertion order (like `Object.entries`). Absent key = JS `undefined`; key with
 * `null` = JS `null`. Typed accessors of subclasses are views over [props] (unchecked, like TS types);
 * setting `null` through them removes the key.
 * Graph node: may be shared/cyclic, identity semantics only (no equals/hashCode/toString, rule 7).
 */
public abstract class JsPropsObject internal constructor() {
    /** Own enumerable properties, insertion-ordered. */
    public val props: MutableMap<String, Any?> = LinkedHashMap()

    public operator fun get(name: String): Any? = props[name]
    public operator fun set(name: String, value: Any?) {
        props[name] = value
    }
    public fun has(name: String): Boolean = props.containsKey(name)
}

/** Typed accessor over [JsPropsObject.props]; setting `null` removes the key. */
internal fun <T> jsProp(name: String): ReadWriteProperty<JsPropsObject, T?> =
    object : ReadWriteProperty<JsPropsObject, T?> {
        @Suppress("UNCHECKED_CAST")
        override fun getValue(thisRef: JsPropsObject, property: KProperty<*>): T? = thisRef.props[name] as T?
        override fun setValue(thisRef: JsPropsObject, property: KProperty<*>, value: T?) {
            if (value == null) thisRef.props.remove(name) else thisRef.props[name] = value
        }
    }

/** JS `typeof value === 'object' && value !== null` over map-contract values / [JsPropsObject]. */
internal fun isJsObject(value: Any?): Boolean = value is Map<*, *> || value is List<*> || value is JsPropsObject

/** JS `Object.entries(value)` for map-contract values / [JsPropsObject]. */
internal fun objectEntries(value: Any?): List<Pair<String, Any?>> = when (value) {
    // upstream throws TypeError (`Object.entries(null)`)
    null -> throw Exception("Cannot convert undefined or null to object")
    is Map<*, *> -> value.entries.map { it.key.toString() to it.value }
    is JsPropsObject -> value.props.entries.map { it.key to it.value }
    is List<*> -> value.mapIndexed { i, v -> i.toString() to v }
    is String -> value.mapIndexed { i, c -> i.toString() to c.toString() }
    else -> emptyList()
}

/** JS `obj[key]` for map-contract values / [JsPropsObject]. Kotlin `null` = JS `undefined` or `null`. */
internal fun jsGet(obj: Any?, key: String): Any? = when (obj) {
    is Map<*, *> -> obj[key]
    is JsPropsObject -> obj.props[key]
    is List<*> -> key.toIntOrNull()?.takeIf { it.toString() == key }?.let { obj.getOrNull(it) }
    is String -> key.toIntOrNull()?.takeIf { it.toString() == key }?.let { obj.getOrNull(it)?.toString() }
    else -> null
}

/** JS `key in obj` (own props only) for map-contract values / [JsPropsObject]. */
internal fun jsHas(obj: Any?, key: String): Boolean = when (obj) {
    is Map<*, *> -> obj.containsKey(key)
    is JsPropsObject -> obj.props.containsKey(key)
    else -> false
}

/**
 * Shared `internalToSchema` of CommonModel / Draft4/6/7Schema: deep copy of [obj] into instances of [T].
 * Objects = map-contract Map or any [JsPropsObject]; arrays = List.
 *
 * @param valueProps properties saved as is (`any` typed: default, enum, const...)
 * @param objectProps properties that are a basic object of schemas (properties, definitions...)
 */
internal fun <T : JsPropsObject> internalToSchema(
    obj: Any?,
    create: () -> T,
    valueProps: Set<String>,
    objectProps: Set<String>,
    seenSchemas: IdentityMap<Any, T> = IdentityMap(),
): Any? {
    // if primitive types return as is
    if (obj == null || !isJsObject(obj)) {
        return obj
    }

    seenSchemas[obj]?.let { return it }

    if (obj is List<*>) {
        val copy = ArrayList<Any?>(obj.size)
        for (item in obj) {
            copy.add(internalToSchema(item, create, valueProps, objectProps, seenSchemas))
        }
        return copy
    }
    //Nothing else left then to create an object
    val schema = create()
    seenSchemas[obj] = schema
    for ((propName, prop) in objectEntries(obj)) {
        // (`prop === undefined` -> continue: absent keys are not iterated)
        var copyProp: Any? = prop
        // Ignore value properties (those with `any` type) as they should be saved as is regardless of value
        if (propName !in valueProps) {
            // Special cases are properties that should be a basic object
            if (propName in objectProps) {
                // QUIRK Q4 (fixed): `null` kept as is; upstream throws TypeError (`Object.entries(null)`).
                if (prop != null) {
                    val copyMap = LinkedHashMap<String, Any?>()
                    for ((propName2, prop2) in objectEntries(prop)) {
                        copyMap[propName2] = internalToSchema(prop2, create, valueProps, objectProps, seenSchemas)
                    }
                    copyProp = copyMap
                }
            } else {
                copyProp = internalToSchema(prop, create, valueProps, objectProps, seenSchemas)
            }
        }
        schema.props[propName] = copyProp
    }
    return schema
}
