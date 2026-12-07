package com.asyncapi.kmp.modelina.metamodel

import com.asyncapi.kmp.modelina.util.ModelLogger
import kotlin.jvm.JvmOverloads

/**
 * Options for the input processors (closes OQ14).
 *
 * Upstream: src/models/ProcessorOptions.ts. Deprecated `interpreter` field dropped (D20); `asyncapi` (parser-js
 * options) not needed: AsyncAPI input arrives pre-parsed (map contract); `typescript` excluded (D3).
 *
 * @property jsonSchema applies to every processor (AsyncAPI/OpenAPI/Swagger schemas are interpreted the same way)
 * @property avro Avro opt-in (D3, D22): process standalone Avro schemas and AsyncAPI Avro payloads. Off by default:
 * Avro input is rejected and AsyncAPI Avro payloads are skipped.
 * @property logger receives processing messages (D21: no global logger)
 */
public data class ProcessorOptions @JvmOverloads constructor(
    val jsonSchema: JsonSchemaOptions = JsonSchemaOptions(),
    val openapi: OpenApiOptions = OpenApiOptions(),
    val avro: Boolean = false,
    val logger: ModelLogger = ModelLogger.NONE,
)

/**
 * JSON Schema interpretation options.
 *
 * Upstream: `JsonSchemaProcessorOptions` (src/processors/JsonSchemaInputProcessor.ts) + `InterpreterOptions`
 * (src/interpreter/Interpreter.ts); `discriminator`/`disableCache` are internal.
 *
 * @property allowInheritance `allOf` sub-schemas with an object type become extended models instead of being merged
 * @property ignoreAdditionalProperties For JSON Schema draft 7, additionalProperties are by default true, but it might
 * create an unintended property for the models. Ignores default additionalProperties for models that have other
 * properties with them.
 * @property ignoreAdditionalItems For JSON Schema draft 7, additionalItems are by default true, but it might create
 * unintended types for arrays. Ignores default additionalItems for models, as long as there are other types set.
 * @property interpretSingleEnumAsConst a single enum value `{enum: ['test']}` is interpreted the same as
 * `{const: 'test'}`, reducing the number of enums being created.
 * @property propertyNameForAdditionalProperties property name used to represent `additionalProperties`
 */
public data class JsonSchemaOptions @JvmOverloads constructor(
    val allowInheritance: Boolean = false,
    val ignoreAdditionalProperties: Boolean = false,
    val ignoreAdditionalItems: Boolean = false,
    val interpretSingleEnumAsConst: Boolean = false,
    val propertyNameForAdditionalProperties: String = "additionalProperties",
)

/**
 * OpenAPI processor options.
 *
 * Upstream: `OpenAPIInputProcessorOptions` (src/processors/OpenAPIInputProcessor.ts)
 *
 * @property includeComponentSchemas also generate models for all `components.schemas`
 */
public data class OpenApiOptions @JvmOverloads constructor(
    val includeComponentSchemas: Boolean = false,
)
