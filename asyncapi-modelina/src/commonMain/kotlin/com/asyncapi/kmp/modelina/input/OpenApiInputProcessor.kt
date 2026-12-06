package com.asyncapi.kmp.modelina.input

import com.asyncapi.kmp.modelina.interpreter.SchemaDialect
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import com.asyncapi.kmp.modelina.metamodel.ProcessorOptions

/**
 * Processes an OpenAPI 3.0.x/3.1.0 document: one model per schema of operation responses, request bodies, parameters
 * and callbacks (+ `components.schemas` with [com.asyncapi.kmp.modelina.metamodel.OpenApiOptions.includeComponentSchemas]),
 * named after its location (e.g. `test_get_200_application_json`).
 *
 * `$ref` (D5, D8): the sync [process] takes a dereferenced document (throws [UnresolvedRefException] otherwise);
 * the suspend [processResolvingRefs] dereferences it first (upstream `SwaggerParser.dereference`).
 * Schemas are interpreted with the OpenAPI 3 dialect (no schema class, D21).
 *
 * Upstream: src/processors/OpenAPIInputProcessor.ts, src/models/OpenapiV3Schema.ts
 */
public class OpenApiInputProcessor : AbstractInputProcessor() {
    /** Process a dereferenced OpenAPI document. */
    override fun process(input: Any?, options: ProcessorOptions?): InputMetaModel {
        val opts = start(input, options)
        requireNoRefs(input)
        return toInputMetaModel(input, input as Map<*, *>, opts)
    }

    /** Process an OpenAPI document, dereferencing every `$ref` first. */
    override suspend fun processResolvingRefs(input: Any?, options: ProcessorOptions?, baseUri: String): InputMetaModel {
        val opts = start(input, options)
        val api = dereferenceDocument(input, baseUri) as Map<*, *>
        return toInputMetaModel(input, api, opts)
    }

    /** Figures out if an object is of type OpenAPI V3.0.x document and supported. */
    override fun shouldProcess(input: Any?): Boolean = tryGetVersionOfDocument(input) in SUPPORTED_VERSIONS

    /** The OpenAPI version of [input], or null. */
    internal fun tryGetVersionOfDocument(input: Any?): String? = (input as? Map<*, *>)?.get("openapi") as? String

    private fun start(input: Any?, options: ProcessorOptions?): ProcessorOptions {
        require(shouldProcess(input)) { "Input is not a OpenAPI document so it cannot be processed." }
        val opts = options ?: ProcessorOptions()
        opts.logger.debug("Processing input as an OpenAPI document")
        return opts
    }

    private fun toInputMetaModel(input: Any?, api: Map<*, *>, options: ProcessorOptions): InputMetaModel {
        val inputModel = InputMetaModel()
        inputModel.originalInput = input
        val walker = Walker(inputModel, options)
        for ((path, pathObject) in entriesOf(api["paths"])) walker.processPath(pathObject, path)
        if (options.openapi.includeComponentSchemas) {
            for ((schemaName, schemaObject) in entriesOf(api.objectAt("components")?.get("schemas"))) {
                if ((schemaObject as? Map<*, *>)?.containsKey("\$ref") != true) walker.includeSchema(schemaObject, schemaName)
            }
        }
        return inputModel
    }

    private class Walker(private val inputModel: InputMetaModel, private val options: ProcessorOptions) {
        fun processPath(pathObject: Any?, path: String) {
            val pathItem = pathObject as? Map<*, *> ?: return
            val formattedPathName = formatPathName(path)
            for (method in METHODS) processOperation(pathItem.objectAt(method), "${formattedPathName}_$method")
            iterateParameters(pathItem["parameters"], "${formattedPathName}_parameters")
        }

        private fun processOperation(operation: Map<String, Any?>?, path: String) {
            if (operation == null || operation["responses"] !is Map<*, *>) return
            iterateResponses(operation["responses"], path)
            iterateParameters(operation["parameters"], "${path}_parameters")
            operation.objectAt("requestBody")?.let { iterateMediaType(it["content"], path) }
            for ((callbackName, callback) in entriesOf(operation["callbacks"])) {
                for ((callbackPath, callbackPathObject) in entriesOf(callback)) {
                    processPath(callbackPathObject, "${path}_callback_${callbackName}_$callbackPath")
                }
            }
        }

        private fun iterateResponses(responses: Any?, path: String) {
            for ((responseName, response) in entriesOf(responses)) {
                iterateMediaType((response as? Map<*, *>)?.get("content"), "${path}_${responseName.replaceFirst('/', '_')}")
            }
        }

        private fun iterateParameters(parameters: Any?, path: String) {
            for (parameter in parameters as? List<*> ?: return) {
                val p = parameter as? Map<*, *> ?: continue
                val schema = p["schema"] as? Map<*, *> ?: continue
                includeSchema(schema, "${path}_${p["in"]}_${p["name"]}")
            }
        }

        private fun iterateMediaType(mediaTypes: Any?, path: String) {
            for ((mediaContent, mediaType) in entriesOf(mediaTypes)) {
                val schema = (mediaType as? Map<*, *>)?.get("schema") ?: continue
                includeSchema(schema, "${path}_${mediaContent.replaceFirst('/', '_')}")
            }
        }

        fun includeSchema(schema: Any?, name: String) = inputModel.includeSchema(schema, name, options, SchemaDialect.OPENAPI3)
    }

    private companion object {
        val SUPPORTED_VERSIONS = setOf("3.0.0", "3.0.1", "3.0.2", "3.0.3", "3.1.0")
        val METHODS = listOf("get", "put", "post", "delete", "options", "head", "patch", "trace")
    }
}
