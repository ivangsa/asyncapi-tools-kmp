package com.asyncapi.kmp.modelina.generators.go

import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import com.asyncapi.kmp.modelina.render.AbstractRenderer
import com.asyncapi.kmp.modelina.render.CommonPreset
import com.asyncapi.kmp.modelina.util.FormatHelpers

/**
 * Common renderer for Go types.
 *
 * Upstream: src/generators/go/GoRenderer.ts
 */
public abstract class GoRenderer<R : GoRenderer<R, P, M>, P : CommonPreset<R, M>, M : ConstrainedMetaModel> internal constructor(
    options: GoOptions,
    presets: List<P>,
    model: M,
    inputModel: InputMetaModel,
    public val dependencyManager: GoDependencyManager,
) : AbstractRenderer<GoOptions, R, P, M>(options, presets, model, inputModel) {
    public fun renderComments(lines: String): String = renderComments(listOf(lines))

    /** `// line` per line (`\n` in a line breaks it); no lines = `""`. */
    public fun renderComments(lines: List<String>): String =
        FormatHelpers.breakLines(lines).joinToString("\n") { "// $it" }
}
