package com.asyncapi.kmp.parser.testing

/**
 * Executable `docs/map-contract.md` (D13): violations of the parser → Modelina map contract in an effective
 * AsyncAPI graph produced by `dereference()` + `convertSchemaFormats()` + `assignParserIds()`.
 * Written from the contract text, independently of the parser implementation.
 */
internal object MapContract {
    private const val SCHEMA_ID = "x-parser-schema-id"
    private const val MESSAGE_NAME = "x-parser-message-name"
    private const val ORIGINAL_PAYLOAD = "x-parser-original-payload"
    private val CONVERTED_FORMATS = Regex("""application/vnd\.(apache\.avro|oai\.openapi)(\+json|\+yaml)?;version=.*""")

    fun violations(root: Any?): List<String> {
        val out = mutableListOf<String>()
        shape(root, "", mutableListOf(), out)
        val doc = root as? Map<*, *> ?: return out + "root is not an object"
        val major = (doc["asyncapi"] as? String)?.substringBefore('.')
        if (major != "2" && major != "3") return out + "unsupported asyncapi version ${doc["asyncapi"]}"
        val v3 = major == "3"
        val schemas = SchemaIds(v3, out)
        messages(doc, v3).forEach { (pointer, message) ->
            if (message["name"] == null && message[MESSAGE_NAME] !is String) out += "$pointer: message without name/$MESSAGE_NAME"
            listOf("headers", "payload").forEach { field ->
                message[field]?.let { schemas.check(it, "$pointer/$field") }
            }
            if (!v3) convertedFormat(message, message["schemaFormat"], pointer, out)
        }
        val components = doc["components"] as? Map<*, *>
        (components?.get("schemas") as? Map<*, *>)?.forEach { (key, schema) -> schemas.check(schema, "/components/schemas/$key") }
        (components?.get("messageTraits") as? Map<*, *>)?.forEach { (key, trait) ->
            (trait as? Map<*, *>)?.get("headers")?.let { schemas.check(it, "/components/messageTraits/$key/headers") }
        }
        if (!v3) {
            parameters(doc).forEach { (pointer, parameter) -> parameter["schema"]?.let { schemas.check(it, "$pointer/schema") } }
        }
        schemas.multiFormat.forEach { (pointer, holder) -> convertedFormat(holder, holder["schemaFormat"], pointer, out) }
        schemas.checkUniqueIds()
        return out
    }

    /** Plain JSON values only; `$ref` resolved. */
    private fun shape(value: Any?, pointer: String, ancestors: MutableList<Any>, out: MutableList<String>) {
        when (value) {
            null, is String, is Boolean, is Long, is Double -> Unit
            is Map<*, *> -> {
                if (ancestors.any { it === value }) return
                if (value["\$ref"] is String) out += "$pointer: unresolved \$ref ${value["\$ref"]}"
                ancestors += value
                value.forEach { (k, v) ->
                    if (k !is String) out += "$pointer: non-string key $k"
                    shape(v, "$pointer/$k", ancestors, out)
                }
                ancestors.removeAt(ancestors.lastIndex)
            }
            is List<*> -> {
                if (ancestors.any { it === value }) return
                ancestors += value
                value.forEachIndexed { i, v -> shape(v, "$pointer/$i", ancestors, out) }
                ancestors.removeAt(ancestors.lastIndex)
            }
            else -> out += "$pointer: not a JSON value: ${value::class.simpleName}"
        }
    }

    private fun convertedFormat(holder: Map<*, *>, format: Any?, pointer: String, out: MutableList<String>) {
        if (format is String && CONVERTED_FORMATS.matches(format) && ORIGINAL_PAYLOAD !in holder) {
            out += "$pointer: $format schema not converted"
        }
    }

    private fun messages(doc: Map<*, *>, v3: Boolean): List<Pair<String, Map<*, *>>> = buildList {
        val components = doc["components"] as? Map<*, *>
        (components?.get("messages") as? Map<*, *>)?.forEach { (k, m) -> (m as? Map<*, *>)?.let { add("/components/messages/$k" to it) } }
        (doc["channels"] as? Map<*, *>)?.forEach { (ck, channel) ->
            channel as? Map<*, *> ?: return@forEach
            if (v3) {
                (channel["messages"] as? Map<*, *>)?.forEach { (k, m) -> (m as? Map<*, *>)?.let { add("/channels/$ck/messages/$k" to it) } }
            } else {
                listOf("publish", "subscribe").forEach { action ->
                    val message = (channel[action] as? Map<*, *>)?.get("message") as? Map<*, *> ?: return@forEach
                    val oneOf = message["oneOf"] as? List<*>
                    if (oneOf == null) add("/channels/$ck/$action/message" to message)
                    else oneOf.forEachIndexed { i, m -> (m as? Map<*, *>)?.let { add("/channels/$ck/$action/message/oneOf/$i" to it) } }
                }
            }
        }
        if (v3) {
            (doc["operations"] as? Map<*, *>)?.forEach { (ok, operation) ->
                ((operation as? Map<*, *>)?.get("messages") as? List<*>)?.forEachIndexed { i, m ->
                    (m as? Map<*, *>)?.let { add("/operations/$ok/messages/$i" to it) }
                }
            }
        }
    }

    private fun parameters(doc: Map<*, *>): List<Pair<String, Map<*, *>>> = buildList {
        val components = doc["components"] as? Map<*, *>
        (components?.get("parameters") as? Map<*, *>)?.forEach { (k, p) -> (p as? Map<*, *>)?.let { add("/components/parameters/$k" to it) } }
        (doc["channels"] as? Map<*, *>)?.forEach { (ck, channel) ->
            ((channel as? Map<*, *>)?.get("parameters") as? Map<*, *>)?.forEach { (k, p) ->
                (p as? Map<*, *>)?.let { add("/channels/$ck/parameters/$k" to it) }
            }
        }
    }

    /** Schemas parser-js names (contract "Naming"), each must carry an id; anonymous ids unique per instance. */
    private class SchemaIds(private val v3: Boolean, private val out: MutableList<String>) {
        val multiFormat = mutableListOf<Pair<String, Map<*, *>>>()
        private val checked = mutableListOf<Any>()
        private val byId = linkedMapOf<String, MutableList<Pair<String, Any>>>()

        fun check(node: Any?, pointer: String) {
            val schema = node as? Map<*, *> ?: return
            if (checked.any { it === schema }) return
            checked += schema
            val inner = schema["schema"] as? Map<*, *>
            val obj = if (v3 && inner != null) inner.also { multiFormat += pointer to schema } else schema
            val objPointer = if (obj === schema) pointer else "$pointer/schema"
            // parser-js `Schema.id()`: `$id`, else `x-parser-schema-id` (component schemas: on the multi-format wrapper).
            val id = ((obj["\$id"] as? String)?.ifEmpty { null } ?: schema[SCHEMA_ID] ?: obj[SCHEMA_ID]) as? String
            if (id == null) out += "$objPointer: schema without \$id/$SCHEMA_ID" else byId.getOrPut(id) { mutableListOf() } += objPointer to obj
            children(obj, objPointer)
        }

        private fun children(obj: Map<*, *>, pointer: String) {
            val types = when (val type = obj["type"]) {
                is List<*> -> type
                null -> emptyList()
                else -> listOf(type)
            }
            if ("object" in types) {
                (obj["properties"] as? Map<*, *>)?.forEach { (k, v) -> check(v, "$pointer/properties/$k") }
                check(obj["additionalProperties"], "$pointer/additionalProperties")
                check(obj["propertyNames"], "$pointer/propertyNames")
                (obj["patternProperties"] as? Map<*, *>)?.forEach { (k, v) -> check(v, "$pointer/patternProperties/$k") }
            }
            if ("array" in types) {
                when (val items = obj["items"]) {
                    is List<*> -> items.forEachIndexed { i, v -> check(v, "$pointer/items/$i") }
                    else -> check(items, "$pointer/items")
                }
                check(obj["additionalItems"], "$pointer/additionalItems")
                check(obj["contains"], "$pointer/contains")
            }
            listOf("oneOf", "anyOf", "allOf").forEach { key ->
                (obj[key] as? List<*>)?.forEachIndexed { i, v -> check(v, "$pointer/$key/$i") }
            }
            listOf("not", "if", "then", "else").forEach { check(obj[it], "$pointer/$it") }
            (obj["dependencies"] as? Map<*, *>)?.forEach { (k, v) -> check(v, "$pointer/dependencies/$k") }
            (obj["definitions"] as? Map<*, *>)?.forEach { (k, v) -> check(v, "$pointer/definitions/$k") }
        }

        /** Modelina caches by id: one id = one schema (Avro named types: same definition). */
        fun checkUniqueIds() {
            byId.forEach { (id, schemas) ->
                val distinct = mutableListOf<Pair<String, Any>>()
                schemas.forEach { schema -> if (distinct.none { it.second === schema.second }) distinct += schema }
                if (distinct.size > 1 && (id.startsWith("<anonymous-schema-") ||
                        distinct.map { s -> jsonLeaves(s.second).filterNot { SCHEMA_ID in it } }.distinct().size > 1)
                ) {
                    out += "$id: ${distinct.size} distinct schemas (${distinct.joinToString { it.first }})"
                }
            }
        }
    }
}
