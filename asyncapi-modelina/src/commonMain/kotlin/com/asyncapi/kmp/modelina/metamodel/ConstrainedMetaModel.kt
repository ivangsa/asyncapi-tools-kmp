package com.asyncapi.kmp.modelina.metamodel

import com.asyncapi.kmp.modelina.render.makeUnique
import com.asyncapi.kmp.modelina.util.IdentitySet
import kotlin.jvm.JvmOverloads

// Upstream: src/models/ConstrainedMetaModel.ts
// Separate sealed hierarchy (not a MetaModel subclass, D20): its own option types replace TS narrowing.

/** Constrained `const`: raw input value + value rendered by the constant constraint. */
public class ConstrainedConst @JvmOverloads constructor(
    public var originalInput: Any?,
    public var value: Any? = null,
)

/** Constrained discriminator: property name + its type, once all union members have the same one. */
public class ConstrainedDiscriminator @JvmOverloads constructor(
    public var discriminator: String,
    public var type: String? = null,
)

/** Plain mutable class, not a data class: holds graph references. */
public class ConstrainedMetaModelOptions @JvmOverloads constructor(
    public var const: ConstrainedConst? = null,
    public var discriminator: ConstrainedDiscriminator? = null,
    public var isNullable: Boolean = false,
    public var format: String? = null,
    public var extend: MutableList<ConstrainedMetaModel>? = null,
    public var isExtended: Boolean = false,
    public var parents: MutableList<ConstrainedMetaModel>? = null,
    public var implementedBy: MutableList<ConstrainedMetaModel>? = null,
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

public sealed class ConstrainedMetaModel(
    public var name: String,
    public val originalInput: Any?,
    options: ConstrainedMetaModelOptions,
    public var type: String,
) {
    public val options: ConstrainedMetaModelOptions = options.copyForModel()

    /**
     * Get the nearest constrained meta models for the constrained model.
     *
     * This is often used when you want to know which other models you are referencing.
     */
    // QUIRK Q5 (fixed): upstream default visited list is module-level and shared across calls; here fresh per call.
    public fun getNearestDependencies(): List<ConstrainedMetaModel> = nearestDependencies(this, IdentitySet())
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

public class ConstrainedReferenceModel(
    name: String,
    originalInput: Any?,
    options: ConstrainedMetaModelOptions,
    type: String,
    public var ref: ConstrainedMetaModel,
) : ConstrainedMetaModel(name, originalInput, options, type)

public class ConstrainedAnyModel(name: String, originalInput: Any?, options: ConstrainedMetaModelOptions, type: String) :
    ConstrainedMetaModel(name, originalInput, options, type)

public class ConstrainedFloatModel(name: String, originalInput: Any?, options: ConstrainedMetaModelOptions, type: String) :
    ConstrainedMetaModel(name, originalInput, options, type)

public class ConstrainedIntegerModel(name: String, originalInput: Any?, options: ConstrainedMetaModelOptions, type: String) :
    ConstrainedMetaModel(name, originalInput, options, type)

public class ConstrainedStringModel(name: String, originalInput: Any?, options: ConstrainedMetaModelOptions, type: String) :
    ConstrainedMetaModel(name, originalInput, options, type)

public class ConstrainedBooleanModel(name: String, originalInput: Any?, options: ConstrainedMetaModelOptions, type: String) :
    ConstrainedMetaModel(name, originalInput, options, type)

public class ConstrainedTupleValueModel(
    public var index: Int,
    public var value: ConstrainedMetaModel,
)

public class ConstrainedTupleModel(
    name: String,
    originalInput: Any?,
    options: ConstrainedMetaModelOptions,
    type: String,
    public var tuple: MutableList<ConstrainedTupleValueModel>,
) : ConstrainedMetaModel(name, originalInput, options, type)

public class ConstrainedObjectPropertyModel(
    public var propertyName: String,
    public var unconstrainedPropertyName: String,
    public var required: Boolean,
    public var property: ConstrainedMetaModel,
)

public class ConstrainedArrayModel(
    name: String,
    originalInput: Any?,
    options: ConstrainedMetaModelOptions,
    type: String,
    public var valueModel: ConstrainedMetaModel,
) : ConstrainedMetaModel(name, originalInput, options, type)

public class ConstrainedUnionModel(
    name: String,
    originalInput: Any?,
    options: ConstrainedMetaModelOptions,
    type: String,
    public var union: MutableList<ConstrainedMetaModel>,
) : ConstrainedMetaModel(name, originalInput, options, type)

public class ConstrainedEnumValueModel(
    public var key: String,
    public var value: Any?,
    public var originalInput: Any?,
)

public class ConstrainedEnumModel(
    name: String,
    originalInput: Any?,
    options: ConstrainedMetaModelOptions,
    type: String,
    public var values: MutableList<ConstrainedEnumValueModel>,
) : ConstrainedMetaModel(name, originalInput, options, type)

public class ConstrainedDictionaryModel @JvmOverloads constructor(
    name: String,
    originalInput: Any?,
    options: ConstrainedMetaModelOptions,
    type: String,
    public var key: ConstrainedMetaModel,
    public var value: ConstrainedMetaModel,
    public var serializationType: DictionarySerialization = DictionarySerialization.NORMAL,
) : ConstrainedMetaModel(name, originalInput, options, type)

public class ConstrainedObjectModel(
    name: String,
    originalInput: Any?,
    options: ConstrainedMetaModelOptions,
    type: String,
    public var properties: MutableMap<String, ConstrainedObjectPropertyModel>,
) : ConstrainedMetaModel(name, originalInput, options, type) {
    /** Upstream takes a constructor (`instanceof`). */
    public inline fun <reified T : ConstrainedMetaModel> containsPropertyType(): Boolean =
        properties.values.any { it.property is T }
}
