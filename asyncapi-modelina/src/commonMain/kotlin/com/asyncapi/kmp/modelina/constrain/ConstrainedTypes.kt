package com.asyncapi.kmp.modelina.constrain

import com.asyncapi.kmp.modelina.jscompat.jsToString
import com.asyncapi.kmp.modelina.metamodel.ConstrainedAnyModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedArrayModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedBooleanModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedDictionaryModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedFloatModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedIntegerModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectPropertyModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedReferenceModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedStringModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedTupleModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedUnionModel
import com.asyncapi.kmp.modelina.render.AbstractDependencyManager
import com.asyncapi.kmp.modelina.util.IdentityMap
import com.asyncapi.kmp.modelina.util.Logger
import kotlin.reflect.KClass

// Port of `helpers/ConstrainedTypes.ts`.
// `alreadySeenModels: Map<ConstrainedMetaModel, string | undefined>` -> IdentityMap with String? values
// (`has` = containsKey, value null = walked but not typed yet). `safeTypes` (constructors) -> KClass list.

internal class ApplyingTypesOptions<GeneratorOptions, DependencyManager : AbstractDependencyManager?>(
    /**
     * Constrained Model types that are safe to constrain the type for.
     * This varies per language as they are split out differently from each other, and which types depend on the types of others.
     *
     * A safe type, means that it does not depend on other meta models to determine it's type.
     */
    val safeTypes: List<KClass<*>>,
    val constrainedModel: ConstrainedMetaModel,
    val typeMapping: TypeMapping<GeneratorOptions, DependencyManager>,
    val alreadySeenModels: IdentityMap<ConstrainedMetaModel, String?>,
    val generatorOptions: GeneratorOptions,
    val partOfProperty: ConstrainedObjectPropertyModel? = null,
    val dependencyManager: DependencyManager,
    val constrainRules: Constraints<GeneratorOptions>,
) {
    /** `{ ...context, constrainedModel, partOfProperty }`. */
    fun with(
        constrainedModel: ConstrainedMetaModel,
        partOfProperty: ConstrainedObjectPropertyModel? = this.partOfProperty,
    ): ApplyingTypesOptions<GeneratorOptions, DependencyManager> = ApplyingTypesOptions(
        safeTypes, constrainedModel, typeMapping, alreadySeenModels, generatorOptions, partOfProperty,
        dependencyManager, constrainRules,
    )
}

/** JS template-literal conversion of `originalInput` (null = JS undefined in the metamodel port). */
private fun templateString(value: Any?): String = when (value) {
    null -> "undefined"
    is String, is Number, is Boolean, is List<*> -> jsToString(value)
    else -> "[object Object]"
}

/**
 * Apply const and type to models from the constraint rules
 */
private fun <GeneratorOptions, DependencyManager : AbstractDependencyManager?> applyTypeAndConst(
    context: ApplyingTypesOptions<GeneratorOptions, DependencyManager>,
) {
    val constrainedModel = context.constrainedModel
    if (constrainedModel.type != "") {
        return
    }
    constrainedModel.type = getTypeFromMapping(
        context.typeMapping,
        TypeContext(
            constrainedModel = constrainedModel,
            options = context.generatorOptions,
            partOfProperty = context.partOfProperty,
            dependencyManager = context.dependencyManager,
        ),
    )

    val const = constrainedModel.options.const
    if (const != null) {
        val constrainedConstant = context.constrainRules.constant(
            ConstantContext(constrainedMetaModel = constrainedModel, options = context.generatorOptions),
        )
        const.value = constrainedConstant
    }
    context.alreadySeenModels[constrainedModel] = constrainedModel.type
}

/**
 * Applying types and const through cyclic analysis (https://en.wikipedia.org/wiki/Cycle_(graph_theory))
 * to detect and adapt unmanageable cyclic models where we cant determine types as normal.
 *
 * For example;
 *  Model a: Union model with Model b
 *  Model b: Union model with Model a
 * In such case we are unable to render the type, cause each depend on each other to determine the type.
 *
 * The algorithm currently adapts the models so we end up with;
 *  Model a: Union model with Model b
 *  Model b: Union model with any model
 *
 * Additionally (regretfully, but for now) we also constrain `constant` and `discriminator` values here, because they depend on types in most cases and cant be determined before then.
 */
internal fun <GeneratorOptions, DependencyManager : AbstractDependencyManager?> applyTypesAndConst(
    context: ApplyingTypesOptions<GeneratorOptions, DependencyManager>,
): ConstrainedMetaModel? {
    val constrainedModel = context.constrainedModel
    val safeTypes = context.safeTypes
    val alreadySeenModels = context.alreadySeenModels
    val isCyclicModel =
        alreadySeenModels.containsKey(constrainedModel) && alreadySeenModels[constrainedModel] == null
    val hasBeenSolved = alreadySeenModels.containsKey(constrainedModel)

    if (isCyclicModel) {
        //Cyclic models detected, having to make the edge (right before cyclic occur) to use AnyModel (most open type we have)
        //With the same information as the node we are currently on.
        //This is to open up the cycle so we can finish determining types.
        Logger.warn(
            "Cyclic models detected, we have to replace ${templateString(constrainedModel.originalInput)} with AnyModel...",
        )
        val anyModel = ConstrainedAnyModel(
            constrainedModel.name,
            constrainedModel.originalInput,
            constrainedModel.options,
            "",
        )
        applyTypeAndConst(context.with(constrainedModel = anyModel))
        return anyModel
    } else if (hasBeenSolved) {
        return null
    }

    //Mark the model as having been walked but has not been given a type yet
    alreadySeenModels[constrainedModel] = null

    //Walk over all safe models that can determine it's type right away
    for (safeType in safeTypes) {
        if (safeType.isInstance(constrainedModel)) {
            applyTypeAndConst(context.with(constrainedModel = constrainedModel))
            break
        }
    }

    //Walk over all nested models
    walkNode(context)
    return null
}

/**
 * A node is a model that can contain other models.
 *
 * This function walks over all of them, and if cyclic models are detected open up it up.
 */
private fun <GeneratorOptions, DependencyManager : AbstractDependencyManager?> walkNode(
    context: ApplyingTypesOptions<GeneratorOptions, DependencyManager>,
) {
    val constrainedModel = context.constrainedModel

    when (constrainedModel) {
        is ConstrainedObjectModel -> walkObjectNode(context)
        is ConstrainedDictionaryModel -> walkDictionaryNode(context)
        is ConstrainedTupleModel -> walkTupleNode(context)
        is ConstrainedArrayModel -> walkArrayNode(context)
        is ConstrainedUnionModel -> walkUnionNode(context)
        is ConstrainedReferenceModel -> walkReferenceNode(context)
        is ConstrainedAnyModel, is ConstrainedFloatModel, is ConstrainedIntegerModel, is ConstrainedStringModel,
        is ConstrainedBooleanModel, is ConstrainedEnumModel,
        -> {}
    }

    applyTypeAndConst(context.with(constrainedModel = constrainedModel))

    if (constrainedModel is ConstrainedUnionModel) {
        addDiscriminatorTypeToUnionModel(constrainedModel)
    }
}

private fun <GeneratorOptions, DependencyManager : AbstractDependencyManager?> walkObjectNode(
    context: ApplyingTypesOptions<GeneratorOptions, DependencyManager>,
) {
    val objectModel = context.constrainedModel as ConstrainedObjectModel

    for ((propertyKey, propertyModel) in objectModel.properties.entries.map { it.key to it.value }) {
        val overWriteModel = applyTypesAndConst(
            context.with(constrainedModel = propertyModel.property, partOfProperty = propertyModel),
        )
        if (overWriteModel != null) {
            objectModel.properties[propertyKey]!!.property = overWriteModel
        }
    }
}

private fun <GeneratorOptions, DependencyManager : AbstractDependencyManager?> walkDictionaryNode(
    context: ApplyingTypesOptions<GeneratorOptions, DependencyManager>,
) {
    val dictionaryModel = context.constrainedModel as ConstrainedDictionaryModel

    val overwriteKeyModel = applyTypesAndConst(
        context.with(constrainedModel = dictionaryModel.key, partOfProperty = null),
    )
    if (overwriteKeyModel != null) {
        dictionaryModel.key = overwriteKeyModel
    }
    val overWriteValueModel = applyTypesAndConst(
        context.with(constrainedModel = dictionaryModel.value, partOfProperty = null),
    )
    if (overWriteValueModel != null) {
        dictionaryModel.value = overWriteValueModel
    }
}

private fun <GeneratorOptions, DependencyManager : AbstractDependencyManager?> walkTupleNode(
    context: ApplyingTypesOptions<GeneratorOptions, DependencyManager>,
) {
    val tupleModel = context.constrainedModel as ConstrainedTupleModel

    for ((index, tupleMetaModel) in tupleModel.tuple.toList().withIndex()) {
        val overwriteTupleModel = applyTypesAndConst(
            context.with(constrainedModel = tupleMetaModel.value, partOfProperty = null),
        )
        if (overwriteTupleModel != null) {
            tupleModel.tuple[index].value = overwriteTupleModel
        }
    }
}

private fun <GeneratorOptions, DependencyManager : AbstractDependencyManager?> walkArrayNode(
    context: ApplyingTypesOptions<GeneratorOptions, DependencyManager>,
) {
    val arrayModel = context.constrainedModel as ConstrainedArrayModel
    val overWriteArrayModel = applyTypesAndConst(
        context.with(constrainedModel = arrayModel.valueModel, partOfProperty = null),
    )

    if (overWriteArrayModel != null) {
        arrayModel.valueModel = overWriteArrayModel
    }
}

private fun <GeneratorOptions, DependencyManager : AbstractDependencyManager?> walkUnionNode(
    context: ApplyingTypesOptions<GeneratorOptions, DependencyManager>,
) {
    val unionModel = context.constrainedModel as ConstrainedUnionModel
    //If all union value models have type, we can go ahead and get the type for the union as well.
    for ((index, unionValueModel) in unionModel.union.toList().withIndex()) {
        val overwriteUnionModel = applyTypesAndConst(
            context.with(constrainedModel = unionValueModel, partOfProperty = null),
        )

        if (overwriteUnionModel != null) {
            unionModel.union[index] = overwriteUnionModel
        }
    }
}

private fun <GeneratorOptions, DependencyManager : AbstractDependencyManager?> walkReferenceNode(
    context: ApplyingTypesOptions<GeneratorOptions, DependencyManager>,
) {
    val referenceModel = context.constrainedModel as ConstrainedReferenceModel
    val overwriteReference = applyTypesAndConst(
        context.with(constrainedModel = referenceModel.ref, partOfProperty = null),
    )

    if (overwriteReference != null) {
        referenceModel.ref = overwriteReference
    }
}

private fun addDiscriminatorTypeToUnionModel(constrainedModel: ConstrainedUnionModel) {
    val discriminator = constrainedModel.options.discriminator ?: return

    val propertyTypes = LinkedHashSet<String>()

    for (union in constrainedModel.union) {
        if (union is ConstrainedReferenceModel) {
            val ref = union.ref

            if (ref is ConstrainedObjectModel) {
                val discriminatorProp = ref.properties.values.firstOrNull { model ->
                    model.unconstrainedPropertyName == constrainedModel.options.discriminator?.discriminator
                }

                if (discriminatorProp != null) {
                    propertyTypes.add(discriminatorProp.property.type)
                }
            }
        }
    }

    if (propertyTypes.size == 1) {
        discriminator.type = propertyTypes.first()
    }
}
