package com.asyncapi.kmp.modelina.metamodel

import com.asyncapi.kmp.modelina.util.IdentityMap
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

/**
 * JSON Draft7Schema Draft 7 model
 *
 * JS class instance with arbitrary own properties: [props] holds them in insertion order (like
 * `Object.entries`). Absent key = JS `undefined`; key with `null` = JS `null`. Typed accessors are views
 * over [props] (unchecked, like TS types); setting `null` through them removes the key.
 */
public class Draft7Schema {
    /** Own enumerable properties, insertion-ordered. */
    public val props: MutableMap<String, Any?> = LinkedHashMap()

    public operator fun get(name: String): Any? = props[name]
    public operator fun set(name: String, value: Any?) {
        props[name] = value
    }
    public fun has(name: String): Boolean = props.containsKey(name)

    public var `$schema`: String? by prop("\$schema")
    public var title: String? by prop("title")
    public var multipleOf: Number? by prop("multipleOf")
    public var maximum: Number? by prop("maximum")
    public var minimum: Number? by prop("minimum")
    public var maxLength: Number? by prop("maxLength")
    public var minLength: Number? by prop("minLength")
    public var pattern: String? by prop("pattern")
    public var maxItems: Number? by prop("maxItems")
    public var minItems: Number? by prop("minItems")
    public var uniqueItems: Boolean? by prop("uniqueItems")
    public var maxProperties: Number? by prop("maxProperties")
    public var minProperties: Number? by prop("minProperties")
    /** `(Draft7Schema | boolean)[]` */
    public var allOf: MutableList<Any>? by prop("allOf")
    /** `(Draft7Schema | boolean)[]` */
    public var oneOf: MutableList<Any>? by prop("oneOf")
    /** `(Draft7Schema | boolean)[]` */
    public var anyOf: MutableList<Any>? by prop("anyOf")
    /** `Draft7Schema | boolean` */
    public var not: Any? by prop("not")
    /** `Draft7Schema | boolean | string[]` values. */
    public var dependencies: MutableMap<String, Any?>? by prop("dependencies")
    public var format: String? by prop("format")
    /** `Draft7Schema | boolean` values. */
    public var definitions: MutableMap<String, Any>? by prop("definitions")
    public var description: String? by prop("description")
    public var default: Any? by prop("default")
    /** `string | string[]` */
    public var type: Any? by prop("type")
    public var enum: MutableList<Any?>? by prop("enum")
    /** `Draft7Schema | Draft7Schema[] | boolean` */
    public var items: Any? by prop("items")
    /** `Draft7Schema | boolean` values. */
    public var properties: MutableMap<String, Any>? by prop("properties")
    /** `Draft7Schema | boolean` */
    public var additionalProperties: Any? by prop("additionalProperties")
    /** `Draft7Schema | boolean` values. */
    public var patternProperties: MutableMap<String, Any>? by prop("patternProperties")
    public var `$ref`: String? by prop("\$ref")
    public var required: MutableList<String>? by prop("required")
    /** `Draft7Schema | boolean` */
    public var additionalItems: Any? by prop("additionalItems")

    //Draft 6 modifications
    public var exclusiveMaximum: Number? by prop("exclusiveMaximum")
    public var exclusiveMinimum: Number? by prop("exclusiveMinimum")
    //Draft 6 replacements
    public var `$id`: String? by prop("\$id") //Replaces 'id'
    //Draft 6 additions
    /** `Draft7Schema | boolean` */
    public var contains: Any? by prop("contains")
    public var const: Any? by prop("const")
    /** `Draft7Schema | boolean` */
    public var propertyNames: Any? by prop("propertyNames")
    public var examples: MutableList<Any?>? by prop("examples")

    //Draft 7 additions
    public var `$comment`: String? by prop("\$comment")
    /** `Draft7Schema | boolean` */
    public var `if`: Any? by prop("if")
    /** `Draft7Schema | boolean` */
    public var then: Any? by prop("then")
    /** `Draft7Schema | boolean` */
    public var `else`: Any? by prop("else")
    public var readOnly: Boolean? by prop("readOnly")
    public var writeOnly: Boolean? by prop("writeOnly")
    public var contentEncoding: String? by prop("contentEncoding")
    public var contentMediaType: String? by prop("contentMediaType")

    public companion object {
        /**
         * Takes a deep copy of the input object and converts it to an instance of Draft7Schema.
         *
         * @param object
         */
        public fun toSchema(`object`: Any?): Draft7Schema {
            val convertedSchema = internalToSchema(`object`)
            if (convertedSchema is Draft7Schema) {
                return convertedSchema
            }
            throw Exception("Could not convert input to expected copy of Draft7Schema")
        }

        // Objects = map-contract Map or Draft7Schema instance; arrays = List.
        private fun internalToSchema(
            `object`: Any?,
            seenSchemas: IdentityMap<Any, Draft7Schema> = IdentityMap(),
        ): Any? {
            // if primitive types return as is
            if (`object` == null || (`object` !is Map<*, *> && `object` !is List<*> && `object` !is Draft7Schema)) {
                return `object`
            }

            seenSchemas[`object`]?.let { return it }

            if (`object` is List<*>) {
                val copy = ArrayList<Any?>(`object`.size)
                for (item in `object`) {
                    copy.add(internalToSchema(item, seenSchemas))
                }
                return copy
            }
            //Nothing else left then to create an object
            val schema = Draft7Schema()
            seenSchemas[`object`] = schema
            for ((propName, prop) in objectEntries(`object`)) {
                var copyProp: Any? = prop

                // Ignore value properties (those with `any` type) as they should be saved as is regardless of value
                if (propName != "default" &&
                    propName != "examples" &&
                    propName != "const" &&
                    propName != "enum"
                ) {
                    // Special cases are properties that should be a basic object
                    if (propName == "properties" ||
                        propName == "patternProperties" ||
                        propName == "definitions" ||
                        propName == "dependencies"
                    ) {
                        val copyMap = LinkedHashMap<String, Any?>()
                        for ((propName2, prop2) in objectEntries(prop)) {
                            copyMap[propName2] = internalToSchema(prop2, seenSchemas)
                        }
                        copyProp = copyMap
                    } else {
                        copyProp = internalToSchema(prop, seenSchemas)
                    }
                }
                schema.props[propName] = copyProp
            }
            return schema
        }

        /** JS `Object.entries(value)` for map-contract values. */
        private fun objectEntries(value: Any?): List<Pair<String, Any?>> = when (value) {
            // QUIRK Q?: `properties: null` (etc.) throws TypeError upstream (`Object.entries(null)`).
            null -> throw Exception("Cannot convert undefined or null to object")
            is Map<*, *> -> value.entries.map { it.key.toString() to it.value }
            is Draft7Schema -> value.props.entries.map { it.key to it.value }
            is List<*> -> value.mapIndexed { i, v -> i.toString() to v }
            is String -> value.mapIndexed { i, c -> i.toString() to c.toString() }
            else -> emptyList()
        }
    }
}

private fun <T> prop(name: String): ReadWriteProperty<Draft7Schema, T?> =
    object : ReadWriteProperty<Draft7Schema, T?> {
        @Suppress("UNCHECKED_CAST")
        override fun getValue(thisRef: Draft7Schema, property: KProperty<*>): T? = thisRef.props[name] as T?
        override fun setValue(thisRef: Draft7Schema, property: KProperty<*>, value: T?) {
            if (value == null) thisRef.props.remove(name) else thisRef.props[name] = value
        }
    }
