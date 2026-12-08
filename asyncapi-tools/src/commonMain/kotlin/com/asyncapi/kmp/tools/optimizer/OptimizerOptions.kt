package com.asyncapi.kmp.tools.optimizer

import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic

/**
 * Which reporters [Optimizer.getOptimizedDocument] applies.
 *
 * Upstream: packages/optimizer/src/types.ts (`Rules`)
 */
public data class OptimizerRules @JvmOverloads constructor(
    public val reuseComponents: Boolean = true,
    public val removeComponents: Boolean = true,
    public val moveAllToComponents: Boolean = true,
    public val moveDuplicatesToComponents: Boolean = false,
) {
    public fun toBuilder(): Builder = Builder(this)

    public class Builder internal constructor(private var built: OptimizerRules) {
        public fun reuseComponents(reuseComponents: Boolean): Builder =
            apply { built = built.copy(reuseComponents = reuseComponents) }
        public fun removeComponents(removeComponents: Boolean): Builder =
            apply { built = built.copy(removeComponents = removeComponents) }
        public fun moveAllToComponents(moveAllToComponents: Boolean): Builder =
            apply { built = built.copy(moveAllToComponents = moveAllToComponents) }
        public fun moveDuplicatesToComponents(moveDuplicatesToComponents: Boolean): Builder =
            apply { built = built.copy(moveDuplicatesToComponents = moveDuplicatesToComponents) }
        public fun build(): OptimizerRules = built
    }

    public companion object {
        @JvmStatic
        public fun builder(): Builder = Builder(OptimizerRules())
    }

    internal fun isEnabled(type: String): Boolean = when (type) {
        "reuseComponents" -> reuseComponents
        "removeComponents" -> removeComponents
        "moveAllToComponents" -> moveAllToComponents
        "moveDuplicatesToComponents" -> moveDuplicatesToComponents
        else -> false
    }
}

/**
 * Per-kind exclusions. `schema = true` drops report elements whose target path contains `.schemas.`.
 *
 * Upstream: packages/optimizer/src/types.ts (`DisableOptimizationFor`)
 */
public data class DisableOptimizationFor @JvmOverloads constructor(
    public val schema: Boolean = false,
) {
    public fun toBuilder(): Builder = Builder(this)

    public class Builder internal constructor(private var built: DisableOptimizationFor) {
        public fun schema(schema: Boolean): Builder = apply { built = built.copy(schema = schema) }
        public fun build(): DisableOptimizationFor = built
    }

    public companion object {
        @JvmStatic
        public fun builder(): Builder = Builder(DisableOptimizationFor())
    }
}

/**
 * Options of [Optimizer.getOptimizedDocument] / [Optimizer.getOptimizedDocumentMap].
 *
 * Upstream: packages/optimizer/src/types.ts (`Options`)
 */
public data class OptimizerOptions @JvmOverloads constructor(
    public val rules: OptimizerRules = OptimizerRules(),
    public val output: Output = Output.YAML,
    public val disableOptimizationFor: DisableOptimizationFor = DisableOptimizationFor(),
) {
    public fun toBuilder(): Builder = Builder(this)

    public class Builder internal constructor(private var built: OptimizerOptions) {
        public fun rules(rules: OptimizerRules): Builder = apply { built = built.copy(rules = rules) }
        public fun output(output: Output): Builder = apply { built = built.copy(output = output) }
        public fun disableOptimizationFor(disableOptimizationFor: DisableOptimizationFor): Builder =
            apply { built = built.copy(disableOptimizationFor = disableOptimizationFor) }
        public fun build(): OptimizerOptions = built
    }

    public companion object {
        @JvmStatic
        public fun builder(): Builder = Builder(OptimizerOptions())
    }
}
