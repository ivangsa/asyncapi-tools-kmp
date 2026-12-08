package com.asyncapi.kmp.generator

import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic

/**
 * Operations selected for generation (D34). Empty list = no restriction.
 *
 * @property operationIds operation ids to include; all when empty
 * @property excludeOperationIds operation ids to skip (wins over [operationIds])
 * @property bindingTypes keep operations whose `bindings` declare one of these protocols (e.g. `kafka`); all when empty
 *
 * Upstream: zenwave-sdk `AbstractAsyncapiGenerator` options `operationIds`, `excludeOperationIds`, `bindingTypes`
 */
public data class OperationFilters @JvmOverloads constructor(
    val operationIds: List<String> = emptyList(),
    val excludeOperationIds: List<String> = emptyList(),
    val bindingTypes: List<String> = emptyList(),
) {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: OperationFilters) {
        public fun operationIds(operationIds: List<String>): Builder = apply { built = built.copy(operationIds = operationIds) }
        public fun excludeOperationIds(excludeOperationIds: List<String>): Builder =
            apply { built = built.copy(excludeOperationIds = excludeOperationIds) }
        public fun bindingTypes(bindingTypes: List<String>): Builder = apply { built = built.copy(bindingTypes = bindingTypes) }
        public fun build(): OperationFilters = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(OperationFilters())
    }
}
