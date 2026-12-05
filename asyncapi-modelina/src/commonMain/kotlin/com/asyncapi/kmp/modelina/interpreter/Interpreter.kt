package com.asyncapi.kmp.modelina.interpreter

import com.asyncapi.kmp.modelina.metamodel.ALL_JSON_TYPES
import com.asyncapi.kmp.modelina.metamodel.CommonModel
import com.asyncapi.kmp.modelina.metamodel.JsonSchemaOptions
import com.asyncapi.kmp.modelina.metamodel.MergingOptions
import com.asyncapi.kmp.modelina.metamodel.mergeCommonModels
import com.asyncapi.kmp.modelina.util.IdentityMap
import com.asyncapi.kmp.modelina.util.ModelLogger

// Upstream: src/interpreter/Interpreter.ts

/**
 * Per-call interpreter context (upstream `InterpreterOptions`); keywords derive copies.
 *
 * @property ignoreAdditionalProperties For JSON Schema draft 7, additionalProperties are by default true, but it might
 * create an unintended property for the models. Ignores default additionalProperties for models that have other
 * properties with them.
 * @property ignoreAdditionalItems For JSON Schema draft 7, additionalItems are by default true, but it might create
 * unintended types for arrays. Ignores default additionalItems for models, as long as there are other types set.
 * @property discriminator set by the individual keyword interpreters so the discriminator property becomes an enum.
 * @property disableCache disables the seen-schemas cache (merging is affected; internal use with allowInheritance).
 */
internal data class InterpretContext(
    val allowInheritance: Boolean = false,
    val ignoreAdditionalProperties: Boolean = false,
    val ignoreAdditionalItems: Boolean = false,
    val discriminator: String? = null,
    val disableCache: Boolean = false,
)

/** Interpreter context of a run (upstream passes `options.jsonSchema` to `Interpreter.interpret`). */
internal fun JsonSchemaOptions.toInterpretContext(): InterpretContext = InterpretContext(
    allowInheritance = allowInheritance,
    ignoreAdditionalProperties = ignoreAdditionalProperties,
    ignoreAdditionalItems = ignoreAdditionalItems,
)

/** Transforms map-contract schemas into [CommonModel]s. One instance per run (anonymous ids, cache, [logger]). */
internal class Interpreter(
    val dialect: SchemaDialect = SchemaDialect.DRAFT7,
    val logger: ModelLogger = ModelLogger.NONE,
) {
    private var anonymCounter = 1
    private val seen = IdentityMap<Schema, CommonModel>()
    private var seenTrue: CommonModel? = null

    /**
     * Transforms a schema into a CommonModel by processing all keywords and inferring the model definition.
     * `false` schema ⇒ null. Values that are neither object nor Boolean give an empty model.
     */
    fun interpret(schema: Any?, ctx: InterpretContext = InterpretContext()): CommonModel? {
        if (schema == false) return null
        val objectSchema = schema.asSchema()
        if (!ctx.disableCache) {
            val cached = if (objectSchema != null) seen[objectSchema] else if (schema == true) seenTrue else null
            if (cached != null) return cached
        }
        val model = CommonModel()
        model.originalInput = schema
        if (!ctx.disableCache) {
            if (objectSchema != null) seen[objectSchema] = model else if (schema == true) seenTrue = model
        }
        when {
            schema == true -> model.setType(ALL_JSON_TYPES.toMutableList())
            objectSchema != null -> interpretSchemaObject(model, objectSchema, ctx)
            else -> {} // not a schema: empty model, like upstream
        }
        return model
    }

    private fun interpretSchemaObject(model: CommonModel, schema: Schema, ctx: InterpretContext) {
        schema.typeNames?.let { model.addTypes(it) }
        // Handle nullable property from OpenAPI 3.0.x schemas
        if (schema.nullable) model.addTypes("null")
        // copied (upstream keeps the input list by reference but never mutates it)
        schema.required?.let { model.required = it.toMutableList() }
        schema.format?.takeIf { it.isNotEmpty() }?.let { model.format = it }

        interpretPatternProperties(schema, model, ctx)
        interpretAdditionalItems(schema, model, ctx)
        interpretAdditionalProperties(schema, model, ctx)
        interpretItems(schema, model, ctx)
        interpretProperties(schema, model, ctx)
        interpretAllOf(schema, model, ctx)
        interpretOneOf(schema, model, ctx)
        interpretOneOfWithAllOf(schema, model, ctx)
        interpretOneOfWithProperties(schema, model, ctx)
        interpretAnyOf(schema, model, ctx)
        interpretDependencies(schema, model, ctx)
        interpretConst(schema, model, ctx)
        interpretEnum(schema, model)
        interpretThenElse(schema, model, ctx)
        interpretNot(schema, model, ctx)

        //All schemas MUST have ids as we do not know how it will be generated and when it will be needed
        model.id = interpretName(schema) ?: nextAnonymousId()
    }

    private fun nextAnonymousId(): String = "anonymSchema${anonymCounter++}"

    /**
     * Interpret [schema] (JSON object only) and merge the result into [into].
     *
     * @param rootSchema the schema to use as original input of the merge
     */
    fun interpretAndCombine(
        schema: Any?,
        into: CommonModel,
        rootSchema: Any?,
        ctx: InterpretContext = InterpretContext(),
        merging: MergingOptions = MergingOptions(),
    ) {
        if (schema.asSchema() == null) return
        val model = interpret(schema, ctx) ?: return
        mergeCommonModels(into, model, rootSchema, merging, logger = logger)
    }

    /** The discriminator property name of [schema], if the dialect has one and the schema sets it. */
    fun discriminatorProperty(schema: Any?): String? {
        val s = schema.asSchema() ?: return null
        return when (dialect.discriminator) {
            Discriminator.NONE -> null
            Discriminator.STRING -> s.string("discriminator")?.takeIf { it.isNotEmpty() }
            Discriminator.PROPERTY_NAME -> s["discriminator"].asSchema()?.string("propertyName")?.takeIf { it.isNotEmpty() }
        }
    }
}
