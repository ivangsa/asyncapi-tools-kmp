package com.asyncapi.kmp.modelina.input

import com.asyncapi.kmp.modelina.jscompat.jsonStringify
import com.asyncapi.kmp.modelina.metamodel.AnyModel
import com.asyncapi.kmp.modelina.metamodel.ArrayModel
import com.asyncapi.kmp.modelina.metamodel.BooleanModel
import com.asyncapi.kmp.modelina.metamodel.CommonModel
import com.asyncapi.kmp.modelina.metamodel.ConstOption
import com.asyncapi.kmp.modelina.metamodel.DictionaryModel
import com.asyncapi.kmp.modelina.metamodel.DictionarySerialization
import com.asyncapi.kmp.modelina.metamodel.DiscriminatorOption
import com.asyncapi.kmp.modelina.metamodel.EnumModel
import com.asyncapi.kmp.modelina.metamodel.EnumValueModel
import com.asyncapi.kmp.modelina.metamodel.FloatModel
import com.asyncapi.kmp.modelina.metamodel.IntegerModel
import com.asyncapi.kmp.modelina.metamodel.Items
import com.asyncapi.kmp.modelina.metamodel.JsonSchemaOptions
import com.asyncapi.kmp.modelina.metamodel.MetaModel
import com.asyncapi.kmp.modelina.metamodel.MetaModelOptions
import com.asyncapi.kmp.modelina.metamodel.ObjectModel
import com.asyncapi.kmp.modelina.metamodel.ObjectPropertyModel
import com.asyncapi.kmp.modelina.metamodel.StringModel
import com.asyncapi.kmp.modelina.metamodel.TupleModel
import com.asyncapi.kmp.modelina.metamodel.TupleValueModel
import com.asyncapi.kmp.modelina.metamodel.TypeSpec
import com.asyncapi.kmp.modelina.metamodel.UnionModel
import com.asyncapi.kmp.modelina.util.IdentityMap
import com.asyncapi.kmp.modelina.util.ModelLogger

// Upstream: src/helpers/CommonModelToMetaModel.ts
// Converter order and caching (which converters cache, which overwrite) kept: they decide model sharing in cycles.

/** Converts a [CommonModel] graph into a [MetaModel] graph. One instance per conversion run (shared cache). */
internal class CommonModelToMetaModel(
    private val options: JsonSchemaOptions = JsonSchemaOptions(),
    private val logger: ModelLogger = ModelLogger.NONE,
) {
    private val alreadySeenModels = IdentityMap<CommonModel, MetaModel>()

    fun convert(model: CommonModel): MetaModel {
        alreadySeenModels[model]?.let { return it }
        val name = model.id?.takeIf { it.isNotEmpty() } ?: "undefined"
        return toUnion(model, name)
            ?: toAny(model, name)
            ?: toEnum(model, name)
            ?: toObject(model, name)
            ?: toDictionary(model, name)
            ?: toTuple(model, name)
            ?: toArray(model, name)
            ?: toStringModel(model, name)
            ?: toFloat(model, name)
            ?: toInteger(model, name)
            ?: toBoolean(model, name)
            ?: run {
                logger.warn("Failed to convert $name to MetaModel, defaulting to AnyModel")
                AnyModel(name, model.originalInput, metaModelOptions(model))
            }
    }

    private fun metaModelOptions(model: CommonModel): MetaModelOptions {
        val options = MetaModelOptions()
        val enum = model.enum
        // QUIRK Q15 (fixed): upstream `if (commonModel.const)` drops falsy consts (0, false, "", null).
        val const = model.const
        if (const != null) {
            options.const = ConstOption(const.value)
        } else if (this.options.interpretSingleEnumAsConst && enum != null && enum.size == 1) {
            options.const = ConstOption(enum[0])
        }
        options.isNullable = model.type.let { it is TypeSpec.Many && "null" in it }
        model.discriminator?.takeIf { it.isNotEmpty() }?.let { options.discriminator = DiscriminatorOption(it) }
        model.format?.takeIf { it.isNotEmpty() }?.let { options.format = it }
        return options
    }

    /** Has an enum; a single value counts only when it is not interpreted as const. */
    private fun isEnumModel(model: CommonModel, interpretSingleEnumAsConst: Boolean = false): Boolean {
        val enum = model.enum ?: return false
        return !(enum.size <= 1 && interpretSingleEnumAsConst)
    }

    private fun shouldBeAnyType(model: CommonModel): Boolean {
        val type = model.type as? TypeSpec.Many ?: return false
        val containsAllTypesButNull = type.names.size >= 6 && "null" !in type
        return containsAllTypesButNull || type.names.size == 7
    }

    // QUIRK Q9 (fixed): upstream `type?.includes(name)` is a substring match for a string type.
    private fun hasType(model: CommonModel, name: String): Boolean = model.type?.contains(name) == true

    /**
     * Converts a CommonModel into multiple models wrapped in a union model.
     *
     * Because a CommonModel might contain multiple models, it's name for each of those models would be the same,
     * instead we slightly change the model name. Each model has it's type as a name prepended to the union name.
     */
    private fun toUnion(model: CommonModel, name: String): UnionModel? {
        val type = model.type
        val unionModels = model.union
        // Should not create union from two types where one is null
        val containsTypeWithNull = type is TypeSpec.Many && type.names.size == 2 && "null" in type
        val containsSimpleTypeUnion = type is TypeSpec.Many && type.names.size > 1 && !containsTypeWithNull
        if ((!containsSimpleTypeUnion && unionModels == null) ||
            isEnumModel(model) ||
            shouldBeAnyType(model) ||
            containsTypeWithNull
        ) {
            return null
        }
        val unionModel = UnionModel(name, model.originalInput, metaModelOptions(model), mutableListOf())
        //cache model before continuing
        if (!alreadySeenModels.containsKey(model)) alreadySeenModels[model] = unionModel

        // Has multiple types, so convert to union
        if (unionModels != null) {
            for (unionCommonModel in unionModels) {
                val unionType = unionCommonModel.type
                val isSingleNullType = unionType?.names == listOf("null")
                if (isSingleNullType) {
                    unionModel.options.isNullable = true
                } else {
                    unionModel.union.add(convert(unionCommonModel))
                }
            }
            return unionModel
        }

        // Has simple union types
        // Each must have a different name then the root union model, as it otherwise clashes when code is generated
        listOfNotNull(
            toEnum(model, "${name}_enum"),
            toObject(model, "${name}_object"),
            toDictionary(model, "${name}_dictionary"),
            toTuple(model, "${name}_tuple"),
            toArray(model, "${name}_array"),
            toStringModel(model, "${name}_string"),
            toFloat(model, "${name}_float"),
            toInteger(model, "${name}_integer"),
            toBoolean(model, "${name}_boolean"),
        ).forEach { unionModel.union.add(it) }
        return unionModel
    }

    private fun toStringModel(model: CommonModel, name: String): StringModel? =
        if (hasType(model, "string")) StringModel(name, model.originalInput, metaModelOptions(model)) else null

    private fun toAny(model: CommonModel, name: String): AnyModel? {
        if (model.type !is TypeSpec.Many || !shouldBeAnyType(model)) return null
        val originalInput = when (val input = model.originalInput) {
            is Map<*, *>, is List<*> -> input
            else -> linkedMapOf("value" to input) // `true` schema or none; primitives have no `description`
        }
        return AnyModel(name, originalInput, metaModelOptions(model))
    }

    private fun toInteger(model: CommonModel, name: String): IntegerModel? =
        if (hasType(model, "integer")) IntegerModel(name, model.originalInput, metaModelOptions(model)) else null

    private fun toFloat(model: CommonModel, name: String): FloatModel? =
        if (hasType(model, "number")) FloatModel(name, model.originalInput, metaModelOptions(model)) else null

    private fun toEnum(model: CommonModel, name: String): EnumModel? {
        if (!isEnumModel(model, options.interpretSingleEnumAsConst)) return null
        val values = model.enum.orEmpty().mapTo(mutableListOf()) { value ->
            if (value is String) EnumValueModel(value, value) else EnumValueModel(jsonStringify(value), value)
        }
        return EnumModel(name, model.originalInput, metaModelOptions(model), values)
    }

    private fun toBoolean(model: CommonModel, name: String): BooleanModel? =
        if (hasType(model, "boolean")) BooleanModel(name, model.originalInput, metaModelOptions(model)) else null

    /**
     * Determine whether we have a dictionary or an object. because in some cases inputs might be:
     * `{ "type": "object", "additionalProperties": { "$ref": "#" } }` which is to be interpreted as a dictionary not
     * an object model.
     */
    private fun isDictionary(model: CommonModel): Boolean =
        model.properties.isNullOrEmpty() && model.additionalProperties != null

    /** The original inputs of additionalProperties and patternProperties. */
    private fun originalInputFromAdditionalAndPatterns(model: CommonModel): MutableList<Any?> {
        val originalInputs = mutableListOf<Any?>()
        model.additionalProperties?.let { originalInputs.add(it.originalInput) }
        model.patternProperties?.values?.forEach { originalInputs.add(it.originalInput) }
        return originalInputs
    }

    /** The value model of additionalProperties and patternProperties: a single model or a union, by model name. */
    private fun convertAdditionalAndPatterns(model: CommonModel, name: String): MetaModel {
        val modelsAsValue = LinkedHashMap<String, MetaModel>()
        model.additionalProperties?.let { convert(it).let { m -> modelsAsValue[m.name] = m } }
        model.patternProperties?.values?.forEach { convert(it).let { m -> modelsAsValue[m.name] = m } }
        if (modelsAsValue.size == 1) return modelsAsValue.values.first()
        return UnionModel(
            name,
            originalInputFromAdditionalAndPatterns(model),
            metaModelOptions(model),
            modelsAsValue.values.toMutableList(),
        )
    }

    private fun toDictionary(model: CommonModel, name: String): DictionaryModel? {
        if (!isDictionary(model)) return null
        val originalInput = originalInputFromAdditionalAndPatterns(model)
        val keyModel = StringModel(name, originalInput, MetaModelOptions())
        val valueModel = convertAdditionalAndPatterns(model, name)
        val input = linkedMapOf<String, Any?>("originalInput" to originalInput)
        val schema = model.originalInput as? Map<*, *>
        if (schema != null && schema.containsKey("description")) input["description"] = schema["description"]
        return DictionaryModel(name, input, metaModelOptions(model), keyModel, valueModel, DictionarySerialization.NORMAL)
    }

    private fun toObject(model: CommonModel, name: String): ObjectModel? {
        if (!hasType(model, "object") || isDictionary(model)) return null
        val metaModel = ObjectModel(name, model.originalInput, metaModelOptions(model), LinkedHashMap())
        //cache model before continuing
        if (!alreadySeenModels.containsKey(model)) alreadySeenModels[model] = metaModel

        model.properties?.forEach { (propertyName, prop) ->
            metaModel.properties[propertyName] = ObjectPropertyModel(propertyName, model.isRequired(propertyName), convert(prop))
        }

        val extend = model.extend
        if (!extend.isNullOrEmpty()) {
            metaModel.options.extend = extend.mapTo(mutableListOf()) { convert(it) }
        }

        if (model.additionalProperties != null || model.patternProperties != null) {
            var propertyName = options.propertyNameForAdditionalProperties
            while (metaModel.properties.containsKey(propertyName)) {
                propertyName = "reserved_$propertyName"
            }
            val originalInput = originalInputFromAdditionalAndPatterns(model)
            val keyModel = StringModel(propertyName, originalInput, metaModelOptions(model))
            val valueModel = convertAdditionalAndPatterns(model, propertyName)
            val dictionaryModel = DictionaryModel(
                propertyName,
                originalInput,
                metaModelOptions(model),
                keyModel,
                valueModel,
                DictionarySerialization.UNWRAP,
            )
            metaModel.properties[propertyName] = ObjectPropertyModel(propertyName, false, dictionaryModel)
        }
        return metaModel
    }

    private fun toArray(model: CommonModel, name: String): ArrayModel? {
        if (!hasType(model, "array")) return null

        //items single type = normal array
        //items not sat = normal array, any type
        when (val items = model.items) {
            null, is Items.Single -> {
                val placeholderModel = AnyModel("", null, metaModelOptions(model))
                val metaModel = ArrayModel(name, model.originalInput, metaModelOptions(model), placeholderModel)
                alreadySeenModels[model] = metaModel
                if (items is Items.Single) metaModel.valueModel = convert(items.model)
                return metaModel
            }
            is Items.Tuple -> {
                val valueModel = UnionModel("union", model.originalInput, metaModelOptions(model), mutableListOf())
                val metaModel = ArrayModel(name, model.originalInput, metaModelOptions(model), valueModel)
                alreadySeenModels[model] = metaModel
                for (itemModel in items.models) valueModel.union.add(convert(itemModel))
                model.additionalItems?.let { valueModel.union.add(convert(it)) }
                return metaModel
            }
        }
    }

    private fun toTuple(model: CommonModel, name: String): TupleModel? {
        val items = model.items
        //item multiple types + additionalItems not sat = tuple of item type
        if (!hasType(model, "array") || items !is Items.Tuple || model.additionalItems != null) return null
        val tupleModel = TupleModel(name, model.originalInput, metaModelOptions(model), mutableListOf())
        alreadySeenModels[model] = tupleModel
        items.models.forEachIndexed { i, item -> tupleModel.tuple.add(TupleValueModel(i, convert(item))) }
        return tupleModel
    }
}

/** Converts [model] into a [MetaModel] (upstream `convertToMetaModel`). */
internal fun convertToMetaModel(
    model: CommonModel,
    options: JsonSchemaOptions = JsonSchemaOptions(),
    logger: ModelLogger = ModelLogger.NONE,
): MetaModel = CommonModelToMetaModel(options, logger).convert(model)
