package com.asyncapi.kmp.modelina.metamodel

/**
 * JSON Draft7Schema Draft 7 model
 *
 * JS class instance with arbitrary own props ([JsPropsObject]).
 */
public class Draft7Schema : JsPropsObject() {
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
    /** `(Draft7Schema | boolean)[]` */
    public var allOf: MutableList<Any>? by jsProp("allOf")
    /** `(Draft7Schema | boolean)[]` */
    public var oneOf: MutableList<Any>? by jsProp("oneOf")
    /** `(Draft7Schema | boolean)[]` */
    public var anyOf: MutableList<Any>? by jsProp("anyOf")
    /** `Draft7Schema | boolean` */
    public var not: Any? by jsProp("not")
    /** `Draft7Schema | boolean | string[]` values. */
    public var dependencies: MutableMap<String, Any?>? by jsProp("dependencies")
    public var format: String? by jsProp("format")
    /** `Draft7Schema | boolean` values. */
    public var definitions: MutableMap<String, Any>? by jsProp("definitions")
    public var description: String? by jsProp("description")
    public var default: Any? by jsProp("default")
    /** `string | string[]` */
    public var type: Any? by jsProp("type")
    public var enum: MutableList<Any?>? by jsProp("enum")
    /** `Draft7Schema | Draft7Schema[] | boolean` */
    public var items: Any? by jsProp("items")
    /** `Draft7Schema | boolean` values. */
    public var properties: MutableMap<String, Any>? by jsProp("properties")
    /** `Draft7Schema | boolean` */
    public var additionalProperties: Any? by jsProp("additionalProperties")
    /** `Draft7Schema | boolean` values. */
    public var patternProperties: MutableMap<String, Any>? by jsProp("patternProperties")
    public var `$ref`: String? by jsProp("\$ref")
    public var required: MutableList<String>? by jsProp("required")
    /** `Draft7Schema | boolean` */
    public var additionalItems: Any? by jsProp("additionalItems")

    //Draft 6 modifications
    public var exclusiveMaximum: Number? by jsProp("exclusiveMaximum")
    public var exclusiveMinimum: Number? by jsProp("exclusiveMinimum")
    //Draft 6 replacements
    public var `$id`: String? by jsProp("\$id") //Replaces 'id'
    //Draft 6 additions
    /** `Draft7Schema | boolean` */
    public var contains: Any? by jsProp("contains")
    public var const: Any? by jsProp("const")
    /** `Draft7Schema | boolean` */
    public var propertyNames: Any? by jsProp("propertyNames")
    public var examples: MutableList<Any?>? by jsProp("examples")

    //Draft 7 additions
    public var `$comment`: String? by jsProp("\$comment")
    /** `Draft7Schema | boolean` */
    public var `if`: Any? by jsProp("if")
    /** `Draft7Schema | boolean` */
    public var then: Any? by jsProp("then")
    /** `Draft7Schema | boolean` */
    public var `else`: Any? by jsProp("else")
    public var readOnly: Boolean? by jsProp("readOnly")
    public var writeOnly: Boolean? by jsProp("writeOnly")
    public var contentEncoding: String? by jsProp("contentEncoding")
    public var contentMediaType: String? by jsProp("contentMediaType")

    public companion object {
        /**
         * Takes a deep copy of the input object and converts it to an instance of Draft7Schema.
         *
         * @param object
         */
        public fun toSchema(`object`: Any?): Draft7Schema {
            val convertedSchema = internalToSchema(`object`, ::Draft7Schema, VALUE_PROPS, OBJECT_PROPS)
            if (convertedSchema is Draft7Schema) {
                return convertedSchema
            }
            throw Exception("Could not convert input to expected copy of Draft7Schema")
        }

        private val VALUE_PROPS = setOf("default", "examples", "const", "enum")
        private val OBJECT_PROPS = setOf("properties", "patternProperties", "definitions", "dependencies")
    }
}
