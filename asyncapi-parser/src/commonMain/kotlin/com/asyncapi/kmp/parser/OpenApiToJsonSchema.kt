package com.asyncapi.kmp.parser

/**
 * OpenAPI 3.0 Schema Object → JSON Schema, as openapi-schema-parser (D4) with its
 * `@openapi-contrib/openapi-schema-to-json-schema` 3.2.0 options (`keepNotSupported`: discriminator, readOnly,
 * writeOnly, deprecated, xml, example; strict types; no pattern properties, no date → date-time).
 *
 * Per schema: `nullable: true` → `[type, "null"]` (and `null` added to `enum`); `format` int32/int64/float/double
 * → `minimum`/`maximum` bounds, `byte` → base64 `pattern`; `required` limited to declared properties, empty
 * `properties`/`required` removed; `nullable`, `externalDocs`, `$schema` removed; `example` → `examples`,
 * `xml` → `x-xml`. Converted schemas are fresh maps (cycles preserved); the input is not modified (Q26).
 *
 * Upstream: openapi-schema-parser `src/index.ts`; `@openapi-contrib/openapi-schema-to-json-schema`
 * `lib/converters/schema.js`.
 */
internal class OpenApiToJsonSchema private constructor() {
    /** Schemas being converted (ancestors), to close cycles instead of recursing forever. */
    private val inProgress = mutableListOf<Pair<Map<*, *>, MutableMap<String, Any?>>>()

    /**
     * [full]: the openapi-schema-to-json-schema conversion (combiners, `items`, `additionalProperties`, `properties`).
     * Otherwise only the openapi-schema-parser aliasing, for schemas upstream reaches only in `iterateSchema`
     * (`patternProperties`, `additionalItems`).
     */
    private fun convert(schema: Map<*, *>, full: Boolean = true): MutableMap<String, Any?> {
        inProgress.firstOrNull { it.first === schema }?.let { return it.second }
        val result = linkedMapOf<String, Any?>()
        schema.forEach { (key, value) -> result[key.toString()] = value }
        inProgress += schema to result

        if (full) {
            STRUCTS.forEach { struct ->
                when (val value = result[struct]) {
                    // QUIRK Q25 (fixed): upstream does not reset its index between combiners, so e.g. a `oneOf` after
                    // an `allOf` of the same or greater length is left unconverted.
                    is List<*> -> result[struct] = value.filterIsInstance<Map<*, *>>().map { convert(it) }
                    is Map<*, *> -> result[struct] = convert(value)
                    null -> result.remove(struct)
                }
            }
            if ("properties" in result) properties(result)
            validateType(result)
            nullable(result)
            format(result)
            NOT_SUPPORTED.forEach { result.remove(it) }
        }
        (if (full) ALIASED_ONLY else ITERATED).forEach { key -> result[key]?.let { result[key] = aliasOnly(key, it) } }
        alias(result)
        inProgress.removeAt(inProgress.lastIndex)
        return result
    }

    /** Copies schemas reached only by `iterateSchema`. QUIRK Q26 (fixed): upstream aliases them in place. */
    private fun aliasOnly(key: String, value: Any): Any = when {
        key in SCHEMA_MAPS -> (value as? Map<*, *>)?.entries?.associateTo(linkedMapOf()) { (k, v) ->
            k.toString() to if (v is Map<*, *>) convert(v, full = false) else v
        } ?: value
        value is Map<*, *> -> convert(value, full = false)
        value is List<*> -> value.map { if (it is Map<*, *>) convert(it, full = false) else it }
        else -> value
    }

    private fun properties(schema: MutableMap<String, Any?>) {
        val properties = linkedMapOf<String, Any?>()
        (schema["properties"] as? Map<*, *>)?.forEach { (key, property) ->
            if (property is Map<*, *>) properties[key.toString()] = convert(property)
        }
        schema["properties"] = properties
        val required = schema["required"]
        if (required is List<*>) {
            val remaining = required.filter { it is String && it in properties }
            if (remaining.isEmpty()) schema.remove("required") else schema["required"] = remaining
        }
        if (properties.isEmpty()) schema.remove("properties")
    }

    private fun validateType(schema: Map<String, Any?>) {
        if ("type" !in schema) return
        val type = schema["type"]
        if (type !in VALID_TYPES) {
            val shown = if (type is String) "\"$type\"" else type.toString()
            throw IllegalArgumentException("Type $shown is not a valid type")
        }
    }

    private fun nullable(schema: MutableMap<String, Any?>) {
        if (schema["type"] == null || schema["nullable"] != true) return
        schema["type"] = listOf(schema["type"], "null")
        val enum = schema["enum"]
        if (enum is List<*> && null !in enum) schema["enum"] = enum + null
    }

    private fun format(schema: MutableMap<String, Any?>) {
        when (schema["format"]) {
            "int32" -> bounds(schema, MIN_INT_32, MAX_INT_32)
            "int64" -> bounds(schema, MIN_INT_64, MAX_INT_64)
            "float" -> bounds(schema, MIN_FLOAT, MAX_FLOAT)
            "double" -> bounds(schema, -Double.MAX_VALUE, Double.MAX_VALUE)
            "byte" -> schema["pattern"] = BYTE_PATTERN
        }
    }

    /** Sets `minimum`/`maximum` when missing (absent, null, false, "", NaN) or beyond the format range. */
    private fun bounds(schema: MutableMap<String, Any?>, min: Number, max: Number) {
        if (needsBound(schema["minimum"]) { it < min.toDouble() }) schema["minimum"] = min
        if (needsBound(schema["maximum"]) { it > max.toDouble() }) schema["maximum"] = max
    }

    private fun needsBound(value: Any?, outOfRange: (Double) -> Boolean): Boolean = when (value) {
        null, false, "" -> true
        is Number -> value.toDouble().let { it.isNaN() || outOfRange(it) }
        else -> false
    }

    /** openapi-schema-parser `iterateSchema`/`aliasProps`: `example` → `examples`, `xml` → `x-xml`, no `$schema`. */
    private fun alias(schema: MutableMap<String, Any?>) {
        // QUIRK Q28 (fixed): upstream renames `xml` only on child schemas, never on the root.
        if ("xml" in schema) {
            schema["x-xml"] = schema["xml"]
            schema.remove("xml")
        }
        if ("example" in schema) {
            schema["examples"] = ((schema["examples"] as? List<*>).orEmpty()) + listOf(schema["example"])
            schema.remove("example")
        }
        schema.remove("\$schema")
    }

    companion object {
        /** Converts one OpenAPI 3.0 schema; throws [IllegalArgumentException] on an invalid `type`. */
        fun convert(schema: Any?): MutableMap<String, Any?> {
            val map = schema as? Map<*, *> ?: throw IllegalArgumentException("OpenAPI schema must be an object")
            return OpenApiToJsonSchema().convert(map)
        }

        val MIME_TYPES = setOf(
            "application/vnd.oai.openapi;version=3.0.0",
            "application/vnd.oai.openapi+json;version=3.0.0",
            "application/vnd.oai.openapi+yaml;version=3.0.0",
        )

        private val STRUCTS = listOf("allOf", "anyOf", "oneOf", "not", "items", "additionalProperties")
        /**
         * Children `iterateSchema` visits. QUIRK Q27 (fixed): upstream iterates `additionalProperties`, `items`,
         * `additionalItems` and `not` as maps of schemas, so their own `example`/`xml`/`$schema` are not aliased.
         */
        private val ITERATED = listOf(
            "properties", "patternProperties", "additionalProperties", "items", "additionalItems", "oneOf", "anyOf", "allOf", "not",
        )
        private val SCHEMA_MAPS = setOf("properties", "patternProperties")
        /** Iterated but not converted (full mode). */
        private val ALIASED_ONLY = listOf("patternProperties", "additionalItems")
        private val NOT_SUPPORTED = listOf("nullable", "externalDocs")
        private val VALID_TYPES = setOf("integer", "number", "string", "boolean", "object", "array", "null")
        private const val BYTE_PATTERN = "^[\\w\\d+\\/=]*$"
        private const val MIN_INT_32 = -2147483648L
        private const val MAX_INT_32 = 2147483647L
        // JS numbers: 0 - 2^63, 2^63 - 1 (= 2^63), 0 - 2^128, 2^128 - 1 (= 2^128).
        private const val MIN_INT_64 = -9.223372036854775808E18
        private const val MAX_INT_64 = 9.223372036854775808E18
        private const val MIN_FLOAT = -3.4028236692093846E38
        private const val MAX_FLOAT = 3.4028236692093846E38
    }
}
