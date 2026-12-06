package com.asyncapi.kmp.parser

/**
 * Avro 1.8.2/1.9.0 schema → JSON Schema, as avro-schema-parser (D4).
 *
 * Named records get `x-parser-schema-id` = their (upstream) fully qualified name. Named types are resolved
 * by name everywhere (fields, unions, array items, map values), recursive records become cyclic graphs (Q19).
 * Converted schemas are fresh maps; the input is not modified.
 *
 * Upstream: avro-schema-parser `src/index.ts` (`avroToJsonSchema`).
 */
internal class AvroToJsonSchema private constructor() {
    /** Named type → converted schema, keyed like upstream (`namespace.name`, no namespace inheritance). */
    private val namedTypes = mutableMapOf<String, MutableMap<String, Any?>>()

    private fun convert(avro: Any?): MutableMap<String, Any?> {
        if (avro is List<*>) return union(avro)
        val definition = avro as? Map<*, *>
        val type: Any? = definition?.get("type")?.takeUnless { it == "" || it == false } ?: avro
        reference(avro, type)?.let { return it }

        val schema = linkedMapOf<String, Any?>()
        TYPE_MAPPINGS[type]?.let { schema["type"] = it }
        when (type) {
            "int" -> {
                schema["minimum"] = INT_MIN
                schema["maximum"] = INT_MAX
            }
            "long" -> {
                schema["minimum"] = LONG_MIN
                schema["maximum"] = LONG_MAX
            }
            "bytes" -> schema["pattern"] = BYTES_PATTERN
            "fixed" -> {
                schema["pattern"] = BYTES_PATTERN
                definition?.get("size")?.let {
                    schema["minLength"] = it
                    schema["maxLength"] = it
                }
            }
            "map" -> schema["additionalProperties"] = convertNamed(definition?.get("values"))
            "array" -> schema["items"] = convertNamed(definition?.get("items"))
            "enum" -> definition?.get("symbols")?.let { schema["enum"] = (it as? List<*>)?.toList() ?: it }
            "float", "double" -> schema["format"] = type
            "record" -> record(requireNotNull(definition), schema)
        }
        commonAttributes(definition, schema, typeId = true)
        additionalAttributes(type, definition, schema)
        return schema
    }

    /**
     * A named type used by name: a string (`"com.example.Address"`) or `{"type": "com.example.Address"}`.
     * QUIRK Q19 (fixed): upstream resolves names only as direct record field types; elsewhere they become `{}`.
     */
    private fun reference(avro: Any?, type: Any?): MutableMap<String, Any?>? {
        if (type !is String || type in PRIMITIVE_AND_COMPLEX_TYPES) return null
        return namedTypes[type] ?: (avro as? Map<*, *>)?.let { fullName(it) }?.let(namedTypes::get)
    }

    /** Converts and remembers a named definition, as upstream does for fields and union members. */
    private fun convertNamed(avro: Any?): MutableMap<String, Any?> {
        val schema = convert(avro)
        (avro as? Map<*, *>)?.let { fullName(it) }?.let { namedTypes[it] = schema }
        return schema
    }

    private fun record(definition: Map<*, *>, schema: MutableMap<String, Any?>) {
        // Registered before its fields so recursive references resolve (Q19).
        fullName(definition)?.let { namedTypes[it] = schema }
        val fields = definition["fields"] as? List<*>
            ?: throw IllegalArgumentException("Avro record ${fullName(definition) ?: ""} has no fields")
        val properties = linkedMapOf<String, Any?>()
        fields.forEach { item ->
            val field = item as? Map<*, *> ?: throw IllegalArgumentException("Avro record field must be an object")
            val name = field["name"]
            val fieldType = field["type"]
            val referenced = (fieldType as? String)?.let(namedTypes::get)
            if (referenced != null) {
                properties[name.toString()] = referenced
                // QUIRK Q21 (fixed): upstream reads `default` of the referenced type, not of the field.
                if (isRequired(field)) addRequired(schema, name)
            } else {
                val property = convertNamed(fieldType)
                if (isRequired(field)) addRequired(schema, name)
                // QUIRK Q23 (kept): field doc/default land on the (possibly shared) named type schema.
                commonAttributes(field, property, typeId = false)
                additionalAttributes(fieldType, field, property)
                properties[name.toString()] = property
            }
        }
        schema["properties"] = properties
    }

    private fun union(members: List<*>): MutableMap<String, Any?> {
        val oneOf = mutableListOf<Any?>()
        var nullSchema: MutableMap<String, Any?>? = null
        members.forEach { member ->
            val schema = convert(member)
            val memberType = (member as? Map<*, *>)?.get("type") ?: member
            if (memberType == "null") {
                nullSchema = schema
            } else {
                oneOf += schema
                (member as? Map<*, *>)?.let { fullName(it) }?.let { namedTypes[it] = schema }
            }
        }
        // Non-null branches first (preferred for examples), null last.
        nullSchema?.let { oneOf += it }
        return linkedMapOf("oneOf" to oneOf)
    }

    private fun commonAttributes(definition: Map<*, *>?, schema: MutableMap<String, Any?>, typeId: Boolean) {
        if (definition == null) return
        (definition["doc"] as? String)?.takeIf { it.isNotEmpty() }?.let { schema["description"] = it }
        if ("default" in definition) schema["default"] = definition["default"]
        // QUIRK Q22 (fixed): upstream also derives an id from a *field* name matching a named type.
        if (typeId) fullName(definition)?.takeIf { it in namedTypes }?.let { schema[X_PARSER_SCHEMA_ID] = it }
    }

    private fun additionalAttributes(typeInput: Any?, definition: Map<*, *>?, schemaInput: MutableMap<String, Any?>) {
        if (definition == null) return
        var type = typeInput
        var schema = schemaInput
        // Unions: attributes go to the first non-null branch.
        if (typeInput is List<*> && typeInput.isNotEmpty()) {
            type = typeInput[if (typeInput.size > 1 && typeInput[0] == "null") 1 else 0]
            ((schema["oneOf"] as? List<*>)?.firstOrNull() as? Map<*, *>)?.let { schema = it.asMutableStringMap()!! }
        }

        if ("example" in definition && schema["examples"] == null && type !is List<*>) {
            val example = definition["example"]
            schema["examples"] = listOf(
                when (type) {
                    // QUIRK Q20 (fixed): upstream maps a boolean `true` example to `false` (`example === 'true'`).
                    "boolean" -> example == true || example == "true"
                    "int" -> parseIntExample(example)
                    else -> example
                },
            )
        }

        fun copy(vararg names: String) = names.forEach { name ->
            if (name !in definition) return@forEach
            val value = definition[name]
            val coherent = when (name) {
                "minLength", "maxLength" -> value is Number && value.toDouble() > -1
                "multipleOf" -> value is Number && value.toDouble() > 0
                else -> true
            }
            if (coherent) schema[name] = value
        }
        when (type) {
            "int", "long", "float", "double" -> copy("minimum", "maximum", "exclusiveMinimum", "exclusiveMaximum", "multipleOf")
            "string" -> {
                (definition["logicalType"] as? String)?.takeIf { it.isNotEmpty() }?.let { schema["format"] = it }
                copy("pattern", "minLength", "maxLength")
            }
            "array" -> copy("minItems", "maxItems", "uniqueItems")
        }
    }

    companion object {
        /** Converts one Avro schema (fresh named-type scope per call). */
        fun convert(avro: Any?): MutableMap<String, Any?> = AvroToJsonSchema().convert(avro)

        val MIME_TYPES = setOf(
            "application/vnd.apache.avro;version=1.9.0",
            "application/vnd.apache.avro+json;version=1.9.0",
            "application/vnd.apache.avro+yaml;version=1.9.0",
            "application/vnd.apache.avro;version=1.8.2",
            "application/vnd.apache.avro+json;version=1.8.2",
            "application/vnd.apache.avro+yaml;version=1.8.2",
        )

        private const val BYTES_PATTERN = "^[\u0000-ÿ]*$"
        private const val INT_MIN = -2147483648L
        private const val INT_MAX = 2147483647L
        // JS numbers: Math.pow(-2, 63) and Math.pow(2, 63) - 1 (= 2^63) are doubles.
        private const val LONG_MIN = -9.223372036854775808E18
        private const val LONG_MAX = 9.223372036854775808E18

        private val TYPE_MAPPINGS: Map<Any?, String> = mapOf(
            "null" to "null",
            "boolean" to "boolean",
            "int" to "integer",
            "long" to "integer",
            "float" to "number",
            "double" to "number",
            "bytes" to "string",
            "string" to "string",
            "fixed" to "string",
            "map" to "object",
            "array" to "array",
            "enum" to "string",
            "record" to "object",
            "uuid" to "string",
        )
        private val PRIMITIVE_AND_COMPLEX_TYPES = TYPE_MAPPINGS.keys

        /** Upstream `getFullyQualifiedName`: `namespace.name` or `name`. */
        private fun fullName(definition: Map<*, *>): String? {
            val name = (definition["name"] as? String)?.ifEmpty { null } ?: return null
            val namespace = (definition["namespace"] as? String)?.ifEmpty { null }
            return if (namespace != null) "$namespace.$name" else name
        }

        /** Required unless the field is a union with `null` or has a default. */
        private fun isRequired(field: Map<*, *>): Boolean {
            val type = field["type"]
            return !(type is List<*> && "null" in type) && "default" !in field
        }

        @Suppress("UNCHECKED_CAST")
        private fun addRequired(schema: MutableMap<String, Any?>, name: Any?) {
            val required = schema.getOrPut("required") { mutableListOf<Any?>() } as MutableList<Any?>
            required += name
        }

        /** JS `parseInt(example, 10)`: integer prefix of the decimal text, else NaN. */
        private fun parseIntExample(example: Any?): Any {
            val text = when (example) {
                is Long, is Int -> return (example as Number).toLong()
                is Double -> if (example.isFinite() && kotlin.math.abs(example) < 1e21) return example.toLong() else example.toString()
                else -> example.toString()
            }
            return Regex("""^\s*([+-]?\d+)""").find(text)?.groupValues?.get(1)?.toLongOrNull() ?: Double.NaN
        }
    }
}
