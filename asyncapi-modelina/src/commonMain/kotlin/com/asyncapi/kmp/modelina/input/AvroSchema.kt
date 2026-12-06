package com.asyncapi.kmp.modelina.input

/**
 * Read-only view of an Avro schema given as a map-contract value (D21: no schema classes). Only the keywords that
 * [AvroToMetaModel] reads; validation keywords (`example`, `minimum`, ...) of upstream's class are never read.
 *
 * Upstream: src/models/AvroSchema.ts
 *
 * @property raw the schema map; its identity is the cache key of [AvroToMetaModel]
 */
internal class AvroSchema(val raw: Map<*, *>) {
    val name: String? get() = (raw["name"] as? String)?.takeIf { it.isNotEmpty() }

    /** `type` given as a nested schema object. */
    val nestedType: AvroSchema? get() = (raw["type"] as? Map<*, *>)?.let(::AvroSchema)

    /** `type` given as a list (union). */
    val isTypeList: Boolean get() = raw["type"] is List<*>

    /**
     * Type names of `type`: the name itself, or the names in a type list (nested schemas in the list are not
     * names). Empty when `type` is a nested schema or missing.
     */
    val typeNames: List<String>
        get() = when (val type = raw["type"]) {
            is String -> listOf(type)
            is List<*> -> type.filterIsInstance<String>()
            else -> emptyList()
        }

    /** Size of a type list (nested schemas included), 0 otherwise. */
    val typeListSize: Int get() = (raw["type"] as? List<*>)?.size ?: 0

    /** QUIRK Q50 (fixed): upstream `type.includes(x)` is a substring test when `type` is a string. */
    fun hasType(typeName: String): Boolean = typeName in typeNames

    /** `type` is a list containing `"null"`. */
    val isNullable: Boolean get() = isTypeList && hasType("null")

    val symbols: List<*>? get() = raw["symbols"] as? List<*>

    /** Record fields (non-object entries ignored). */
    val fields: List<AvroSchema> get() = (raw["fields"] as? List<*>).orEmpty().filterIsInstance<Map<*, *>>().map(::AvroSchema)

    /** Array item type: a type name, a type list or a nested schema; `null` when missing. */
    val items: Any? get() = raw["items"]

    /** Map value type, like [items]. */
    val values: Any? get() = raw["values"]
}
