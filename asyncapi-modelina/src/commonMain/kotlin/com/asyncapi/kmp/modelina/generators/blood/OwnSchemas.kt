package com.asyncapi.kmp.modelina.generators.blood

import com.asyncapi.kmp.modelina.metamodel.AnyModel
import com.asyncapi.kmp.modelina.metamodel.ArrayModel
import com.asyncapi.kmp.modelina.metamodel.BooleanModel
import com.asyncapi.kmp.modelina.metamodel.DictionaryModel
import com.asyncapi.kmp.modelina.metamodel.EnumModel
import com.asyncapi.kmp.modelina.metamodel.FloatModel
import com.asyncapi.kmp.modelina.metamodel.IntegerModel
import com.asyncapi.kmp.modelina.metamodel.MetaModel
import com.asyncapi.kmp.modelina.metamodel.ObjectModel
import com.asyncapi.kmp.modelina.metamodel.ReferenceModel
import com.asyncapi.kmp.modelina.metamodel.StringModel
import com.asyncapi.kmp.modelina.metamodel.TupleModel
import com.asyncapi.kmp.modelina.metamodel.UnionModel
import com.asyncapi.kmp.modelina.util.IdentityMap

/**
 * Gives a model the schema that it comes from. What `allOf` merges, and the members of a `oneOf` that has `properties`
 * or `allOf` beside it, have the schema that holds the keyword: its name, description and limits are of another type.
 */
internal class OwnSchemas {
    private val copies = IdentityMap<MetaModel, MetaModel>()

    /** The schemas that hold the keywords of a copy: those that it had before. */
    private val holders = IdentityMap<MetaModel, List<RawSchema>>()

    /** [model], or the copy that took its place. */
    fun owned(model: MetaModel): MetaModel = copies[model] ?: model

    /** [model] with the schema that [find] gets from the schemas of [owner], if it has one of these itself. */
    fun own(model: MetaModel, owner: MetaModel, find: (RawSchema) -> Any?): MetaModel {
        copies[model]?.let { return it }
        if (holdersOf(owner).none { it === model.originalInput }) return model
        val found = mergedSchemas(owner.originalInput).mapNotNull { find(it) as? Map<*, *> }
        return when {
            found.isEmpty() || found.any { it === model.originalInput } -> model
            else -> copy(model, found.singleOrNull() ?: mapOf("allOf" to found))
        }
    }

    /** The [member] of [union] with its schema in `oneOf`, and what is beside the `oneOf` as one more `allOf`. */
    fun ownMember(member: MetaModel, union: UnionModel): MetaModel {
        copies[member]?.let { return it }
        val schema = union.originalInput as? Map<*, *> ?: return member
        if (holdersOf(union).none { it === member.originalInput }) return member
        val own = (schema["oneOf"] as? List<*>)?.firstNotNullOfOrNull { option ->
            (option as? Map<*, *>)?.takeIf { nameOf(it) == member.name }
        } ?: return member
        val beside = schema.filterKeys { it != "oneOf" }
        return copy(member, own + mapOf("allOf" to (own["allOf"] as? List<*>).orEmpty() + beside))
    }

    private fun holdersOf(model: MetaModel): List<RawSchema> = holders[model] ?: mergedSchemas(model.originalInput)

    /** The name that the interpreter gives to the model of [schema]. */
    private fun nameOf(schema: RawSchema): Any? = schema["title"] ?: schema["\$id"] ?: schema["x-modelgen-inferred-name"]

    private fun copy(model: MetaModel, schema: RawSchema): MetaModel {
        val copy = when (model) {
            is AnyModel -> AnyModel(model.name, schema, model.options)
            is StringModel -> StringModel(model.name, schema, model.options)
            is IntegerModel -> IntegerModel(model.name, schema, model.options)
            is FloatModel -> FloatModel(model.name, schema, model.options)
            is BooleanModel -> BooleanModel(model.name, schema, model.options)
            is EnumModel -> EnumModel(model.name, schema, model.options, model.values)
            is ObjectModel -> ObjectModel(model.name, schema, model.options, model.properties)
            is UnionModel -> UnionModel(model.name, schema, model.options, model.union)
            is TupleModel -> TupleModel(model.name, schema, model.options, model.tuple)
            is ArrayModel -> ArrayModel(model.name, schema, model.options, model.valueModel)
            // Their schemas are the lists of `additionalProperties` and `patternProperties`, or those of the target.
            is DictionaryModel, is ReferenceModel -> return model
        }
        copies[model] = copy
        holders[copy] = mergedSchemas(model.originalInput)
        return copy
    }
}
