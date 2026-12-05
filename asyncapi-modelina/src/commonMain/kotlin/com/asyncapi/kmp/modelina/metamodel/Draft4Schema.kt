package com.asyncapi.kmp.modelina.metamodel

/**
 * JSON Draft 4 schema model
 *
 * JS class instance with arbitrary own props ([JsPropsObject]).
 */
public class Draft4Schema : JsPropsObject() {
    public var `$schema`: String? by jsProp("\$schema")
    public var title: String? by jsProp("title")
    public var multipleOf: Number? by jsProp("multipleOf")
    public var maximum: Number? by jsProp("maximum")
    public var exclusiveMaximum: Boolean? by jsProp("exclusiveMaximum")
    public var minimum: Number? by jsProp("minimum")
    public var exclusiveMinimum: Boolean? by jsProp("exclusiveMinimum")
    public var maxLength: Number? by jsProp("maxLength")
    public var minLength: Number? by jsProp("minLength")
    public var pattern: String? by jsProp("pattern")
    public var maxItems: Number? by jsProp("maxItems")
    public var minItems: Number? by jsProp("minItems")
    public var uniqueItems: Boolean? by jsProp("uniqueItems")
    public var maxProperties: Number? by jsProp("maxProperties")
    public var minProperties: Number? by jsProp("minProperties")
    public var allOf: MutableList<Draft4Schema>? by jsProp("allOf")
    public var oneOf: MutableList<Draft4Schema>? by jsProp("oneOf")
    public var anyOf: MutableList<Draft4Schema>? by jsProp("anyOf")
    public var not: Draft4Schema? by jsProp("not")
    /** `Draft4Schema | string[]` values. */
    public var dependencies: MutableMap<String, Any?>? by jsProp("dependencies")
    public var format: String? by jsProp("format")
    public var definitions: MutableMap<String, Draft4Schema>? by jsProp("definitions")
    public var description: String? by jsProp("description")
    public var default: Any? by jsProp("default")
    /** `string | string[]` */
    public var type: Any? by jsProp("type")
    public var enum: MutableList<Any?>? by jsProp("enum")
    /** `Draft4Schema | Draft4Schema[]` */
    public var items: Any? by jsProp("items")
    public var properties: MutableMap<String, Draft4Schema>? by jsProp("properties")
    /** `Draft4Schema | boolean` */
    public var additionalProperties: Any? by jsProp("additionalProperties")
    public var patternProperties: MutableMap<String, Draft4Schema>? by jsProp("patternProperties")
    public var `$ref`: String? by jsProp("\$ref")
    public var required: MutableList<String>? by jsProp("required")
    /** `Draft4Schema | boolean` */
    public var additionalItems: Any? by jsProp("additionalItems")

    //Draft 4 additions
    public var id: String? by jsProp("id")

    public companion object {
        /**
         * Takes a deep copy of the input object and converts it to an instance of Draft4Schema.
         *
         * @param object
         */
        public fun toSchema(`object`: Any?): Draft4Schema {
            val convertedSchema = internalToSchema(`object`, ::Draft4Schema, VALUE_PROPS, OBJECT_PROPS)
            if (convertedSchema is Draft4Schema) {
                return convertedSchema
            }
            throw Exception("Could not convert input to expected copy of Draft4Schema")
        }

        private val VALUE_PROPS = setOf("default", "enum")
        private val OBJECT_PROPS = setOf("properties", "patternProperties", "definitions", "dependencies")
    }
}
