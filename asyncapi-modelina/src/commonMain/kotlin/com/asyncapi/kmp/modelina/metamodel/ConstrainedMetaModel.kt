package com.asyncapi.kmp.modelina.metamodel

import com.asyncapi.kmp.modelina.render.makeUnique
import com.asyncapi.kmp.modelina.util.IdentitySet

// Upstream: src/models/ConstrainedMetaModel.ts
// Separate sealed hierarchy (not a MetaModel subclass, D20): its own option types replace TS narrowing.

/** Constrained `const`: raw input value + value rendered by the constant constraint. */
class ConstrainedConst(
    var originalInput: Any?,
    var value: Any? = null,
)

/** Constrained discriminator: property name + its type, once all union members have the same one. */
class ConstrainedDiscriminator(
    var discriminator: String,
    var type: String? = null,
)

/** Plain mutable class, not a data class: holds graph references. */
class ConstrainedMetaModelOptions(
    var const: ConstrainedConst? = null,
    var discriminator: ConstrainedDiscriminator? = null,
    var isNullable: Boolean = false,
    var format: String? = null,
    var extend: MutableList<ConstrainedMetaModel>? = null,
    var isExtended: Boolean = false,
    var parents: MutableList<ConstrainedMetaModel>? = null,
    var implementedBy: MutableList<ConstrainedMetaModel>? = null,
)

/**
 * Upstream constructor: `{ ...options }` plus copies of `const` and `discriminator`
 * (lists stay shared). Models never share option objects.
 */
private fun ConstrainedMetaModelOptions.copyForModel(): ConstrainedMetaModelOptions = ConstrainedMetaModelOptions(
    const = const?.let { ConstrainedConst(it.originalInput, it.value) },
    discriminator = discriminator?.let { ConstrainedDiscriminator(it.discriminator, it.type) },
    isNullable = isNullable,
    format = format,
    extend = extend,
    isExtended = isExtended,
    parents = parents,
    implementedBy = implementedBy,
)

sealed class ConstrainedMetaModel(
    var name: String,
    val originalInput: Any?,
    options: ConstrainedMetaModelOptions,
    var type: String,
) {
    val options: ConstrainedMetaModelOptions = options.copyForModel()

    /**
     * Get the nearest constrained meta models for the constrained model.
     *
     * This is often used when you want to know which other models you are referencing.
     */
    // QUIRK Q5 (fixed): upstream default visited list is module-level and shared across calls; here fresh per call.
    fun getNearestDependencies(): List<ConstrainedMetaModel> = nearestDependencies(this, IdentitySet())
}

/** [visited] = models already searched in this call (identity). */
private fun nearestDependencies(model: ConstrainedMetaModel, visited: IdentitySet<ConstrainedMetaModel>): List<ConstrainedMetaModel> {
    val children: List<ConstrainedMetaModel> = when (model) {
        is ConstrainedArrayModel -> {
            visited.add(model)
            val valueModel = model.valueModel
            return when {
                valueModel is ConstrainedReferenceModel -> mutableListOf(valueModel)
                valueModel !in visited -> nearestDependencies(valueModel, visited)
                else -> mutableListOf()
            }
        }
        is ConstrainedTupleModel -> model.tuple.map { it.value }
        is ConstrainedUnionModel -> model.union.toList()
        is ConstrainedDictionaryModel -> listOf(model.key, model.value)
        is ConstrainedObjectModel -> model.properties.values.map { it.property }
        is ConstrainedReferenceModel, is ConstrainedAnyModel, is ConstrainedFloatModel, is ConstrainedIntegerModel,
        is ConstrainedStringModel, is ConstrainedBooleanModel, is ConstrainedEnumModel,
        -> return emptyList()
    }
    visited.add(model)
    var dependencyModels: MutableList<ConstrainedMetaModel> = ArrayList()
    for (child in children) {
        if (child is ConstrainedReferenceModel) {
            dependencyModels.add(child)
        } else if (child !in visited) {
            //Lets check the non-reference model for dependencies
            dependencyModels.addAll(nearestDependencies(child, visited))
        }
    }
    if (model is ConstrainedObjectModel) {
        //Ensure no self references
        dependencyModels = dependencyModels.filterTo(ArrayList()) { it.name != model.name }
    }
    //Ensure no duplicate references
    return makeUnique(dependencyModels)
}

class ConstrainedReferenceModel(
    name: String,
    originalInput: Any?,
    options: ConstrainedMetaModelOptions,
    type: String,
    var ref: ConstrainedMetaModel,
) : ConstrainedMetaModel(name, originalInput, options, type)

class ConstrainedAnyModel(name: String, originalInput: Any?, options: ConstrainedMetaModelOptions, type: String) :
    ConstrainedMetaModel(name, originalInput, options, type)

class ConstrainedFloatModel(name: String, originalInput: Any?, options: ConstrainedMetaModelOptions, type: String) :
    ConstrainedMetaModel(name, originalInput, options, type)

class ConstrainedIntegerModel(name: String, originalInput: Any?, options: ConstrainedMetaModelOptions, type: String) :
    ConstrainedMetaModel(name, originalInput, options, type)

class ConstrainedStringModel(name: String, originalInput: Any?, options: ConstrainedMetaModelOptions, type: String) :
    ConstrainedMetaModel(name, originalInput, options, type)

class ConstrainedBooleanModel(name: String, originalInput: Any?, options: ConstrainedMetaModelOptions, type: String) :
    ConstrainedMetaModel(name, originalInput, options, type)

class ConstrainedTupleValueModel(
    var index: Int,
    var value: ConstrainedMetaModel,
)

class ConstrainedTupleModel(
    name: String,
    originalInput: Any?,
    options: ConstrainedMetaModelOptions,
    type: String,
    var tuple: MutableList<ConstrainedTupleValueModel>,
) : ConstrainedMetaModel(name, originalInput, options, type)

class ConstrainedObjectPropertyModel(
    var propertyName: String,
    var unconstrainedPropertyName: String,
    var required: Boolean,
    var property: ConstrainedMetaModel,
)

class ConstrainedArrayModel(
    name: String,
    originalInput: Any?,
    options: ConstrainedMetaModelOptions,
    type: String,
    var valueModel: ConstrainedMetaModel,
) : ConstrainedMetaModel(name, originalInput, options, type)

class ConstrainedUnionModel(
    name: String,
    originalInput: Any?,
    options: ConstrainedMetaModelOptions,
    type: String,
    var union: MutableList<ConstrainedMetaModel>,
) : ConstrainedMetaModel(name, originalInput, options, type)

class ConstrainedEnumValueModel(
    var key: String,
    var value: Any?,
    var originalInput: Any?,
)

class ConstrainedEnumModel(
    name: String,
    originalInput: Any?,
    options: ConstrainedMetaModelOptions,
    type: String,
    var values: MutableList<ConstrainedEnumValueModel>,
) : ConstrainedMetaModel(name, originalInput, options, type)

class ConstrainedDictionaryModel(
    name: String,
    originalInput: Any?,
    options: ConstrainedMetaModelOptions,
    type: String,
    var key: ConstrainedMetaModel,
    var value: ConstrainedMetaModel,
    var serializationType: DictionarySerialization = DictionarySerialization.NORMAL,
) : ConstrainedMetaModel(name, originalInput, options, type)

class ConstrainedObjectModel(
    name: String,
    originalInput: Any?,
    options: ConstrainedMetaModelOptions,
    type: String,
    var properties: MutableMap<String, ConstrainedObjectPropertyModel>,
) : ConstrainedMetaModel(name, originalInput, options, type) {
    /** Upstream takes a constructor (`instanceof`). */
    inline fun <reified T : ConstrainedMetaModel> containsPropertyType(): Boolean =
        properties.values.any { it.property is T }
}
