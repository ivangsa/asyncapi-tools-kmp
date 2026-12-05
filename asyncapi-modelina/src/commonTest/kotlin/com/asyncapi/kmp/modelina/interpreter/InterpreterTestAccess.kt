package com.asyncapi.kmp.modelina.interpreter

import com.asyncapi.kmp.modelina.metamodel.CommonModel
import com.asyncapi.kmp.modelina.metamodel.Items
import com.asyncapi.kmp.modelina.metamodel.TypeSpec
import com.asyncapi.kmp.modelina.util.ModelLogger

// Test access to the interpreter and CommonModel (R.003). Behavior specs read models only through this
// file, so internal redesigns (typed CommonModel R.004, InterpretContext R.005) only change this file.

/** JSON object literal (map contract). */
internal fun obj(vararg pairs: Pair<String, Any?>): MutableMap<String, Any?> = linkedMapOf(*pairs)

/** JSON array literal. */
internal fun arr(vararg items: Any?): MutableList<Any?> = mutableListOf(*items)

/** Interpret [schema] with a fresh (or given) interpreter and the given options. */
internal fun interpretSchema(
    schema: Any?,
    allowInheritance: Boolean = false,
    ignoreAdditionalProperties: Boolean = false,
    ignoreAdditionalItems: Boolean = false,
    disableCache: Boolean = false,
    dialect: SchemaDialect = SchemaDialect.DRAFT7,
    logger: ModelLogger = ModelLogger.NONE,
    interpreter: Interpreter = Interpreter(dialect, logger),
): CommonModel? = interpreter.interpret(
    schema,
    InterpretContext(
        allowInheritance = allowInheritance,
        ignoreAdditionalProperties = ignoreAdditionalProperties,
        ignoreAdditionalItems = ignoreAdditionalItems,
        disableCache = disableCache,
    ),
)

/** Interpret [schema] and merge it into [model] (`interpretAndCombineSchema`). */
internal fun combineSchema(schema: Any?, model: CommonModel, rootSchema: Any?, interpreter: Interpreter = Interpreter()) =
    interpreter.interpretAndCombine(schema, model, rootSchema)

/** Fresh empty model. */
internal fun emptyModel(): CommonModel = CommonModel()

/** `type` with its upstream shape: `String`, `List<String>` or `null`. */
internal val CommonModel.typeValue: Any? get() = when (val t = type) {
    null -> null
    is TypeSpec.One -> t.name
    is TypeSpec.Many -> t.names
}
internal val CommonModel.enumValues: List<Any?>? get() = enum
internal val CommonModel.hasConst: Boolean get() = const != null
internal val CommonModel.constValue: Any? get() = const?.value
internal val CommonModel.requiredNames: List<String>? get() = required
internal val CommonModel.formatValue: String? get() = format
internal val CommonModel.discriminatorName: String? get() = discriminator
internal val CommonModel.input: Any? get() = originalInput
internal val CommonModel.propertyNames: List<String>? get() = properties?.keys?.toList()
internal fun CommonModel.property(name: String): CommonModel? = properties?.get(name)
internal val CommonModel.patternNames: List<String>? get() = patternProperties?.keys?.toList()
internal fun CommonModel.patternProperty(pattern: String): CommonModel? = patternProperties?.get(pattern)
internal val CommonModel.additionalPropertiesModel: CommonModel? get() = additionalProperties
internal val CommonModel.additionalItemsModel: CommonModel? get() = additionalItems

/** `items` when it is a single model. */
internal val CommonModel.itemModel: CommonModel? get() = (items as? Items.Single)?.model

/** `items` when it is a tuple. */
internal val CommonModel.tupleModels: List<CommonModel>? get() = (items as? Items.Tuple)?.models
internal val CommonModel.unionModels: List<CommonModel>? get() = union
internal val CommonModel.extendModels: List<CommonModel>? get() = extend

/** All JSON types (`true` schema). */
internal val ALL_TYPES = listOf("object", "string", "number", "array", "boolean", "null", "integer")
