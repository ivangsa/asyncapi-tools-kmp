package com.asyncapi.kmp.modelina.input

import com.asyncapi.kmp.modelina.interpreter.SchemaDialect
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import com.asyncapi.kmp.modelina.metamodel.ProcessorOptions

/**
 * Processes a Swagger 2.0 document: one model per schema of operation responses and body parameters, named after
 * its location (e.g. `test_get_200`, `test_post_body`).
 *
 * `$ref` (D5, D8): the sync [process] takes a dereferenced document (throws [UnresolvedRefException] otherwise);
 * the suspend [processResolvingRefs] dereferences it first (upstream `SwaggerParser.dereference`).
 * Schemas are interpreted with the Swagger 2 dialect (no schema class, D21).
 *
 * Upstream: src/processors/SwaggerInputProcessor.ts, src/models/SwaggerV2Schema.ts
 */
public class SwaggerInputProcessor : AbstractInputProcessor() {
    /** Process a dereferenced Swagger document. */
    override fun process(input: Any?, options: ProcessorOptions?): InputMetaModel {
        val opts = start(input, options)
        requireNoRefs(input)
        return toInputMetaModel(input, input as Map<*, *>, opts)
    }

    /** Process a Swagger document, dereferencing every `$ref` first. */
    override suspend fun processResolvingRefs(input: Any?, options: ProcessorOptions?, baseUri: String): InputMetaModel {
        val opts = start(input, options)
        val api = dereferenceDocument(input, baseUri) as Map<*, *>
        return toInputMetaModel(input, api, opts)
    }

    /** Figures out if an object is of type Swagger document and supported. */
    override fun shouldProcess(input: Any?): Boolean = tryGetVersionOfDocument(input) in SUPPORTED_VERSIONS

    /** The Swagger version of [input], or null. */
    internal fun tryGetVersionOfDocument(input: Any?): String? = (input as? Map<*, *>)?.get("swagger") as? String

    private fun start(input: Any?, options: ProcessorOptions?): ProcessorOptions {
        require(shouldProcess(input)) { "Input is not a Swagger document so it cannot be processed." }
        val opts = options ?: ProcessorOptions()
        opts.logger.debug("Processing input as a Swagger document")
        return opts
    }

    private fun toInputMetaModel(input: Any?, api: Map<*, *>, options: ProcessorOptions): InputMetaModel {
        val inputModel = InputMetaModel()
        inputModel.originalInput = input
        for ((path, pathObject) in entriesOf(api["paths"])) {
            val pathItem = pathObject as? Map<*, *> ?: continue
            val formattedPathName = formatPathName(path)
            for (method in METHODS) {
                val operation = pathItem.objectAt(method) ?: continue
                val name = "${formattedPathName}_$method"
                includeResponses(operation["responses"], name, inputModel, options)
                includeParameters(operation["parameters"], name, inputModel, options)
            }
        }
        return inputModel
    }

    private fun includeResponses(responses: Any?, path: String, inputModel: InputMetaModel, options: ProcessorOptions) {
        for ((responseName, response) in entriesOf(responses)) {
            val schema = (response as? Map<*, *>)?.get("schema") ?: continue
            inputModel.includeSchema(schema, "${path}_$responseName", options, SchemaDialect.SWAGGER2)
        }
    }

    private fun includeParameters(parameters: Any?, path: String, inputModel: InputMetaModel, options: ProcessorOptions) {
        for (parameter in parameters as? List<*> ?: return) {
            val p = parameter as? Map<*, *> ?: continue
            if (p["in"] == "body") inputModel.includeSchema(p["schema"] ?: continue, "${path}_body", options, SchemaDialect.SWAGGER2)
        }
    }

    private companion object {
        val SUPPORTED_VERSIONS = setOf("2.0")

        // QUIRK Q40 (fixed): upstream skips `delete` operations.
        val METHODS = listOf("get", "put", "post", "delete", "options", "head", "patch")
    }
}
