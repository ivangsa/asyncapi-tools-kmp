package com.asyncapi.kmp.modelina.metamodel

import com.asyncapi.kmp.modelina.render.makeUnique
import com.asyncapi.kmp.modelina.util.IdentitySet
import kotlin.reflect.KClass

// Port of `models/ConstrainedMetaModel.ts`.
// TS narrows `const`/`discriminator`/`extend` types in ConstrainedMetaModelOptions; a Kotlin `var` cannot,
// so they keep the MetaModelOptions types. The ConstrainedMetaModel constructor always stores
// ConstrainedMetaModelOptionsConst/ConstrainedMetaModelOptionsDiscriminator copies.

open class ConstrainedMetaModelOptionsConst(
    originalInput: Any?,
    var value: Any? = null,
) : MetaModelOptionsConst(originalInput)

open class ConstrainedMetaModelOptionsDiscriminator(
    discriminator: String,
    var type: String? = null,
) : MetaModelOptionsDiscriminator(discriminator)

open class ConstrainedMetaModelOptions(
    const: MetaModelOptionsConst? = null,
    discriminator: MetaModelOptionsDiscriminator? = null,
    isNullable: Boolean? = null,
    format: String? = null,
    extend: MutableList<MetaModel>? = null,
    isExtended: Boolean? = null,
    var parents: MutableList<ConstrainedMetaModel>? = null,
    var implementedBy: MutableList<ConstrainedMetaModel>? = null,
) : MetaModelOptions(const, discriminator, isNullable, format, extend, isExtended)

/**
 * Shared loop of the composite models: references are dependencies; other models not yet [visited]
 * are searched recursively. Result made unique by identity.
 */
private fun nearestOf(models: List<ConstrainedMetaModel>, visited: IdentitySet<ConstrainedMetaModel>): MutableList<ConstrainedMetaModel> {
    val dependencyModels: MutableList<ConstrainedMetaModel> = ArrayList()
    for (model in models) {
        if (model is ConstrainedReferenceModel) {
            dependencyModels.add(model)
        } else if (model !in visited) {
            //Lets check the non-reference model for dependencies
            dependencyModels.addAll(model.nearestDependencies(visited))
        }
    }
    return dependencyModels
}

abstract class ConstrainedMetaModel(
    name: String,
    originalInput: Any?,
    options: ConstrainedMetaModelOptions,
    var type: String,
) : MetaModel(name, originalInput, options) {
    // `{ ...options }`: shallow copy, nested lists shared.
    final override val options: ConstrainedMetaModelOptions = ConstrainedMetaModelOptions(
        const = options.const,
        discriminator = options.discriminator,
        isNullable = options.isNullable,
        format = options.format,
        extend = options.extend,
        isExtended = options.isExtended,
        parents = options.parents,
        implementedBy = options.implementedBy,
    )

    init {
        options.const?.let { c ->
            this.options.const = ConstrainedMetaModelOptionsConst(
                originalInput = c.originalInput,
                value = (c as? ConstrainedMetaModelOptionsConst)?.value,
            )
        }
        options.discriminator?.let { d ->
            this.options.discriminator = ConstrainedMetaModelOptionsDiscriminator(
                discriminator = d.discriminator,
                type = (d as? ConstrainedMetaModelOptionsDiscriminator)?.type,
            )
        }
    }

    /**
     * Get the nearest constrained meta models for the constrained model.
     *
     * This is often used when you want to know which other models you are referencing.
     */
    // QUIRK Q5 (fixed): upstream default visited list is module-level and shared across calls; here fresh per call.
    fun getNearestDependencies(): List<ConstrainedMetaModel> = nearestDependencies(IdentitySet())

    /** [visited] = models already searched in this call (identity). */
    internal open fun nearestDependencies(visited: IdentitySet<ConstrainedMetaModel>): List<ConstrainedMetaModel> =
        emptyList()
}

open class ConstrainedReferenceModel(
    name: String,
    originalInput: Any?,
    options: ConstrainedMetaModelOptions,
    type: String,
    var ref: ConstrainedMetaModel,
) : ConstrainedMetaModel(name, originalInput, options, type)

open class ConstrainedAnyModel(name: String, originalInput: Any?, options: ConstrainedMetaModelOptions, type: String) :
    ConstrainedMetaModel(name, originalInput, options, type)

open class ConstrainedFloatModel(name: String, originalInput: Any?, options: ConstrainedMetaModelOptions, type: String) :
    ConstrainedMetaModel(name, originalInput, options, type)

open class ConstrainedIntegerModel(name: String, originalInput: Any?, options: ConstrainedMetaModelOptions, type: String) :
    ConstrainedMetaModel(name, originalInput, options, type)

open class ConstrainedStringModel(name: String, originalInput: Any?, options: ConstrainedMetaModelOptions, type: String) :
    ConstrainedMetaModel(name, originalInput, options, type)

open class ConstrainedBooleanModel(name: String, originalInput: Any?, options: ConstrainedMetaModelOptions, type: String) :
    ConstrainedMetaModel(name, originalInput, options, type)

open class ConstrainedTupleValueModel(
    var index: Int,
    var value: ConstrainedMetaModel,
)

open class ConstrainedTupleModel(
    name: String,
    originalInput: Any?,
    options: ConstrainedMetaModelOptions,
    type: String,
    var tuple: MutableList<ConstrainedTupleValueModel>,
) : ConstrainedMetaModel(name, originalInput, options, type) {
    override fun nearestDependencies(visited: IdentitySet<ConstrainedMetaModel>): List<ConstrainedMetaModel> {
        visited.add(this)
        var dependencyModels = nearestOf(tuple.map { it.value }, visited)

        //Ensure no duplicate references
        dependencyModels = makeUnique(dependencyModels)

        return dependencyModels
    }
}

open class ConstrainedObjectPropertyModel(
    var propertyName: String,
    var unconstrainedPropertyName: String,
    var required: Boolean,
    var property: ConstrainedMetaModel,
)

open class ConstrainedArrayModel(
    name: String,
    originalInput: Any?,
    options: ConstrainedMetaModelOptions,
    type: String,
    var valueModel: ConstrainedMetaModel,
) : ConstrainedMetaModel(name, originalInput, options, type) {
    override fun nearestDependencies(visited: IdentitySet<ConstrainedMetaModel>): List<ConstrainedMetaModel> {
        visited.add(this)
        if (valueModel is ConstrainedReferenceModel) {
            return mutableListOf(valueModel)
        } else if (valueModel !in visited) {
            return valueModel.nearestDependencies(visited)
        }
        return mutableListOf()
    }
}

open class ConstrainedUnionModel(
    name: String,
    originalInput: Any?,
    options: ConstrainedMetaModelOptions,
    type: String,
    var union: MutableList<ConstrainedMetaModel>,
) : ConstrainedMetaModel(name, originalInput, options, type) {
    override fun nearestDependencies(visited: IdentitySet<ConstrainedMetaModel>): List<ConstrainedMetaModel> {
        visited.add(this)
        var dependencyModels = nearestOf(union.toList(), visited)

        //Ensure no duplicate references
        dependencyModels = makeUnique(dependencyModels)

        return dependencyModels
    }
}

open class ConstrainedEnumValueModel(
    var key: String,
    var value: Any?,
    var originalInput: Any?,
)

open class ConstrainedEnumModel(
    name: String,
    originalInput: Any?,
    options: ConstrainedMetaModelOptions,
    type: String,
    var values: MutableList<ConstrainedEnumValueModel>,
) : ConstrainedMetaModel(name, originalInput, options, type)

/** [serializationType]: `"unwrap"` | `"normal"`. */
open class ConstrainedDictionaryModel(
    name: String,
    originalInput: Any?,
    options: ConstrainedMetaModelOptions,
    type: String,
    var key: ConstrainedMetaModel,
    var value: ConstrainedMetaModel,
    var serializationType: String = "normal",
) : ConstrainedMetaModel(name, originalInput, options, type) {
    override fun nearestDependencies(visited: IdentitySet<ConstrainedMetaModel>): List<ConstrainedMetaModel> {
        visited.add(this)
        var dependencyModels = nearestOf(listOf(key, value), visited)

        //Ensure no duplicate references
        dependencyModels = makeUnique(dependencyModels)

        return dependencyModels
    }
}

open class ConstrainedObjectModel(
    name: String,
    originalInput: Any?,
    options: ConstrainedMetaModelOptions,
    type: String,
    var properties: MutableMap<String, ConstrainedObjectPropertyModel>,
) : ConstrainedMetaModel(name, originalInput, options, type) {
    override fun nearestDependencies(visited: IdentitySet<ConstrainedMetaModel>): List<ConstrainedMetaModel> {
        visited.add(this)
        var dependencyModels = nearestOf(properties.values.map { it.property }, visited)

        //Ensure no self references
        dependencyModels = dependencyModels.filterTo(ArrayList()) { referenceModel ->
            referenceModel.name != name
        }

        //Ensure no duplicate references
        dependencyModels = makeUnique(dependencyModels)

        return dependencyModels
    }

    /** TS takes a constructor (`instanceof`); Kotlin takes its [KClass]. */
    fun containsPropertyType(propertyType: KClass<*>): Boolean {
        val foundPropertiesWithType = properties.values.filter { property ->
            propertyType.isInstance(property.property)
        }
        return foundPropertiesWithType.isNotEmpty()
    }
}
