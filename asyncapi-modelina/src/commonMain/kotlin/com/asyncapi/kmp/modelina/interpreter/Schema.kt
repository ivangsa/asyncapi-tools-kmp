package com.asyncapi.kmp.modelina.interpreter

// Upstream: src/models/Draft4Schema.ts, Draft6Schema.ts, Draft7Schema.ts, AsyncapiV2Schema.ts, SwaggerV2Schema.ts,
// OpenapiV3Schema.ts (as read by src/interpreter/*).
// No schema classes (D21, core-design §1): the interpreter reads map-contract values through this view.
// A schema value is `Schema` (JSON object) or `Boolean`. A keyword with the wrong JSON type reads as absent
// (QUIRK Q4 (obsolete): upstream `Object.entries(null)` TypeError on `properties: null`).

internal typealias Schema = Map<String, Any?>

/** Discriminator keyword shape of a [SchemaDialect]. */
internal enum class Discriminator {
    /** No discriminator keyword (JSON Schema). */
    NONE,

    /** `discriminator: "name"` (AsyncAPI 2 schema, Swagger 2). */
    STRING,

    /** `discriminator: { propertyName: "name" }` (OpenAPI 3). */
    PROPERTY_NAME,
}

/**
 * Schema dialect of one interpreter run: replaces upstream `instanceof Draft4Schema/...` checks (all nodes of a
 * run have the same class upstream, so a per-run dialect is exact). Plain objects match no `instanceof`: [DRAFT7].
 *
 * @property hasConst `const` keyword is interpreted (not draft 4)
 * @property hasIfThenElse `then`/`else` keywords are interpreted (not draft 4/6)
 * @property constAsEnum with a discriminator in context, `const` also becomes the model enum (AsyncAPI/Swagger/OpenAPI)
 */
internal enum class SchemaDialect(
    val hasConst: Boolean,
    val hasIfThenElse: Boolean,
    val discriminator: Discriminator,
    val constAsEnum: Boolean,
) {
    DRAFT4(false, false, Discriminator.NONE, false),
    DRAFT6(true, false, Discriminator.NONE, false),
    DRAFT7(true, true, Discriminator.NONE, false),
    ASYNCAPI(true, true, Discriminator.STRING, true),
    SWAGGER2(true, true, Discriminator.STRING, true),
    OPENAPI3(true, true, Discriminator.PROPERTY_NAME, true),
    ;

    companion object {
        /**
         * Dialect of a JSON Schema document from its root `$schema` (upstream `JsonSchemaInputProcessor.process`):
         * draft-04/06 URIs (with or without `#`), anything else (absent, draft-07, unknown) is [DRAFT7].
         */
        fun ofJsonSchema(input: Any?): SchemaDialect = when ((input as? Map<*, *>)?.get("\$schema")) {
            "http://json-schema.org/draft-04/schema", "http://json-schema.org/draft-04/schema#" -> DRAFT4
            "http://json-schema.org/draft-06/schema", "http://json-schema.org/draft-06/schema#" -> DRAFT6
            else -> DRAFT7
        }
    }
}

/** [this] as a JSON object schema, or null. */
@Suppress("UNCHECKED_CAST")
internal fun Any?.asSchema(): Schema? = this as? Map<String, Any?>

/** A subschema value: JSON object or Boolean; anything else reads as absent. */
private fun Schema.subschema(key: String): Any? = this[key]?.takeIf { it is Map<*, *> || it is Boolean }

private fun Schema.list(key: String): List<Any?>? = this[key] as? List<Any?>

@Suppress("UNCHECKED_CAST")
private fun Schema.map(key: String): Map<String, Any?>? = this[key] as? Map<String, Any?>

internal fun Schema.string(key: String): String? = this[key] as? String

internal val Schema.type: Any? get() = this["type"]
internal val Schema.typeNames: List<String>?
    get() = when (val t = this["type"]) {
        is String -> listOf(t)
        is List<*> -> t.filterIsInstance<String>()
        else -> null
    }
internal val Schema.required: List<String>? get() = list("required")?.filterIsInstance<String>()
internal val Schema.format: String? get() = string("format")
internal val Schema.enum: List<Any?>? get() = list("enum")
internal val Schema.hasConst: Boolean get() = containsKey("const")
internal val Schema.const: Any? get() = this["const"]
internal val Schema.nullable: Boolean get() = this["nullable"] == true

/** `items`: a subschema or a tuple (list of values). */
internal val Schema.items: Any? get() = list("items") ?: subschema("items")
internal val Schema.additionalItems: Any? get() = subschema("additionalItems")
internal val Schema.properties: Map<String, Any?>? get() = map("properties")
internal val Schema.patternProperties: Map<String, Any?>? get() = map("patternProperties")
internal val Schema.additionalProperties: Any? get() = subschema("additionalProperties")
internal val Schema.dependencies: Map<String, Any?>? get() = map("dependencies")
internal val Schema.allOf: List<Any?>? get() = list("allOf")
internal val Schema.oneOf: List<Any?>? get() = list("oneOf")
internal val Schema.anyOf: List<Any?>? get() = list("anyOf")
internal val Schema.not: Any? get() = subschema("not")
internal val Schema.then: Any? get() = subschema("then")
internal val Schema.`else`: Any? get() = subschema("else")
