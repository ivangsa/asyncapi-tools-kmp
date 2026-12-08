package com.asyncapi.kmp.tools.diff

import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic

/**
 * Classification of adding, removing, or editing one JSON-pointer shape.
 *
 * Upstream: packages/diff/src/types.ts (`Classifier`)
 */
public data class Classifier @JvmOverloads constructor(
    public val add: ChangeType = ChangeType.UNCLASSIFIED,
    public val remove: ChangeType = ChangeType.UNCLASSIFIED,
    public val edit: ChangeType = ChangeType.UNCLASSIFIED,
) {
    public fun toBuilder(): Builder = Builder(this)

    public class Builder internal constructor(private var built: Classifier) {
        public fun add(add: ChangeType): Builder = apply { built = built.copy(add = add) }
        public fun remove(remove: ChangeType): Builder = apply { built = built.copy(remove = remove) }
        public fun edit(edit: ChangeType): Builder = apply { built = built.copy(edit = edit) }
        public fun build(): Classifier = built
    }

    public companion object {
        @JvmStatic
        public fun builder(): Builder = Builder(Classifier())

        internal fun unclassified(): Classifier = Classifier()
    }
}
