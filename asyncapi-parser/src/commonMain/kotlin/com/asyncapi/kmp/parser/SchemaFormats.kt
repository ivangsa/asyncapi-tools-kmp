package com.asyncapi.kmp.parser

internal const val X_PARSER_ORIGINAL_PAYLOAD = "x-parser-original-payload"
internal const val X_PARSER_ORIGINAL_BINDINGS_KAFKA_KEY = "x-parser-original-bindings-kafka-key"

/**
 * Converts non-JSON-Schema message payloads of an effective AsyncAPI 2.x/3.x graph to JSON Schema (D4),
 * where parser-js `parseSchemas` would: 2.x message `payload` (by the message `schemaFormat`), 3.x multi-format
 * schemas `{schemaFormat, schema}` of message payloads/headers and component schemas.
 *
 * The converted schema replaces the original in place; the original is kept in `x-parser-original-payload`
 * on the message (2.x) or multi-format schema (3.x). AsyncAPI/JSON Schema formats are left as they are.
 * Holders that already have `x-parser-original-payload` are skipped (idempotent).
 *
 * Upstream: parser-js `src/custom-operations/parse-schema.ts`, `src/schema-parser/index.ts`.
 */
internal class SchemaFormatConverter(
    private val root: MutableMap<String, Any?>,
    private val major: Int,
    private val asyncapiVersion: String,
    private val sourceLocation: (String) -> io.zenwave360.jsonrefparser.model.SourceLocation?,
) {
    private val diagnostics = mutableListOf<AsyncApiDiagnostic>()

    fun convert(): List<AsyncApiDiagnostic> {
        val seen = IdentitySet()
        if (major == 2) {
            messagesV2().filter { seen.add(it.value) }.forEach(::convertMessageV2)
        } else {
            multiFormatSchemasV3().filter { seen.add(it.value) }.forEach(::convertMultiFormatSchema)
        }
        return diagnostics
    }

    /** `$.channels.*.[publish,subscribe].message(.oneOf.*)`, same under `components.channels`, `$.components.messages.*`. */
    private fun messagesV2(): List<LayoutTarget> = buildList {
        listOf("/channels" to root["channels"], "/components/channels" to components()?.get("channels")).forEach { (base, channels) ->
            mapTargets(channels, base).forEach { channel ->
                listOf("publish", "subscribe").forEach { action ->
                    val operationPointer = pointerChild(channel.pointer, action)
                    val message = channel.value[action].asStringMap()?.get("message").asMutableStringMap() ?: return@forEach
                    add(LayoutTarget("$operationPointer/message", message))
                }
            }
            mapTargets(channels, base).forEach { channel ->
                listOf("publish", "subscribe").forEach { action ->
                    val message = channel.value[action].asStringMap()?.get("message").asStringMap() ?: return@forEach
                    (message["oneOf"] as? List<*>)?.forEachIndexed { index, item ->
                        item.asMutableStringMap()?.let {
                            add(LayoutTarget("${pointerChild(channel.pointer, action)}/message/oneOf/$index", it))
                        }
                    }
                }
            }
        }
        addAll(mapTargets(components()?.get("messages"), "/components/messages"))
    }

    /** parser-js `customSchemasPathsV3`: message payloads/headers (channels, operations, components), component schemas. */
    private fun multiFormatSchemasV3(): List<LayoutTarget> = buildList {
        val components = components()
        val channelSets = listOf("/channels" to root["channels"], "/components/channels" to components?.get("channels"))
        val operationSets = listOf("/operations" to root["operations"], "/components/operations" to components?.get("operations"))
        listOf("payload", "headers").forEach { field ->
            channelSets.forEach { (base, channels) ->
                mapTargets(channels, base).forEach { channel ->
                    mapTargets(channel.value["messages"], pointerChild(channel.pointer, "messages")).forEach { message ->
                        child(message, field)?.let(::add)
                    }
                }
            }
        }
        listOf("payload", "headers").forEach { field ->
            operationSets.forEach { (base, operations) ->
                mapTargets(operations, base).forEach { operation ->
                    (operation.value["messages"] as? List<*>)?.forEachIndexed { index, item ->
                        val message = item.asMutableStringMap() ?: return@forEachIndexed
                        child(LayoutTarget("${operation.pointer}/messages/$index", message), field)?.let(::add)
                    }
                }
            }
        }
        val messages = mapTargets(components?.get("messages"), "/components/messages")
        messages.forEach { message -> child(message, "payload")?.let(::add) }
        // QUIRK Q18 (fixed): upstream path `$.components.messages.*.headers.*` visits the properties of the headers schema.
        messages.forEach { message -> child(message, "headers")?.let(::add) }
        addAll(mapTargets(components?.get("schemas"), "/components/schemas"))
    }

    private fun child(parent: LayoutTarget, field: String): LayoutTarget? =
        parent.value[field].asMutableStringMap()?.let { LayoutTarget(pointerChild(parent.pointer, field), it) }

    private fun convertMessageV2(message: LayoutTarget) {
        val payload = message.value["payload"]
        if (payload == null || payload == false || X_PARSER_ORIGINAL_PAYLOAD in message.value) return
        val format = message.value["schemaFormat"] as? String ?: defaultSchemaFormat()
        val converter = converterFor(format, pointerChild(message.pointer, "schemaFormat")) ?: return
        val pointer = pointerChild(message.pointer, "payload")
        val converted = attempt(pointer, format) { converter(payload) } ?: return

        if (converter === AVRO) {
            // Upstream converts a Kafka binding key along with an Avro payload (2.x only; QUIRK Q24, kept).
            val kafka = message.value["bindings"].asStringMap()?.get("kafka").asMutableStringMap()
            val key = kafka?.get("key")
            if (key != null && key != false) {
                val convertedKey = attempt("${message.pointer}/bindings/kafka/key", format) {
                    AvroToJsonSchema.convert(key)
                } ?: return
                message.value[X_PARSER_ORIGINAL_BINDINGS_KAFKA_KEY] = key
                kafka["key"] = convertedKey
            }
        }
        message.value["payload"] = converted
        message.value[X_PARSER_ORIGINAL_PAYLOAD] = payload
    }

    private fun convertMultiFormatSchema(holder: LayoutTarget) {
        val schema = holder.value["schema"]
        val format = holder.value["schemaFormat"] as? String
        if (schema == null || schema == false || format.isNullOrEmpty() || X_PARSER_ORIGINAL_PAYLOAD in holder.value) return
        val converter = converterFor(format, pointerChild(holder.pointer, "schemaFormat")) ?: return
        val converted = attempt(pointerChild(holder.pointer, "schema"), format) { converter(schema) } ?: return
        holder.value["schema"] = converted
        holder.value[X_PARSER_ORIGINAL_PAYLOAD] = schema
    }

    /** The converter for a schema format; null for JSON Schema formats (nothing to do) and unknown ones (warning). */
    private fun converterFor(format: String, pointer: String): ((Any?) -> Any?)? = when {
        format in AvroToJsonSchema.MIME_TYPES -> AVRO
        format in OpenApiToJsonSchema.MIME_TYPES -> OPENAPI
        JSON_SCHEMA_FORMAT.matches(format) -> null
        else -> {
            diagnostics += diagnostic(
                "SCHEMA_FORMAT_UNSUPPORTED",
                AsyncApiDiagnosticSeverity.WARNING,
                "Unsupported schema format, schema left unconverted: $format",
                pointer,
            )
            null
        }
    }

    private fun <T> attempt(pointer: String, format: String, block: () -> T): T? = try {
        block()
    } catch (e: Exception) {
        diagnostics += diagnostic(
            "SCHEMA_FORMAT_CONVERSION_FAILED",
            AsyncApiDiagnosticSeverity.ERROR,
            "Cannot convert $format schema: ${e.message}",
            pointer,
        )
        null
    }

    private fun diagnostic(code: String, severity: AsyncApiDiagnosticSeverity, message: String, pointer: String) =
        AsyncApiDiagnostic(code, severity, message, pointer, sourceLocation(pointer))

    private fun components() = root["components"].asStringMap()

    private fun defaultSchemaFormat() = "application/vnd.aai.asyncapi;version=$asyncapiVersion"

    private companion object {
        val AVRO: (Any?) -> Any? = { AvroToJsonSchema.convert(it) }
        val OPENAPI: (Any?) -> Any? = { OpenApiToJsonSchema.convert(it) }
        /** parser-js built-in AsyncAPI schema parser mime types (any AsyncAPI version, JSON Schema draft-07). */
        val JSON_SCHEMA_FORMAT = Regex("""application/(vnd\.aai\.asyncapi(\+json|\+yaml)?;version=.+|schema(\+json|\+yaml)?;version=draft-07)""")
    }
}
