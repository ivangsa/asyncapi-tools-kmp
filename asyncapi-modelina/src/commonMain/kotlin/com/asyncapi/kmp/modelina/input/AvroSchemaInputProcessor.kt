package com.asyncapi.kmp.modelina.input

import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import com.asyncapi.kmp.modelina.metamodel.ProcessorOptions

/**
 * Processes a standalone Avro schema (`.avsc`, a record/enum/... with a `name`) into one model.
 *
 * Avro is opt-in (D3, D22): [process] rejects the input unless [ProcessorOptions.avro] is set. The processor is
 * registered by default so Avro input is never mistaken for JSON Schema.
 *
 * Upstream: src/processors/AvroSchemaInputProcessor.ts
 */
public class AvroSchemaInputProcessor : AbstractInputProcessor() {
    /** An object with a `name` and a primitive/complex Avro `type` name. */
    override fun shouldProcess(input: Any?): Boolean {
        val schema = input as? Map<*, *> ?: return false
        return schema["type"] in AVRO_TYPES && !(schema["name"] as? String).isNullOrEmpty()
    }

    override fun process(input: Any?, options: ProcessorOptions?): InputMetaModel {
        val opts = options ?: ProcessorOptions()
        require(shouldProcess(input)) { "Input is not an Avro Schema, so it cannot be processed." }
        require(opts.avro) { "Avro input is not processed unless enabled with ProcessorOptions(avro = true)." }
        opts.logger.debug("Processing input as Avro Schema document")
        val inputModel = InputMetaModel()
        inputModel.originalInput = input
        val metaModel = avroToMetaModel(input as Map<*, *>, opts.logger)
        inputModel.models[metaModel.name] = metaModel
        opts.logger.debug("Completed processing input as Avro Schema document")
        return inputModel
    }

    private companion object {
        val AVRO_TYPES = setOf("null", "boolean", "int", "long", "double", "float", "string", "record", "enum", "array", "map")
    }
}

/**
 * Hook for the AsyncAPI processor (D4, D22): `schemaFormat` of an Avro message payload (the MIME types parser-js
 * `avro-schema-parser` accepts). Such payloads are processed only with [ProcessorOptions.avro].
 */
internal fun isAvroSchemaFormat(schemaFormat: String?): Boolean = schemaFormat in AVRO_SCHEMA_FORMATS

private val AVRO_SCHEMA_FORMATS = setOf(
    "application/vnd.apache.avro;version=1.9.0",
    "application/vnd.apache.avro+json;version=1.9.0",
    "application/vnd.apache.avro+yaml;version=1.9.0",
    "application/vnd.apache.avro;version=1.8.2",
    "application/vnd.apache.avro+json;version=1.8.2",
    "application/vnd.apache.avro+yaml;version=1.8.2",
)
