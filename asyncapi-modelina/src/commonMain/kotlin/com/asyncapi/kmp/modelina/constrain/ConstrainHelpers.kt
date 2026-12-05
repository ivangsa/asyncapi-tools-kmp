package com.asyncapi.kmp.modelina.constrain

import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.metamodel.MetaModel
import com.asyncapi.kmp.modelina.render.AbstractDependencyManager
import com.asyncapi.kmp.modelina.util.IdentityMap
import com.asyncapi.kmp.modelina.util.ModelLogger

// Port of `helpers/ConstrainHelpers.ts`.
// Its ConstrainContext / *Context / *Constraint / Constraints declarations duplicate those of
// MetaModelToConstrained.ts verbatim; Kotlin declares them once, in MetaModelToConstrained.kt.

/**
 * Constrain [context]'s meta model to the output language.
 *
 * @param safeTypes models whose type does not depend on other models (upstream: list of constructors).
 * Default: every model type (the upstream default list holds all of them).
 * @param logger receives the cyclic-model warning
 */
internal fun <Options, DependencyManager : AbstractDependencyManager?> constrainMetaModel(
    typeMapping: TypeMapping<Options, DependencyManager>,
    constrainRules: Constraints<Options>,
    context: ConstrainContext<Options, MetaModel, DependencyManager>,
    safeTypes: (ConstrainedMetaModel) -> Boolean = { true },
    logger: ModelLogger = ModelLogger.NONE,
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
            logger = logger,
        ),
    )
    return constrainedModel
}
