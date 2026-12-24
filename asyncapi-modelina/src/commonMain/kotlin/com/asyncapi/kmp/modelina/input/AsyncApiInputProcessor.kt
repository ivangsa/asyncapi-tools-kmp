package com.asyncapi.kmp.modelina.input

import com.asyncapi.kmp.modelina.interpreter.SchemaDialect
import com.asyncapi.kmp.modelina.jscompat.jsObjectEntries
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import com.asyncapi.kmp.modelina.metamodel.ProcessorOptions
import com.asyncapi.kmp.modelina.util.IdentityMap
import com.asyncapi.kmp.modelina.util.IdentitySet

/**
 * Processes an AsyncAPI 3.x document (D3, D12: any `3.*` version) into one meta model per message payload.
 *
 * Input = the resolved map contract (`docs/map-contract.md`): the document as produced by asyncapi-parser
 * `dereference()`, `applyTraits()`, `convertSchemaFormats()`, `assignParserIds()` (D1, D2, D4). Model names are the
 * parser-js schema ids (`$id`, else `x-parser-schema-id`; `<anonymous-schema-N>` becomes `anonymous_schema_N`); a
 * channel whose operation has several messages also gets a `oneOf` model named by the channel id.
 *
 * Payloads converted from Avro are skipped unless [ProcessorOptions.avro] (D3, D4, D22).
 *
 * Upstream: src/processors/AsyncAPIInputProcessor.ts (raw-input path: parser-js 3.x API over a 3.x document),
 * src/models/AsyncapiV2Schema.ts (no schema class, D21: [SchemaDialect.ASYNCAPI]). Not ported: parser-js document
 * input, YAML/JSON text and `file://` input (parsing is the parser's job, D1), AsyncAPI 2.x (D3).
 */
public class AsyncApiInputProcessor : AbstractInputProcessor() {
    /** Process an AsyncAPI 3.x map-contract document. */
    override fun process(input: Any?, options: ProcessorOptions?): InputMetaModel {
        require(shouldProcess(input)) { "Input is not an AsyncAPI document so it cannot be processed." }
        val opts = options ?: ProcessorOptions()
        opts.logger.debug("Processing input as an AsyncAPI document")
        @Suppress("UNCHECKED_CAST")
        val doc = input as Map<String, Any?>
        requireContract(doc)

        val inputModel = InputMetaModel()
        inputModel.originalInput = input

        fun addToInputModel(payload: Any) {
            val schema = convertToInternalSchema(payload)
            val newMetaModel = JsonSchemaInputProcessor.convertSchemaToMetaModel(schema, opts, SchemaDialect.ASYNCAPI)
            if (inputModel.models.containsKey(newMetaModel.name)) {
                opts.logger.warn(
                    "Overwriting existing model with name ${newMetaModel.name}, are there two models with the same name present? Overwriting the old model.",
                    newMetaModel.name,
                )
            }
            inputModel.models[newMetaModel.name] = newMetaModel
        }

        fun payloadOf(message: Map<String, Any?>): Any? =
            message["payload"]?.takeIf { it is Map<*, *> || it == true }?.takeUnless { isSkippedAvro(it, opts) }

        // Go over all the message payloads and convert them to models
        val channels = entries(doc["channels"])
        if (channels.isNotEmpty()) {
            for ((channelId, channel) in channels) {
                fun handleMessages(messages: List<Map<String, Any?>>) {
                    // treat multiple messages as oneOf
                    if (messages.size > 1) {
                        val oneOf = mutableListOf<Any?>()
                        for (message in messages) {
                            val payload = payloadOf(message) ?: continue
                            // Add each individual message payload as a separate model
                            addToInputModel(payload)
                            oneOf += payload
                        }
                        // no union when Avro was skipped and nothing is left (the classes come from the Avro tooling)
                        if (oneOf.isEmpty() && messages.any { isSkippedAvro(it["payload"], opts) }) return
                        addToInputModel(linkedMapOf("\$id" to channelId, "oneOf" to oneOf))
                    } else if (messages.size == 1) {
                        payloadOf(messages[0])?.let(::addToInputModel)
                    }
                }
                for (operation in channelOperations(doc, channel)) {
                    val reply = operation["reply"].asObject()
                    if (reply != null) {
                        val replyMessages = values(reply["messages"])
                        if (replyMessages.isNotEmpty()) {
                            handleMessages(replyMessages)
                        } else {
                            reply["channel"].asObject()?.let { handleMessages(channelMessages(it)) }
                        }
                    }
                    handleMessages(operationMessages(operation))
                }
            }
        } else {
            for (message in allMessages(doc)) payloadOf(message)?.let(::addToInputModel)
        }
        return inputModel
    }

    /** AsyncAPI 3.x document (map with an `asyncapi: "3.*"` version). */
    override fun shouldProcess(input: Any?): Boolean = asyncApiVersion(input)?.startsWith("3.") == true

    internal companion object {
        private const val SCHEMA_ID = "x-parser-schema-id"
        private const val UNIQUE_OBJECT_ID = "x-parser-unique-object-id"

        /** The `asyncapi` version of a document map, or null. */
        fun asyncApiVersion(input: Any?): String? = (input as? Map<*, *>)?.get("asyncapi") as? String

        /**
         * Copy of [schema] (and its subschemas) for the interpreter, each copy named by its schema id in
         * `x-modelgen-inferred-name`. Copies are cached by schema id: the same id is the same schema (map contract).
         * Upstream `convertToInternalSchema`; the input is never mutated.
         */
        fun convertToInternalSchema(schema: Any): Any = InternalSchemaConverter().convert(schema)

        /**
         * Light map-contract check (D13): parser ids present and operation channels resolved, so the walk below
         * matches parser-js. Fails with a pointer to the missing producer step.
         */
        private fun requireContract(doc: Map<String, Any?>) {
            fun fail(detail: String): Nothing = throw IllegalArgumentException(
                "AsyncAPI input must be resolved by asyncapi-parser (dereference(), assignParserIds()) before Modelina: $detail",
            )
            for ((id, channel) in entries(doc["channels"])) {
                if (channel[UNIQUE_OBJECT_ID] == null) fail("channel '$id' has no $UNIQUE_OBJECT_ID")
            }
            for ((id, operation) in entries(doc["operations"])) {
                val channel = operation["channel"].asObject() ?: fail("operation '$id' has no channel")
                if (channel.containsKey("\$ref")) fail("operation '$id' channel is an unresolved \$ref")
                if (channel[UNIQUE_OBJECT_ID] == null) fail("operation '$id' channel has no $UNIQUE_OBJECT_ID")
            }
        }

        /** `channel.operations()`: document operations whose channel is [channel] (by parser unique id), in order. */
        private fun channelOperations(doc: Map<String, Any?>, channel: Map<String, Any?>): List<Map<String, Any?>> {
            val channelId = channel[UNIQUE_OBJECT_ID]
            return entries(doc["operations"]).map { it.second }.filter { it["channel"].asObject()?.get(UNIQUE_OBJECT_ID) == channelId }
        }

        /** `operation.messages()`: its `messages` list if present (even empty), else all messages of its channel. */
        private fun operationMessages(operation: Map<String, Any?>): List<Map<String, Any?>> {
            val messages = operation["messages"]
            if (messages is List<*>) return messages.mapNotNull { it.asObject() }
            return operation["channel"].asObject()?.let(::channelMessages).orEmpty()
        }

        private fun channelMessages(channel: Map<String, Any?>): List<Map<String, Any?>> =
            entries(channel["messages"]).map { it.second }

        /** `document.allMessages()`: channel messages, then component messages, distinct by identity. */
        private fun allMessages(doc: Map<String, Any?>): List<Map<String, Any?>> {
            val seen = IdentitySet<Map<String, Any?>>()
            val channelMessages = entries(doc["channels"]).flatMap { channelMessages(it.second) }
            val componentMessages = entries(doc["components"].asObject()?.get("messages")).map { it.second }
            return (channelMessages + componentMessages).filter { seen.add(it) }
        }

        /** A payload converted from Avro by the parser (multi-format schema with an Avro `schemaFormat`, D4). */
        private fun isSkippedAvro(payload: Any?, options: ProcessorOptions): Boolean {
            if (options.avro) return false
            val wrapper = payload.asObject() ?: return false
            return wrapper["schema"] is Map<*, *> && isAvroSchemaFormat(wrapper["schemaFormat"] as? String)
        }

        /** Object-valued entries in JS `Object.entries` order (integer-like keys first). */
        private fun entries(value: Any?): List<Pair<String, Map<String, Any?>>> =
            value.asObject()?.let { jsObjectEntries(it) }?.mapNotNull { (key, child) -> child.asObject()?.let { key to it } }.orEmpty()

        /** Object values of a map or list (`Object.values`). */
        private fun values(value: Any?): List<Map<String, Any?>> = when (value) {
            is Map<*, *> -> entries(value).map { it.second }
            is List<*> -> value.mapNotNull { it.asObject() }
            else -> emptyList()
        }

        @Suppress("UNCHECKED_CAST")
        private fun Any?.asObject(): Map<String, Any?>? = this as? Map<String, Any?>
    }
}

/** One `convertToInternalSchema` run: copies cached by model name (id), id-less schemas by identity. */
private class InternalSchemaConverter {
    private val byId = HashMap<String, Map<String, Any?>>()
    private val byIdentity = IdentityMap<Map<String, Any?>, Map<String, Any?>>()

    fun convert(value: Any): Any {
        @Suppress("UNCHECKED_CAST")
        val json = value as? Map<String, Any?> ?: return value
        // QUIRK Q30 (fixed): upstream copies `schema.json()`, i.e. the `{schemaFormat, schema}` wrapper of a 3.x
        // multi-format schema, so only the subschema keywords (read through parser-js accessors) survive;
        // `type`, `required`, `title`, `enum`, ... of the inner schema are lost.
        @Suppress("UNCHECKED_CAST")
        val schema = (json["schema"] as? Map<String, Any?>) ?: json
        val schemaUid = schemaId(schema)?.let(::modelName)
        // QUIRK Q31 (fixed): upstream caches id-less schemas under the key `undefined`, so every id-less schema
        // after the first one becomes a copy of the first.
        val cached = if (schemaUid != null) byId[schemaUid] else byIdentity[schema]
        if (cached != null) return cached

        val converted = LinkedHashMap(schema)
        if (schemaUid != null) {
            converted[AbstractInputProcessor.MODELGEN_INFFERED_NAME] = schemaUid
            byId[schemaUid] = converted
        } else {
            converted.remove(AbstractInputProcessor.MODELGEN_INFFERED_NAME)
            byIdentity[schema] = converted
        }

        for (key in listOf("allOf", "oneOf", "anyOf")) {
            val list = schema[key] as? List<*> ?: continue
            converted[key] = list.map { it?.let(::convert) }
        }
        for (key in listOf("not", "additionalItems", "contains", "propertyNames", "if", "then", "else", "additionalProperties")) {
            val sub = schema[key] as? Map<*, *> ?: continue
            converted[key] = convert(sub)
        }
        when (val items = schema["items"]) {
            // QUIRK Q32 (fixed): upstream passes its cache as `thisArg` of `Array.map`, so each tuple item starts
            // with an empty cache (duplicated copies; endless recursion on a cycle through a tuple item).
            is List<*> -> converted["items"] = items.map { it?.let(::convert) }
            is Map<*, *> -> converted["items"] = convert(items)
        }
        for (key in listOf("properties", "patternProperties", "definitions")) {
            @Suppress("UNCHECKED_CAST")
            val map = schema[key] as? Map<String, Any?> ?: continue
            if (map.isEmpty()) continue
            converted[key] = jsObjectEntries(map).associateTo(LinkedHashMap()) { (k, v) -> k to v?.let(::convert) }
        }
        @Suppress("UNCHECKED_CAST")
        (schema["dependencies"] as? Map<String, Any?>)?.takeIf { it.isNotEmpty() }?.let { dependencies ->
            converted["dependencies"] = jsObjectEntries(dependencies).associateTo(LinkedHashMap()) { (k, v) ->
                k to if (v is Map<*, *>) convert(v) else v
            }
        }
        return converted
    }

    /** parser-js `Schema.id()`: `$id`, else `x-parser-schema-id` (of the inner schema of a multi-format schema). */
    private fun schemaId(schema: Map<String, Any?>): String? =
        (schema["\$id"] as? String)?.ifEmpty { null } ?: (schema["x-parser-schema-id"] as? String)?.ifEmpty { null }

    /** Generators cannot constrain `-`, `<`, `>`: `<anonymous-schema-N>` becomes `anonymous_schema_N`. */
    private fun modelName(id: String): String =
        if ("<anonymous-schema" in id) id.replaceFirst("<", "").replace("-", "_").replaceFirst(">", "") else id
}

