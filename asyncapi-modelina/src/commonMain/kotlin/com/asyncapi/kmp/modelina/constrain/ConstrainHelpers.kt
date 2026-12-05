package com.asyncapi.kmp.modelina.constrain

import com.asyncapi.kmp.modelina.metamodel.ConstrainedAnyModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedArrayModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedBooleanModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedDictionaryModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedFloatModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedIntegerModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedReferenceModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedStringModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedTupleModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedUnionModel
import com.asyncapi.kmp.modelina.metamodel.MetaModel
import com.asyncapi.kmp.modelina.render.AbstractDependencyManager
import com.asyncapi.kmp.modelina.util.IdentityMap
import kotlin.reflect.KClass

// Port of `helpers/ConstrainHelpers.ts`.
// Its ConstrainContext / *Context / *Constraint / Constraints declarations duplicate those of
// MetaModelToConstrained.ts verbatim; Kotlin declares them once, in MetaModelToConstrained.kt.

fun <Options, DependencyManager : AbstractDependencyManager?> constrainMetaModel(
    typeMapping: TypeMapping<Options, DependencyManager>,
    constrainRules: Constraints<Options>,
    context: ConstrainContext<Options, MetaModel, DependencyManager>,
    safeTypes: List<KClass<*>> = listOf(
        ConstrainedAnyModel::class,
        ConstrainedBooleanModel::class,
        ConstrainedFloatModel::class,
        ConstrainedIntegerModel::class,
        ConstrainedStringModel::class,
        ConstrainedReferenceModel::class,
        ConstrainedObjectModel::class,
        ConstrainedEnumModel::class,
        ConstrainedObjectModel::class,
        ConstrainedUnionModel::class,
        ConstrainedArrayModel::class,
        ConstrainedDictionaryModel::class,
        ConstrainedTupleModel::class,
    ),
): ConstrainedMetaModel {
    val constrainedModel = metaModelFactory(constrainRules, context, IdentityMap())
    applyTypesAndConst(
        ApplyingTypesOptions(
            constrainedModel = constrainedModel,
            generatorOptions = context.options,
            typeMapping = typeMapping,
            alreadySeenModels = IdentityMap(),
            safeTypes = safeTypes,
            dependencyManager = context.dependencyManager,
            constrainRules = constrainRules,
        ),
    )
    return constrainedModel
}
