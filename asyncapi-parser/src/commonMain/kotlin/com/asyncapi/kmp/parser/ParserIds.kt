package com.asyncapi.kmp.parser

internal const val X_PARSER_SCHEMA_ID = "x-parser-schema-id"
internal const val X_PARSER_MESSAGE_NAME = "x-parser-message-name"
internal const val X_PARSER_UNIQUE_OBJECT_ID = "x-parser-unique-object-id"

/**
 * Writes parser-js ids into an effective AsyncAPI 2.x/3.x graph (D2): `x-parser-unique-object-id` (3.x),
 * `x-parser-message-name` and `x-parser-schema-id`, with the same values and `<anonymous-*-N>` counters as parser-js.
 *
 * Walks parser-js model views over the plain graph: the same collections, order and identity checks.
 * In 3.x a parameter is not a schema: parser-js synthesizes a throwaway schema per parameter, so no id is written,
 * but each one still consumes an anonymous counter value (kept for id parity, Q16).
 *
 * Upstream: parser-js `src/custom-operations/anonymous-naming.ts`, `src/custom-operations/apply-unique-ids.ts`,
 * `src/iterator.ts` (`traverseAsyncApiDocument`), `src/models/v2`, `src/models/v3` (`id()`, collections).
 */
internal class ParserIdAssigner(
    private val root: MutableMap<String, Any?>,
    private val major: Int,
) {
    private val v3 get() = major == 3
    private val components = root["components"].asMutableStringMap()

    fun assign() {
        if (v3) applyUniqueIds()
        nameComponentMessages()
        nameDocumentMessages()
        idComponentSchemas()
        if (!v3) {
            idParameterSchemas(components?.get("parameters"))
            mapEntries(root["channels"]).forEach { (_, channel) -> idParameterSchemas(channel["parameters"]) }
        }
        SchemaTraversal().traverseDocument()
    }

    /** Upstream: `apply-unique-ids.ts` (3.x only; parser-js applies it before traits). */
    private fun applyUniqueIds() {
        fun objects(value: Any?) = mapEntries(value).forEach { (key, obj) ->
            if (isBlankId(obj[X_PARSER_UNIQUE_OBJECT_ID])) obj[X_PARSER_UNIQUE_OBJECT_ID] = key
        }
        fun channels(value: Any?) = mapEntries(value).forEach { (key, channel) ->
            if (isBlankId(channel[X_PARSER_UNIQUE_OBJECT_ID])) channel[X_PARSER_UNIQUE_OBJECT_ID] = key
            objects(channel["messages"])
        }
        channels(root["channels"])
        objects(root["operations"])
        if (components != null) {
            objects(components["messages"])
            objects(components["operations"])
            channels(components["channels"])
        }
    }

    private fun nameComponentMessages() {
        mapEntries(components?.get("messages")).forEach { (key, message) ->
            if ("name" in message) return@forEach
            val id = if (v3) key.ifEmpty { null } ?: message[X_PARSER_MESSAGE_NAME] else messageIdV2(message, key)
            if (id != null) message[X_PARSER_MESSAGE_NAME] = id
        }
    }

    private fun nameDocumentMessages() {
        var counter = 0
        documentMessages().forEach { (key, message) ->
            if ("name" in message || X_PARSER_MESSAGE_NAME in message) return@forEach
            val id = if (v3) key.ifEmpty { null } else messageIdV2(message, "")
            message[X_PARSER_MESSAGE_NAME] = id ?: "<anonymous-message-${++counter}>"
        }
    }

    /** `document.messages()`: channel messages (3.x) or operation messages (2.x), distinct by identity. */
    private fun documentMessages(): List<Pair<String, MutableMap<String, Any?>>> {
        val seen = IdentitySet()
        return mapEntries(root["channels"])
            .flatMap { (_, channel) -> channelMessages(channel) }
            .filter { seen.add(it.second) }
    }

    /** `channel.messages()`; keys are the 3.x message ids, 2.x messages have none. */
    private fun channelMessages(channel: Map<String, Any?>): List<Pair<String, MutableMap<String, Any?>>> =
        if (v3) {
            mapEntries(channel["messages"])
        } else {
            listOf("publish", "subscribe").flatMap { action ->
                val message = channel[action].asStringMap()?.get("message").asMutableStringMap()
                    ?: return@flatMap emptyList()
                val oneOf = message["oneOf"] as? List<*>
                (oneOf ?: listOf(message)).mapNotNull { item -> item.asMutableStringMap()?.let { "" to it } }
            }
        }

    private fun messageIdV2(message: Map<String, Any?>, key: String): Any? =
        nonEmptyString(message["messageId"]) ?: key.ifEmpty { null } ?: message[X_PARSER_MESSAGE_NAME]

    private fun idComponentSchemas() {
        mapEntries(components?.get("schemas")).forEach { (key, schema) ->
            val id = schemaId(schema, key)
            if (id != null) schema[X_PARSER_SCHEMA_ID] = id
        }
    }

    /** 2.x only: parameter schemas are real schemas named by the parameter key. */
    private fun idParameterSchemas(parameters: Any?) {
        mapEntries(parameters).forEach { (key, parameter) ->
            val schema = parameter["schema"].asMutableStringMap() ?: return@forEach
            if (schemaId(schema, null) == null) schema[X_PARSER_SCHEMA_ID] = key
        }
    }

    /** `Schema.id()`: `$id`, else the component key, else `x-parser-schema-id`. Read from the inner schema of a 3.x multi-format schema. */
    private fun schemaId(schema: Any?, metaId: String?): Any? {
        val obj = schemaObject(schema).asStringMap() ?: return metaId?.ifEmpty { null }
        return nonEmptyString(obj["\$id"]) ?: metaId?.ifEmpty { null } ?: obj[X_PARSER_SCHEMA_ID]?.takeUnless(::isBlankId)
    }

    /** 3.x multi-format schema `{schemaFormat, schema}` → `schema`; anything else is the schema itself. */
    private fun schemaObject(schema: Any?): Any? {
        if (!v3) return schema
        val inner = schema.asStringMap()?.get("schema")
        return if (inner is Map<*, *>) inner else schema
    }

    /** Upstream: `assignUidToAnonymousSchemas` + `traverseAsyncApiDocument` (all schema types). */
    private inner class SchemaTraversal {
        private var counter = 0
        private val ancestors = IdentitySet()

        fun traverseDocument() {
            mapEntries(root["channels"]).forEach { (_, channel) ->
                parameterSchemas(channel["parameters"])
                channelMessages(channel).forEach { (_, message) -> message(message) }
            }
            if (components == null) return
            mapEntries(components["messages"]).forEach { (_, message) -> message(message) }
            mapValues(components["schemas"]).forEach { (key, schema) -> schema(schema, key) }
            parameterSchemas(components["parameters"])
            mapEntries(components["messageTraits"]).forEach { (_, trait) -> trait["headers"]?.let(::schemaIfPresent) }
        }

        private fun message(message: Map<String, Any?>) {
            message["headers"]?.let(::schemaIfPresent)
            message["payload"]?.let(::schemaIfPresent)
        }

        /** `hasHeaders()`/`hasPayload()` are JS truthiness checks: `false` is absent, `true` is a schema. */
        private fun schemaIfPresent(value: Any) {
            if (value != false) schema(value, null)
        }

        private fun parameterSchemas(parameters: Any?) {
            mapEntries(parameters).forEach { (_, parameter) ->
                if (v3) {
                    // QUIRK Q16 (kept): synthesized `{type: string, ...}` schema, id written into a throwaway copy.
                    counter++
                } else {
                    parameter["schema"]?.takeUnless { it == false }?.let { schema(it, null) }
                }
            }
        }

        private fun schema(node: Any?, metaId: String?) {
            if (node == null) return
            if (node is Map<*, *> && !ancestors.add(node)) return
            val obj = schemaObject(node).asStringMap()
            val types = when (val type = obj?.get("type")) {
                null, "", false -> emptyList()
                is List<*> -> type
                else -> listOf(type)
            }

            nameIfAnonymous(node, obj, metaId)
            if (obj != null) children(obj, types)
            // parser-js runs the naming callback again at END_SCHEMA: schemas that cannot hold an id
            // (booleans) consume a second counter value (QUIRK Q16, kept).
            nameIfAnonymous(node, obj, metaId)
            if (node is Map<*, *>) ancestors.remove(node)
        }

        private fun nameIfAnonymous(node: Any, obj: Map<String, Any?>?, metaId: String?) {
            if (schemaId(node, metaId) != null) return
            counter++
            // QUIRK Q17 (fixed): parser-js writes into `node.schema` whenever that key exists (also 2.x and non-object values).
            obj.asMutableStringMap()?.set(X_PARSER_SCHEMA_ID, "<anonymous-schema-$counter>")
        }

        private fun children(obj: Map<String, Any?>, types: List<*>) {
            // QUIRK Q15 (kept): object/array keywords only under a matching explicit `type`.
            if ("object" in types) {
                mapValues(obj["properties"]).forEach { schema(it.second, null) }
                (obj["additionalProperties"] as? Map<*, *>)?.let { schema(it, null) }
                (obj["propertyNames"] as? Map<*, *>)?.let { schema(it, null) }
                mapValues(obj["patternProperties"]).forEach { schema(it.second, null) }
            }
            if ("array" in types) {
                when (val items = obj["items"]) {
                    is List<*> -> items.forEach { schema(it, null) }
                    is Map<*, *> -> schema(items, null)
                }
                (obj["additionalItems"] as? Map<*, *>)?.let { schema(it, null) }
                (obj["contains"] as? Map<*, *>)?.let { schema(it, null) }
            }
            listOf("oneOf", "anyOf", "allOf").forEach { key ->
                (obj[key] as? List<*>)?.forEach { schema(it, null) }
            }
            listOf("not", "if", "then", "else").forEach { key ->
                (obj[key] as? Map<*, *>)?.let { schema(it, null) }
            }
            mapValues(obj["dependencies"]).forEach { (_, dependency) ->
                if (dependency is Map<*, *> || dependency == true) schema(dependency, null)
            }
            mapValues(obj["definitions"]).forEach { schema(it.second, null) }
        }
    }
}

/** Map entries whose values are objects, in document order. */
private fun mapEntries(value: Any?): List<Pair<String, MutableMap<String, Any?>>> =
    value.asStringMap()?.mapNotNull { (key, child) -> child.asMutableStringMap()?.let { key to it } }.orEmpty()

/** All map entries, whatever the value type. */
private fun mapValues(value: Any?): List<Pair<String, Any?>> =
    value.asStringMap()?.map { (key, child) -> key to child }.orEmpty()

private fun nonEmptyString(value: Any?): String? = (value as? String)?.ifEmpty { null }

/** parser-js tests ids with JS truthiness; ids are strings, so blank = absent, null or "". */
private fun isBlankId(value: Any?): Boolean = value == null || value == ""
