package com.asyncapi.kmp.tools.diff

import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic

/**
 * Options of [diff].
 *
 * [overrides] replaces entries in the version's rule table for this call only.
 * Keys are JSON pointers, with a star for a patterned field or an array index
 * (for example `/servers/star/protocol`).
 *
 * Upstream: packages/diff/src/types.ts (`Config`)
 */
public data class DiffOptions @JvmOverloads constructor(
    public val overrides: Map<String, Classifier> = emptyMap(),
    public val output: DiffOutputFormat = DiffOutputFormat.JSON,
    public val markdownSubtype: MarkdownSubtype = MarkdownSubtype.JSON,
) {
    public fun toBuilder(): Builder = Builder(this)

    public class Builder internal constructor(private var built: DiffOptions) {
        public fun overrides(overrides: Map<String, Classifier>): Builder =
            apply { built = built.copy(overrides = overrides) }
        public fun output(output: DiffOutputFormat): Builder = apply { built = built.copy(output = output) }
        public fun markdownSubtype(markdownSubtype: MarkdownSubtype): Builder =
            apply { built = built.copy(markdownSubtype = markdownSubtype) }
        public fun build(): DiffOptions = built
    }

    public companion object {
        @JvmStatic
        public fun builder(): Builder = Builder(DiffOptions())
    }
}
