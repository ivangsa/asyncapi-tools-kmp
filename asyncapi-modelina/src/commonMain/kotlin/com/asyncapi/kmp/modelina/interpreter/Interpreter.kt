package com.asyncapi.kmp.modelina.interpreter

import com.asyncapi.kmp.modelina.metamodel.CommonModel
import com.asyncapi.kmp.modelina.metamodel.MergingOptions
import com.asyncapi.kmp.modelina.metamodel.ALL_JSON_TYPES
import com.asyncapi.kmp.modelina.metamodel.mergeCommonModels
import com.asyncapi.kmp.modelina.metamodel.isJsObject
import com.asyncapi.kmp.modelina.metamodel.jsGet
import com.asyncapi.kmp.modelina.metamodel.jsHas
import com.asyncapi.kmp.modelina.util.IdentityMap

/** TS optional fields: `null` = undefined. */
public data class InterpreterOptions(
    val allowInheritance: Boolean? = null,
    /**
     * For JSON Schema draft 7, additionalProperties are by default true, but it might create an unintended property for the models.
     *
     * Use this option to ignore default additionalProperties for models that has other properties with them.
     *
     * ONLY use this option if you do not have control over your schema files.
     * Instead adapt your schemas to be more strict by setting `additionalProperties: false`.
     */
    val ignoreAdditionalProperties: Boolean? = null,
    /**
     * For JSON Schema draft 7, additionalItems are by default true, but it might create an unintended types for arrays.
     *
     * Use this option to ignore default additionalItems for models, as long as there is other types sat for the array.
     *
     * ONLY use this option if you do not have control over the schema files you use to generate the models from.
     * Instead you should adapt your schemas to be more strict by setting `additionalItems: false`.
     */
    val ignoreAdditionalItems: Boolean? = null,
    /**
     * When interpreting a schema with discriminator set, this property will be set best by the individual interpreters to make sure the discriminator becomes an enum.
     */
    val discriminator: String? = null,
    /**
     * This options disables the seenSchemas cache in the Interpreter.
     * Use this option to disable the seenSchemas cache when interpreting schemas.
     * This will affect merging of schemas, and should only be used by the internal interpreters when allowInheritance is set to true.
     * This allows the internal interpreters to keep clean copies of the schemas as CommonModel's.
     */
    val disableCache: Boolean? = null,
)

/**
 * Keyword interpreter: `(schema, model, interpreter, interpreterOptions)`.
 * `schema` = `InterpreterSchemaType`: map-contract `Map`, a schema model
 * ([com.asyncapi.kmp.modelina.metamodel.JsPropsObject]) or `Boolean`.
 */
internal typealias KeywordInterpreter = (Any?, CommonModel, Interpreter, InterpreterOptions) -> Unit

/**
 * Functions the Interpreter dispatches to (upstream module imports). Test seam replacing `jest.mock` of
 * those modules; production always uses [DEFAULT].
 */
internal class InterpreterFunctions(
    val interpretName: (Any?) -> String? = ::interpretName,
    val interpretPatternProperties: KeywordInterpreter = ::interpretPatternProperties,
    val interpretAdditionalItems: KeywordInterpreter = ::interpretAdditionalItems,
    val interpretAdditionalProperties: KeywordInterpreter = ::interpretAdditionalProperties,
    val interpretItems: KeywordInterpreter = ::interpretItems,
    val interpretProperties: KeywordInterpreter = ::interpretProperties,
    val interpretAllOf: KeywordInterpreter = ::interpretAllOf,
    val interpretOneOf: KeywordInterpreter = ::interpretOneOf,
    val interpretOneOfWithAllOf: KeywordInterpreter = ::interpretOneOfWithAllOf,
    val interpretOneOfWithProperties: KeywordInterpreter = ::interpretOneOfWithProperties,
    val interpretAnyOf: KeywordInterpreter = ::interpretAnyOf,
    val interpretDependencies: KeywordInterpreter = ::interpretDependencies,
    val interpretConst: (Any?, CommonModel, InterpreterOptions) -> Unit = ::interpretConst,
    val interpretEnum: (Any?, CommonModel) -> Unit = ::interpretEnum,
    val interpretThenElse: KeywordInterpreter = ::InterpretThenElse,
    val interpretNot: KeywordInterpreter = ::interpretNot,
    val mergeCommonModels: (CommonModel?, CommonModel, Any?, IdentityMap<CommonModel, CommonModel>, MergingOptions) -> CommonModel =
        { mergeTo, mergeFrom, originalInput, alreadyIterated, options ->
            mergeCommonModels(mergeTo, mergeFrom, originalInput, options, alreadyIterated)
        },
) {
    companion object {
        val DEFAULT = InterpreterFunctions()
    }
}

internal open class Interpreter internal constructor(private val functions: InterpreterFunctions) {
    constructor() : this(InterpreterFunctions.DEFAULT)

    companion object {
        val defaultInterpreterOptions: InterpreterOptions = InterpreterOptions(
            allowInheritance = false,
            ignoreAdditionalProperties = false,
            ignoreAdditionalItems = false,
            disableCache = false,
        )
    }

    private var anonymCounter = 1

    // JS `Map` keys: objects by identity, primitives (booleans) by value.
    private val seenSchemas = IdentityMap<Any, CommonModel>()
    private val seenPrimitives = LinkedHashMap<Any, CommonModel>()

    private fun cacheGet(schema: Any?): CommonModel? = when {
        schema == null -> null
        isJsObject(schema) -> seenSchemas[schema]
        else -> seenPrimitives[schema]
    }

    private fun cacheSet(schema: Any?, model: CommonModel) {
        when {
            schema == null -> {}
            isJsObject(schema) -> seenSchemas[schema] = model
            else -> seenPrimitives[schema] = model
        }
    }

    /**
     * Transforms a schema into instances of CommonModel by processing all keywords from schema documents and infers the model definition.
     *
     * @param schema `InterpreterSchemaType`
     * @param options to control the interpret process
     */
    open fun interpret(
        schema: Any?,
        options: InterpreterOptions = defaultInterpreterOptions,
    ): CommonModel? {
        if (options.disableCache != true) {
            val cachedModel = cacheGet(schema)
            if (cachedModel != null) {
                return cachedModel
            }
        }
        //If it is a false validation schema return no CommonModel
        if (schema == false) {
            return null
        }
        val model = CommonModel()
        model.originalInput = schema
        if (options.disableCache != true) {
            cacheSet(schema, model)
        }
        this.interpretSchema(model, schema, options)
        return model
    }

    /**
     * Function to interpret a schema into a CommonModel.
     *
     * @param model
     * @param schema
     * @param interpreterOptions to control the interpret process
     */
    private fun interpretSchema(
        model: CommonModel,
        schema: Any?,
        interpreterOptions: InterpreterOptions = defaultInterpreterOptions,
    ) {
        if (schema == true) {
            model.setType(ALL_JSON_TYPES.toMutableList())
        } else if (isJsObject(schema)) {
            this.interpretSchemaObject(model, schema!!, interpreterOptions)
        }
    }

    private fun interpretSchemaObject(
        model: CommonModel,
        schema: Any,
        interpreterOptions: InterpreterOptions = defaultInterpreterOptions,
    ) {
        when (val type = jsGet(schema, "type")) {
            is String -> model.addTypes(type)
            is List<*> -> model.addTypes(type.filterIsInstance<String>())
        }
        // Handle nullable property from OpenAPI 3.0.x schemas
        if (jsHas(schema, "nullable") && jsGet(schema, "nullable") == true) {
            model.addTypes("null")
        }
        // copied (upstream keeps the input list by reference but never mutates it)
        (jsGet(schema, "required") as? List<*>)?.let { model.required = it.filterIsInstance<String>().toMutableList() }
        val format = jsGet(schema, "format")
        if (format is String && format.isNotEmpty()) {
            model.format = format
        }

        with(functions) {
            interpretPatternProperties(schema, model, this@Interpreter, interpreterOptions)
            interpretAdditionalItems(schema, model, this@Interpreter, interpreterOptions)
            interpretAdditionalProperties(schema, model, this@Interpreter, interpreterOptions)
            interpretItems(schema, model, this@Interpreter, interpreterOptions)
            interpretProperties(schema, model, this@Interpreter, interpreterOptions)
            interpretAllOf(schema, model, this@Interpreter, interpreterOptions)
            interpretOneOf(schema, model, this@Interpreter, interpreterOptions)
            interpretOneOfWithAllOf(schema, model, this@Interpreter, interpreterOptions)
            interpretOneOfWithProperties(schema, model, this@Interpreter, interpreterOptions)
            interpretAnyOf(schema, model, this@Interpreter, interpreterOptions)
            interpretDependencies(schema, model, this@Interpreter, interpreterOptions)
            interpretConst(schema, model, interpreterOptions)
            interpretEnum(schema, model)
            interpretThenElse(schema, model, this@Interpreter, interpreterOptions)

            interpretNot(schema, model, this@Interpreter, interpreterOptions)
        }

        //All schemas MUST have ids as we do not know how it will be generated and when it will be needed
        model.id = functions.interpretName(schema)?.takeIf { it.isNotEmpty() } ?: "anonymSchema${this.anonymCounter++}"
    }

    /**
     * Go through a schema and combine the interpreted models together.
     *
     * @param schema to go through
     * @param currentModel the current output
     * @param rootSchema the root schema to use as original schema when merged
     * @param interpreterOptions to control the interpret process
     */
    open fun interpretAndCombineSchema(
        schema: Any?,
        currentModel: CommonModel,
        rootSchema: Any?,
        interpreterOptions: InterpreterOptions = defaultInterpreterOptions,
        mergingOptions: MergingOptions = MergingOptions(),
    ) {
        // `typeof schema !== 'object'` (Kotlin null = undefined)
        if (!isJsObject(schema)) {
            return
        }
        val model = this.interpret(schema, interpreterOptions)
        if (model != null) {
            functions.mergeCommonModels(currentModel, model, rootSchema, IdentityMap(), mergingOptions)
        }
    }

    /**
     * Get the discriminator property name for the schema, if the schema has one
     *
     * Upstream: `AsyncapiV2Schema`/`SwaggerV2Schema` `discriminator`, `OpenapiV3Schema` `discriminator.propertyName`.
     * Those schema models are ported in M3.001-M3.003; until then no schema has a discriminator.
     *
     * @param schema
     * @returns discriminator name property
     */
    @Suppress("UNUSED_PARAMETER")
    open fun discriminatorProperty(schema: Any?): String? {
        // TODO(M3.001-M3.003): instanceof AsyncapiV2Schema / SwaggerV2Schema / OpenapiV3Schema
        return null
    }
}
