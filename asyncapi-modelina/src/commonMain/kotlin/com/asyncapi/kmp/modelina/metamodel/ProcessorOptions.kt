package com.asyncapi.kmp.modelina.metamodel

import com.asyncapi.kmp.modelina.util.ModelLogger
import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic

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
) {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: ProcessorOptions) {
        public fun jsonSchema(jsonSchema: JsonSchemaOptions): Builder =
            apply { built = built.copy(jsonSchema = jsonSchema) }
        public fun openapi(openapi: OpenApiOptions): Builder = apply { built = built.copy(openapi = openapi) }
        public fun avro(avro: Boolean): Builder = apply { built = built.copy(avro = avro) }
        public fun logger(logger: ModelLogger): Builder = apply { built = built.copy(logger = logger) }
        public fun build(): ProcessorOptions = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(ProcessorOptions())
    }
}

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
) {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: JsonSchemaOptions) {
        public fun allowInheritance(allowInheritance: Boolean): Builder =
            apply { built = built.copy(allowInheritance = allowInheritance) }
        public fun ignoreAdditionalProperties(ignoreAdditionalProperties: Boolean): Builder =
            apply { built = built.copy(ignoreAdditionalProperties = ignoreAdditionalProperties) }
        public fun ignoreAdditionalItems(ignoreAdditionalItems: Boolean): Builder =
            apply { built = built.copy(ignoreAdditionalItems = ignoreAdditionalItems) }
        public fun interpretSingleEnumAsConst(interpretSingleEnumAsConst: Boolean): Builder =
            apply { built = built.copy(interpretSingleEnumAsConst = interpretSingleEnumAsConst) }
        public fun propertyNameForAdditionalProperties(propertyNameForAdditionalProperties: String): Builder =
            apply { built = built.copy(propertyNameForAdditionalProperties = propertyNameForAdditionalProperties) }
        public fun build(): JsonSchemaOptions = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(JsonSchemaOptions())
    }
}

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
