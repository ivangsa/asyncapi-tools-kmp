package com.asyncapi.kmp.modelina.metamodel

/**
 * JSON Draft 6 schema model
 *
 * JS class instance with arbitrary own props ([JsPropsObject]).
 */
public class Draft6Schema : JsPropsObject() {
    public var `$schema`: String? by jsProp("\$schema")
    public var title: String? by jsProp("title")
    public var multipleOf: Number? by jsProp("multipleOf")
    public var maximum: Number? by jsProp("maximum")
    public var minimum: Number? by jsProp("minimum")
    public var maxLength: Number? by jsProp("maxLength")
    public var minLength: Number? by jsProp("minLength")
    public var pattern: String? by jsProp("pattern")
    public var maxItems: Number? by jsProp("maxItems")
    public var minItems: Number? by jsProp("minItems")
    public var uniqueItems: Boolean? by jsProp("uniqueItems")
    public var maxProperties: Number? by jsProp("maxProperties")
    public var minProperties: Number? by jsProp("minProperties")
    /** `(Draft6Schema | boolean)[]` */
    public var allOf: MutableList<Any>? by jsProp("allOf")
    /** `(Draft6Schema | boolean)[]` */
    public var oneOf: MutableList<Any>? by jsProp("oneOf")
    /** `(Draft6Schema | boolean)[]` */
    public var anyOf: MutableList<Any>? by jsProp("anyOf")
    /** `Draft6Schema | boolean` */
    public var not: Any? by jsProp("not")
    /** `Draft6Schema | boolean | string[]` values. */
    public var dependencies: MutableMap<String, Any?>? by jsProp("dependencies")
    public var format: String? by jsProp("format")
    /** `Draft6Schema | boolean` values. */
    public var definitions: MutableMap<String, Any>? by jsProp("definitions")
    public var description: String? by jsProp("description")
    public var default: Any? by jsProp("default")
    /** `string | string[]` */
    public var type: Any? by jsProp("type")
    public var enum: MutableList<Any?>? by jsProp("enum")
    /** `Draft6Schema | Draft6Schema[] | boolean` */
    public var items: Any? by jsProp("items")
    /** `Draft6Schema | boolean` values. */
    public var properties: MutableMap<String, Any>? by jsProp("properties")
    /** `Draft6Schema | boolean` */
    public var additionalProperties: Any? by jsProp("additionalProperties")
    /** `Draft6Schema | boolean` values. */
    public var patternProperties: MutableMap<String, Any>? by jsProp("patternProperties")
    public var `$ref`: String? by jsProp("\$ref")
    public var required: MutableList<String>? by jsProp("required")
    /** `Draft6Schema | boolean` */
    public var additionalItems: Any? by jsProp("additionalItems")

    //Draft 6 modifications
    public var exclusiveMaximum: Number? by jsProp("exclusiveMaximum")
    public var exclusiveMinimum: Number? by jsProp("exclusiveMinimum")
    //Draft 6 replacements
    public var `$id`: String? by jsProp("\$id") //Replaces 'id'
    //Draft 6 additions
    /** `Draft6Schema | boolean` */
    public var contains: Any? by jsProp("contains")
    public var const: Any? by jsProp("const")
    /** `Draft6Schema | boolean` */
    public var propertyNames: Any? by jsProp("propertyNames")
    public var examples: MutableList<Any?>? by jsProp("examples")

    public companion object {
        /**
         * Takes a deep copy of the input object and converts it to an instance of Draft6Schema.
         *
         * @param object
         */
        public fun toSchema(`object`: Any?): Draft6Schema {
            val convertedSchema = internalToSchema(`object`, ::Draft6Schema, VALUE_PROPS, OBJECT_PROPS)
            if (convertedSchema is Draft6Schema) {
                return convertedSchema
            }
            throw Exception("Could not convert input to expected copy of Draft6Schema")
        }

        private val VALUE_PROPS = setOf("default", "examples", "const", "enum")
        private val OBJECT_PROPS = setOf("properties", "patternProperties", "definitions", "dependencies")
    }
}
