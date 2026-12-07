package com.asyncapi.kmp.modelina.generators.javascript

import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import com.asyncapi.kmp.modelina.render.AbstractRenderer
import com.asyncapi.kmp.modelina.render.CommonPreset
import com.asyncapi.kmp.modelina.util.FormatHelpers

/**
 * Common renderer for JavaScript types.
 *
 * Upstream: src/generators/javascript/JavaScriptRenderer.ts
 */
public abstract class JavaScriptRenderer<R : JavaScriptRenderer<R, P, M>, P : CommonPreset<R, M>, M : ConstrainedMetaModel> internal constructor(
    options: JavaScriptOptions,
    presets: List<P>,
    model: M,
    inputModel: InputMetaModel,
    public val dependencyManager: JavaScriptDependencyManager,
) : AbstractRenderer<JavaScriptOptions, R, P, M>(options, presets, model, inputModel) {
    public fun renderComments(lines: String): String = renderComments(listOf(lines))

    /** JSDoc block, one ` * line` per line (`\n` in a line breaks it). */
    public fun renderComments(lines: List<String>): String {
        val content = FormatHelpers.breakLines(lines).joinToString("\n") { " * $it" }
        return "/**\n$content\n */"
    }
}
