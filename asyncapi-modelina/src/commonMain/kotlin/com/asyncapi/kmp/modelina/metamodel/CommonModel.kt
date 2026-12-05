package com.asyncapi.kmp.modelina.metamodel

import com.asyncapi.kmp.modelina.jscompat.jsonValueEquals
import com.asyncapi.kmp.modelina.util.IdentityMap
import com.asyncapi.kmp.modelina.util.ModelLogger

// Upstream: src/models/CommonModel.ts
// Typed (D20, core-design §2). Graph node: shared/cyclic, identity only (rule 7). Nullable fields/collections
// keep upstream "undefined vs empty" (`{}`/`[]` are truthy in JS, so upstream `!x` is `x == null` here).
// Aliasing between models (`mergeTo.type = mergeFrom.type`, then in-place push) is kept on purpose.

internal class MergingOptions(
    /**
     * When models are merged, should merging models constrict the `merging to` model?
     * If false, `required` keyword would no longer be applied from the `merging from` model.
     */
    val constrictModels: Boolean = true,
)

/** Upstream `type: string | string[]`. [Many] holds a mutable list that merges may share between models. */
internal sealed interface TypeSpec {
    val names: List<String>
    operator fun contains(name: String): Boolean = name in names // QUIRK Q9 (fixed): equality, upstream substring for string type

    class One(val name: String) : TypeSpec {
        override val names: List<String> get() = listOf(name)
    }

    class Many(override val names: MutableList<String>) : TypeSpec
}

/** Upstream `items: CommonModel | CommonModel[]`. */
internal sealed interface Items {
    class Single(val model: CommonModel) : Items

    /** Dense list: gaps are filled (QUIRK Q14 (fixed)). Mutated in place; may be shared between models. */
    class Tuple(val models: MutableList<CommonModel>) : Items
}

/** A defined `const` (value may be JSON `null`). */
internal class ConstValue(val value: Any?)

/** Common internal representation for a model. */
internal class CommonModel {
    var id: String? = null
    var type: TypeSpec? = null
    var enum: MutableList<Any?>? = null
    var const: ConstValue? = null
    var discriminator: String? = null
    var items: Items? = null
    var properties: MutableMap<String, CommonModel>? = null
    var additionalProperties: CommonModel? = null
    var patternProperties: MutableMap<String, CommonModel>? = null
    var additionalItems: CommonModel? = null
    var required: MutableList<String>? = null
    var union: MutableList<CommonModel>? = null
    var extend: MutableList<CommonModel>? = null
    var format: String? = null

    /** Map-contract schema (`Map`) or `Boolean`. */
    var originalInput: Any? = null

    /** Retrieves data from originalInput by given key. */
    fun getFromOriginalInput(key: String): Any? = (originalInput as? Map<*, *>)?.get(key)

    /** Set the type of the model (`null` = undefined). */
    fun setType(type: String?) {
        this.type = type?.let { TypeSpec.One(it) }
    }

    /** Set the types of the model; [types] is kept by reference when it has 2+ entries, like upstream. */
    fun setType(types: MutableList<String>) {
        type = when (types.size) {
            0 -> null
            1 -> TypeSpec.One(types[0])
            else -> TypeSpec.Many(types)
        }
    }

    /** Removes types from model type. */
    fun removeType(typesToRemove: TypeSpec) {
        for (t in typesToRemove.names.toList()) removeType(t)
    }

    /** Removes a type from model type. */
    fun removeType(typeToRemove: String) {
        when (val type = type) {
            null -> {}
            is TypeSpec.One -> if (type.name == typeToRemove) setType(null)
            is TypeSpec.Many -> if (typeToRemove in type) setType(type.names.filterTo(ArrayList()) { it != typeToRemove })
        }
    }

    /** Adds types to the existing model types, keeping a single entry per type. */
    fun addTypes(types: List<String>) {
        for (t in types) addTypes(t)
    }

    /** Adds a type to the existing model types, keeping a single entry per type. */
    fun addTypes(type: String) {
        when (val current = this.type) {
            null -> this.type = TypeSpec.One(type)
            is TypeSpec.One -> if (current.name != type) this.type = TypeSpec.Many(mutableListOf(current.name, type))
            is TypeSpec.Many -> if (type !in current) current.names.add(type)
        }
    }

    /** Checks if given property name is required in object. */
    fun isRequired(propertyName: String): Boolean = required?.contains(propertyName) == true

    /**
     * Adds an item to the model. If items already exist the two are merged.
     *
     * @param originalInput corresponding input that got interpreted to this model
     */
    fun addItem(itemModel: CommonModel, originalInput: Any?, logger: ModelLogger = ModelLogger.NONE) {
        when (val current = items) {
            null -> items = Items.Single(itemModel)
            is Items.Single -> {
                logger.warn(
                    "While trying to add item to model ${jsStr(id)}, duplicate items found. Merging models together to form a unified item model.",
                    itemModel,
                    originalInput,
                    this,
                )
                items = Items.Single(mergeCommonModels(current.model, itemModel, originalInput, logger = logger))
            }
            // upstream merges the array as if it were a model; unreachable from the interpreter
            is Items.Tuple -> error("addItem on tuple items")
        }
    }

    /**
     * Adds a tuple item to the model. If an item already exists at [index] it is merged.
     *
     * @param originalInput corresponding input that got interpreted to this model
     */
    fun addItemTuple(tupleModel: CommonModel, originalInput: Any?, index: Int, logger: ModelLogger = ModelLogger.NONE) {
        var tuple = items as? Items.Tuple
        if (tuple == null) {
            logger.warn(
                "Trying to add item tuple to a non-tuple item, will drop existing item model",
                tupleModel,
                originalInput,
                index,
            )
            tuple = Items.Tuple(ArrayList())
        }
        val models = tuple.models
        val existingModelAtIndex = models.getOrNull(index)
        if (existingModelAtIndex != null) {
            logger.warn(
                // QUIRK Q10 (fixed): upstream single-quoted, prints `${index}` literally
                "Trying to add item tuple at index $index but it was already occupied, merging models",
                tupleModel,
                originalInput,
                index,
            )
            models[index] = mergeCommonModels(existingModelAtIndex, tupleModel, originalInput, logger = logger)
        } else {
            // QUIRK Q14 (fixed): upstream leaves a hole (sparse array, crashes later); gap = any-type model
            while (models.size < index) models.add(anyTypeModel())
            models.add(tupleModel)
        }
        items = tuple
    }

    /** Adds a union model to the model. */
    fun addItemUnion(unionModel: CommonModel) {
        val union = union
        if (union != null) union.add(unionModel) else this.union = mutableListOf(unionModel)
    }

    /** Add enum value to the model, without duplicates. */
    fun addEnum(enumValue: Any?) {
        val enum = enum ?: ArrayList<Any?>().also { enum = it }
        if (enum.none { jsonValueEquals(it, enumValue) }) enum.add(enumValue)
    }

    /** Remove enum values from model. */
    fun removeEnum(enumsToRemove: List<Any?>) {
        for (e in enumsToRemove) removeEnum(e)
    }

    /** Remove enum value from model (a list value removes each of its entries, like upstream). */
    fun removeEnum(enumToRemove: Any?) {
        if (enumToRemove is List<*>) return removeEnum(enumToRemove as List<Any?>)
        val enum = enum ?: return
        val filteredEnums = enum.filterTo(ArrayList()) { !jsonValueEquals(enumToRemove, it) }
        this.enum = filteredEnums.ifEmpty { null }
    }

    /**
     * Adds a property to the model. If the property already exist the two are merged.
     *
     * @param originalInput corresponding input that got interpreted to this model
     */
    fun addProperty(
        propertyName: String,
        propertyModel: CommonModel,
        originalInput: Any?,
        logger: ModelLogger = ModelLogger.NONE,
    ) {
        val properties = properties ?: LinkedHashMap<String, CommonModel>().also { properties = it }
        // QUIRK Q11 (obsolete): typed map lookup; upstream `{}[name]` also hits Object.prototype keys
        val existing = properties[propertyName]
        if (existing != null) {
            logger.warn(
                "While trying to add property to model, duplicate properties found. Merging models together for property $propertyName",
                propertyModel,
                originalInput,
                this,
            )
            properties[propertyName] = mergeCommonModels(existing, propertyModel, originalInput, logger = logger)
        } else {
            properties[propertyName] = propertyModel
        }
    }

    /**
     * Adds additionalProperty to the model. If another model already exist the two are merged.
     *
     * @param originalInput corresponding input that got interpreted to this model
     */
    fun addAdditionalProperty(
        additionalPropertiesModel: CommonModel,
        originalInput: Any?,
        logger: ModelLogger = ModelLogger.NONE,
    ) {
        val existing = additionalProperties
        if (existing != null) {
            logger.warn(
                "While trying to add additionalProperties to model, but it is already present, merging models together",
                additionalPropertiesModel,
                originalInput,
                this,
            )
            additionalProperties = mergeCommonModels(existing, additionalPropertiesModel, originalInput, logger = logger)
        } else {
            additionalProperties = additionalPropertiesModel
        }
    }

    /**
     * Adds a patternProperty to the model. If the pattern already exist the two models are merged.
     *
     * @param originalInput corresponding input that got interpreted to this model
     */
    fun addPatternProperty(
        pattern: String,
        patternModel: CommonModel,
        originalInput: Any?,
        logger: ModelLogger = ModelLogger.NONE,
    ) {
        val patternProperties = patternProperties ?: LinkedHashMap<String, CommonModel>().also { patternProperties = it }
        val existing = patternProperties[pattern]
        if (existing != null) {
            logger.warn(
                "While trying to add patternProperty to model, duplicate patterns found. Merging pattern models together for pattern $pattern",
                patternModel,
                originalInput,
                this,
            )
            patternProperties[pattern] = mergeCommonModels(existing, patternModel, originalInput, logger = logger)
        } else {
            patternProperties[pattern] = patternModel
        }
    }

    /**
     * Adds additionalItems to the model. If another model already exist the two are merged.
     *
     * @param originalInput corresponding input that got interpreted to this model
     */
    fun addAdditionalItems(
        additionalItemsModel: CommonModel,
        originalInput: Any?,
        logger: ModelLogger = ModelLogger.NONE,
    ) {
        val existing = additionalItems
        if (existing != null) {
            logger.warn(
                "While trying to add additionalItems to model, but it is already present, merging models together",
                additionalItemsModel,
                originalInput,
                this,
            )
            additionalItems = mergeCommonModels(existing, additionalItemsModel, originalInput, logger = logger)
        } else {
            additionalItems = additionalItemsModel
        }
    }

    /**
     * Adds another model this model should extend.
     * Only allowed if the other model has an id and is not already being extended.
     */
    fun addExtendedModel(extendedModel: CommonModel, logger: ModelLogger = ModelLogger.NONE) {
        if (extendedModel.id == null || extendedModel.hasAnonymousId()) {
            logger.error(
                "Found no \$id for allOf model and cannot extend the existing model, this should never happen.",
                this,
                extendedModel,
            )
            return
        }
        if (extend?.any { it.id == extendedModel.id } == true) {
            logger.info("${jsStr(id)} model already extends model ${extendedModel.id}.", this, extendedModel)
            return
        }
        val extend = extend ?: ArrayList<CommonModel>().also { extend = it }
        extend.add(extendedModel)
    }

    /**
     * Identity-preserving deep copy of the model graph (upstream `CommonModel.toCommonModel`).
     * `enum`, `const` and `originalInput` are kept as is (QUIRK Q12 (fixed): upstream deep-copies `const`).
     */
    fun deepCopy(): CommonModel = deepCopy(IdentityMap())

    private fun deepCopy(seen: IdentityMap<CommonModel, CommonModel>): CommonModel {
        seen[this]?.let { return it }
        val copy = CommonModel()
        seen[this] = copy
        copy.id = id
        copy.type = when (val t = type) {
            null -> null
            is TypeSpec.One -> t
            is TypeSpec.Many -> TypeSpec.Many(t.names.toMutableList())
        }
        copy.enum = enum
        copy.const = const
        copy.discriminator = discriminator
        copy.items = when (val i = items) {
            null -> null
            is Items.Single -> Items.Single(i.model.deepCopy(seen))
            is Items.Tuple -> Items.Tuple(i.models.mapTo(ArrayList()) { it.deepCopy(seen) })
        }
        copy.properties = properties?.let { copyMap(it, seen) }
        copy.additionalProperties = additionalProperties?.deepCopy(seen)
        copy.patternProperties = patternProperties?.let { copyMap(it, seen) }
        copy.additionalItems = additionalItems?.deepCopy(seen)
        copy.required = required?.toMutableList()
        copy.union = union?.mapTo(ArrayList()) { it.deepCopy(seen) }
        copy.extend = extend?.mapTo(ArrayList()) { it.deepCopy(seen) }
        copy.format = format
        copy.originalInput = originalInput
        return copy
    }

    private fun copyMap(map: Map<String, CommonModel>, seen: IdentityMap<CommonModel, CommonModel>) =
        map.entries.associateTo(LinkedHashMap()) { (k, v) -> k to v.deepCopy(seen) }

    internal fun hasAnonymousId(): Boolean = id?.contains("anonymous_schema") == true
}

/** All JSON types (`true` schema / tuple gap). */
internal val ALL_JSON_TYPES: List<String> = listOf("object", "string", "number", "array", "boolean", "null", "integer")

private fun anyTypeModel(): CommonModel = CommonModel().apply { setType(ALL_JSON_TYPES.toMutableList()) }

/**
 * Merge [mergeFrom] into [mergeTo]: only merge if left side is undefined and right side is set OR both sides are defined.
 *
 * @param originalInput corresponding input that got interpreted to this model
 */
internal fun mergeCommonModels(
    mergeTo: CommonModel?,
    mergeFrom: CommonModel,
    originalInput: Any?,
    options: MergingOptions = MergingOptions(),
    alreadyIteratedModels: IdentityMap<CommonModel, CommonModel> = IdentityMap(),
    logger: ModelLogger = ModelLogger.NONE,
): CommonModel {
    if (mergeTo == null) return mergeFrom
    logger.debug("Merging model ${idOrUnknown(mergeFrom)} into ${idOrUnknown(mergeTo)}", mergeTo, mergeFrom, originalInput)
    alreadyIteratedModels[mergeFrom]?.let { return it }
    alreadyIteratedModels[mergeFrom] = mergeTo

    mergeAdditionalProperties(mergeTo, mergeFrom, originalInput, alreadyIteratedModels, options, logger)
    mergePatternProperties(mergeTo, mergeFrom, originalInput, alreadyIteratedModels, options, logger)
    mergeAdditionalItems(mergeTo, mergeFrom, originalInput, alreadyIteratedModels, options, logger)
    mergeProperties(mergeTo, mergeFrom, originalInput, alreadyIteratedModels, options, logger)
    mergeItems(mergeTo, mergeFrom, originalInput, alreadyIteratedModels, options, logger)
    mergeTypes(mergeTo, mergeFrom)

    mergeFrom.enum?.let { fromEnum ->
        val merged = ArrayList<Any?>()
        for (v in mergeTo.enum.orEmpty() + fromEnum) if (merged.none { jsonValueEquals(it, v) }) merged.add(v)
        mergeTo.enum = merged
    }

    // QUIRK Q13 (fixed): a defined const (also falsy or JSON null) wins; upstream `||` replaces 0/false/""
    mergeTo.const = mergeTo.const ?: mergeFrom.const

    val fromRequired = mergeFrom.required
    if (fromRequired != null && options.constrictModels) {
        mergeTo.required = (mergeTo.required.orEmpty() + fromRequired).distinct().toMutableList()
    }

    mergeTo.format = mergeTo.format.nonEmpty() ?: mergeFrom.format
    mergeTo.id = if (mergeTo.hasAnonymousId() && !mergeFrom.hasAnonymousId()) {
        mergeFrom.id
    } else {
        mergeTo.id.nonEmpty() ?: mergeFrom.id
    }
    mergeTo.extend = mergeTo.extend ?: mergeFrom.extend
    mergeTo.originalInput = originalInput
    return mergeTo
}

/** Merge two common model properties together. */
private fun mergeProperties(
    mergeTo: CommonModel,
    mergeFrom: CommonModel,
    originalInput: Any?,
    alreadyIteratedModels: IdentityMap<CommonModel, CommonModel>,
    options: MergingOptions,
    logger: ModelLogger,
) {
    if (mergeTo.properties == null) {
        mergeTo.properties = mergeFrom.properties
        return
    }
    val fromProperties = mergeFrom.properties ?: return
    mergeTo.properties = LinkedHashMap(mergeTo.properties!!)

    // `mergeTo.properties` is re-read on each access: nested merges of cyclic graphs may replace it, like upstream
    for ((propName, propValue) in fromProperties.entries.toList()) {
        val existing = mergeTo.properties!![propName]
        if (existing == null) {
            mergeTo.properties!![propName] = propValue
            continue
        }
        logger.warn(
            "Found duplicate properties $propName for model. Model property from ${idOrUnknown(mergeFrom)} merged into ${idOrUnknown(mergeTo)}",
            mergeTo,
            mergeFrom,
            originalInput,
        )
        // deep copy of the mergeTo model if its id is anonymous, to avoid carrying over properties to other models
        val mergeToModel = if (existing.hasAnonymousId()) existing.deepCopy() else existing
        val mergedModel = mergeCommonModels(mergeToModel, propValue, originalInput, options, alreadyIteratedModels, logger)
        // QUIRK Q13 (fixed): any defined const is re-applied; upstream `if (propValue.const)` skips falsy ones
        val const = propValue.const
        mergeTo.properties!![propName] = if (const != null) mergedModel.deepCopy().also { it.const = const } else mergedModel
    }
}

/** Merge two common model additionalProperties together. */
private fun mergeAdditionalProperties(
    mergeTo: CommonModel,
    mergeFrom: CommonModel,
    originalInput: Any?,
    alreadyIteratedModels: IdentityMap<CommonModel, CommonModel>,
    options: MergingOptions,
    logger: ModelLogger,
) {
    val from = mergeFrom.additionalProperties ?: return
    val to = mergeTo.additionalProperties
    if (to == null) {
        mergeTo.additionalProperties = from
        return
    }
    logger.warn(
        "Found duplicate additionalProperties for model. additionalProperties from ${idOrUnknown(mergeFrom)} merged into ${idOrUnknown(mergeTo)}",
        mergeTo,
        mergeFrom,
        originalInput,
    )
    mergeTo.additionalProperties = mergeCommonModels(to, from, originalInput, options, alreadyIteratedModels, logger)
}

/** Merge two common model additionalItems together. */
private fun mergeAdditionalItems(
    mergeTo: CommonModel,
    mergeFrom: CommonModel,
    originalInput: Any?,
    alreadyIteratedModels: IdentityMap<CommonModel, CommonModel>,
    options: MergingOptions,
    logger: ModelLogger,
) {
    val from = mergeFrom.additionalItems ?: return
    val to = mergeTo.additionalItems
    if (to == null) {
        mergeTo.additionalItems = from
        return
    }
    logger.warn(
        "Found duplicate additionalItems for model. additionalItems from ${idOrUnknown(mergeFrom)} merged into ${idOrUnknown(mergeTo)}",
        mergeTo,
        mergeFrom,
        originalInput,
    )
    mergeTo.additionalItems = mergeCommonModels(to, from, originalInput, options, alreadyIteratedModels, logger)
}

/** Merge items together, prefer tuples over simple array since it is more strict. */
private fun mergeItems(
    mergeTo: CommonModel,
    mergeFrom: CommonModel,
    originalInput: Any?,
    alreadyIteratedModels: IdentityMap<CommonModel, CommonModel>,
    options: MergingOptions,
    logger: ModelLogger,
) {
    val fromItems = mergeFrom.items ?: return
    if (fromItems is Items.Tuple && fromItems.models.isEmpty()) return
    val toItems = mergeTo.items
    if (toItems == null) {
        mergeTo.items = fromItems
        return
    }
    when {
        // neither is a tuple
        fromItems is Items.Single && toItems is Items.Single ->
            mergeTo.items = Items.Single(
                mergeCommonModels(toItems.model, fromItems.model, originalInput, options, alreadyIteratedModels, logger),
            )
        // both are tuples: merge per index, in place (the list may be shared)
        fromItems is Items.Tuple && toItems is Items.Tuple -> {
            var index = 0
            while (index < fromItems.models.size) { // live iteration, like upstream
                val target = (mergeTo.items as Items.Tuple).models // JS evaluates the assignment target first
                val merged = mergeCommonModels(
                    toItems.models.getOrNull(index),
                    fromItems.models[index],
                    originalInput,
                    options,
                    alreadyIteratedModels,
                    logger,
                )
                if (index < target.size) target[index] = merged else target.add(merged)
                index++
            }
        }
        // mergeFrom is a tuple and mergeTo is not: the tuple is prioritized
        fromItems is Items.Tuple -> mergeTo.items = fromItems
        // mergeFrom is not a tuple and mergeTo is: do nothing
        else -> {}
    }
}

/** Merge two common model pattern properties together. */
private fun mergePatternProperties(
    mergeTo: CommonModel,
    mergeFrom: CommonModel,
    originalInput: Any?,
    alreadyIteratedModels: IdentityMap<CommonModel, CommonModel>,
    options: MergingOptions,
    logger: ModelLogger,
) {
    val from = mergeFrom.patternProperties ?: return
    val to = mergeTo.patternProperties
    if (to == null) {
        mergeTo.patternProperties = from
        return
    }
    for ((pattern, patternModel) in from.entries.toList()) {
        val existing = to[pattern]
        if (existing != null) {
            logger.warn(
                "Found duplicate pattern $pattern for model. Model pattern for ${idOrUnknown(mergeFrom)} merged into ${idOrUnknown(mergeTo)}",
                mergeTo,
                mergeFrom,
                originalInput,
            )
            to[pattern] = mergeCommonModels(existing, patternModel, originalInput, options, alreadyIteratedModels, logger)
        } else {
            to[pattern] = patternModel
        }
    }
}

/** Merge types together, only adding the types that do not already exist. */
private fun mergeTypes(mergeTo: CommonModel, mergeFrom: CommonModel) {
    val fromType = mergeFrom.type ?: return
    if (mergeTo.type == null) {
        mergeTo.type = fromType // shared, like upstream
        return
    }
    for (type in fromType.names.toList()) {
        when (val toType = mergeTo.type!!) {
            is TypeSpec.One -> if (toType.name != type) mergeTo.type = TypeSpec.Many(mutableListOf(toType.name, type))
            is TypeSpec.Many -> if (type !in toType) toType.names.add(type)
        }
    }
}

private fun String?.nonEmpty(): String? = this?.takeIf { it.isNotEmpty() }

/** `${model.$id || 'unknown'}` */
private fun idOrUnknown(model: CommonModel): String = model.id.nonEmpty() ?: "unknown"

/** `${value}` for an optional string (undefined -> "undefined"). */
private fun jsStr(value: String?): String = value ?: "undefined"
