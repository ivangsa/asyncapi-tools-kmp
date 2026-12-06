package com.asyncapi.kmp.modelina.input

import com.asyncapi.kmp.modelina.jscompat.jsonStringify
import com.asyncapi.kmp.modelina.metamodel.AnyModel
import com.asyncapi.kmp.modelina.metamodel.ArrayModel
import com.asyncapi.kmp.modelina.metamodel.BooleanModel
import com.asyncapi.kmp.modelina.metamodel.DictionaryModel
import com.asyncapi.kmp.modelina.metamodel.EnumModel
import com.asyncapi.kmp.modelina.metamodel.EnumValueModel
import com.asyncapi.kmp.modelina.metamodel.FloatModel
import com.asyncapi.kmp.modelina.metamodel.IntegerModel
import com.asyncapi.kmp.modelina.metamodel.MetaModel
import com.asyncapi.kmp.modelina.metamodel.MetaModelOptions
import com.asyncapi.kmp.modelina.metamodel.ObjectModel
import com.asyncapi.kmp.modelina.metamodel.ObjectPropertyModel
import com.asyncapi.kmp.modelina.metamodel.StringModel
import com.asyncapi.kmp.modelina.metamodel.UnionModel
import com.asyncapi.kmp.modelina.util.IdentityMap
import com.asyncapi.kmp.modelina.util.ModelLogger

/**
 * Converts an Avro schema (map-contract value) into a [MetaModel]. Used by [AvroSchemaInputProcessor]; also the
 * entry point for any other processor that has a raw Avro schema.
 *
 * Models' `originalInput` is `null`: upstream reads an `originalInput` key of the Avro schema, absent in real input.
 *
 * @param name name of the model when [schema] has none (QUIRK Q51: upstream uses `"undefined"`)
 */
internal fun avroToMetaModel(schema: Map<*, *>, logger: ModelLogger = ModelLogger.NONE, name: String = "undefined"): MetaModel =
    AvroToMetaModel(logger).convert(AvroSchema(schema), name)

/**
 * Upstream: src/helpers/AvroToMetaModel.ts. One instance per conversion: [seen] is upstream `alreadySeenModels`
 * (keyed by schema identity, rule 7).
 *
 * Type checks are made in upstream order (object, array, boolean, string, integer, float, enum, union, dictionary);
 * the first match wins, so e.g. `["string", "int"]` is a string model and a union model is only built from type
 * lists none of the others matched.
 */
private class AvroToMetaModel(private val logger: ModelLogger) {
    private val seen = IdentityMap<Map<*, *>, MetaModel>()

    /** @param fallbackName name when [schema] has none: the enclosing schema's name (QUIRK Q51 (fixed)) */
    fun convert(schema: AvroSchema, fallbackName: String): MetaModel {
        seen[schema.raw]?.let { return it }
        val name = schema.name ?: fallbackName
        if (shouldBeAnyType(schema)) return AnyModel(name, null, options(schema))
        schema.nestedType?.let { return convert(it, name) }
        return toObjectModel(schema, name)
            ?: toArrayModel(schema, name)
            ?: toBooleanModel(schema, name)
            ?: toStringModel(schema, name)
            ?: toIntegerModel(schema, name)
            ?: toFloatModel(schema, name)
            ?: toEnumModel(schema, name)
            ?: toUnionModel(schema, name)
            ?: toDictionaryModel(schema, name)
            ?: run {
                logger.warn("Failed to convert to MetaModel, defaulting to AnyModel.")
                AnyModel(name, null, options(schema))
            }
    }

    private fun options(schema: AvroSchema) = MetaModelOptions(isNullable = schema.isNullable)

    /** A type list with (almost) every type: at least 8 without `"null"`, or 10. */
    private fun shouldBeAnyType(schema: AvroSchema): Boolean {
        val size = schema.typeListSize
        return (size >= 8 && !schema.hasType("null")) || size == 10
    }

    private fun toBooleanModel(schema: AvroSchema, name: String): BooleanModel? =
        if (schema.hasType("boolean")) BooleanModel(name, null, options(schema)) else null

    private fun toIntegerModel(schema: AvroSchema, name: String): IntegerModel? =
        if (schema.hasType("int") || schema.hasType("long")) IntegerModel(name, null, options(schema)) else null

    private fun toFloatModel(schema: AvroSchema, name: String): FloatModel? =
        if (schema.hasType("float") || schema.hasType("double")) FloatModel(name, null, options(schema)) else null

    private fun toStringModel(schema: AvroSchema, name: String): StringModel? =
        if (schema.hasType("string") || schema.hasType("fixed") || schema.hasType("bytes")) {
            StringModel(name, null, options(schema))
        } else {
            null
        }

    private fun toEnumModel(schema: AvroSchema, name: String): EnumModel? {
        val symbols = schema.symbols
        if (!schema.hasType("enum") && symbols == null) return null
        val values = symbols.orEmpty().map { value ->
            if (value is String) EnumValueModel(value, value) else EnumValueModel(jsonStringify(value), value)
        }
        return EnumModel(name, null, options(schema), values.toMutableList())
    }

    private fun toUnionModel(schema: AvroSchema, name: String): UnionModel? {
        if (!schema.isTypeList) return null
        // Should not create union from two types where one is null, i.e, true for ['string', 'null']
        if (schema.typeListSize == 2 && schema.hasType("null")) return null

        val unionModel = UnionModel(name, null, options(schema), mutableListOf())
        //cache model before continuing
        if (!seen.containsKey(schema.raw)) seen[schema.raw] = unionModel
        // Each must have a different name then the root union model, as it otherwise clashes when code is generated
        unionModel.union += listOfNotNull(
            toEnumModel(schema, "${name}_enum"),
            toObjectModel(schema, "${name}_object"),
            toArrayModel(schema, "${name}_array"),
            toStringModel(schema, "${name}_string"),
            toFloatModel(schema, "${name}_float"),
            toIntegerModel(schema, "${name}_integer"),
            toBooleanModel(schema, "${name}_boolean"),
        )
        return unionModel
    }

    private fun toObjectModel(schema: AvroSchema, name: String): ObjectModel? {
        if (!schema.hasType("record")) return null
        val metaModel = ObjectModel(name, null, options(schema), LinkedHashMap())
        // cache model before continuing
        if (!seen.containsKey(schema.raw)) seen[schema.raw] = metaModel
        // fields: a required attribute of record and a JSON Array of JSON Objects
        for (field in schema.fields) {
            val fieldName = field.name.orEmpty()
            metaModel.properties[fieldName] = ObjectPropertyModel(fieldName, true, convert(field, name))
        }
        return metaModel
    }

    private fun toArrayModel(schema: AvroSchema, name: String): ArrayModel? {
        if (!schema.hasType("array")) return null
        val placeholderModel = AnyModel("", null, options(schema))
        val metaModel = ArrayModel(name, null, options(schema), placeholderModel)
        seen[schema.raw] = metaModel
        schema.items?.let { metaModel.valueModel = convertInner(it, name) }
        return metaModel
    }

    private fun toDictionaryModel(schema: AvroSchema, name: String): DictionaryModel? {
        if (!schema.hasType("map")) return null
        val keyModel = StringModel("", null, options(schema))
        val valueModel = schema.values?.let { convertInner(it, name) } ?: AnyModel("", null, options(schema))
        return DictionaryModel(name, null, options(schema), keyModel, valueModel)
    }

    /**
     * Array items / map values: converted as a schema of that type named `<name>_<type>`. QUIRK Q51 (fixed): a
     * nested schema or type list is named [name] (upstream: JS string conversion, e.g. `x_[object Object]`).
     */
    private fun convertInner(type: Any, name: String): MetaModel {
        val innerName = if (type is String) "${name}_$type" else name
        return convert(AvroSchema(mapOf("name" to innerName, "type" to type)), innerName)
    }
}
