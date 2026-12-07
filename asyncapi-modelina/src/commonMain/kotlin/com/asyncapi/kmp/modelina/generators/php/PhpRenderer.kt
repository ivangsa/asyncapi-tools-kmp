package com.asyncapi.kmp.modelina.generators.php

import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import com.asyncapi.kmp.modelina.render.AbstractRenderer
import com.asyncapi.kmp.modelina.render.CommonPreset
import com.asyncapi.kmp.modelina.util.FormatHelpers

/**
 * Common renderer for PHP.
 *
 * Upstream: src/generators/php/PhpRenderer.ts
 */
public abstract class PhpRenderer<R : PhpRenderer<R, P, M>, P : CommonPreset<R, M>, M : ConstrainedMetaModel> internal constructor(
    options: PhpOptions,
    presets: List<P>,
    model: M,
    inputModel: InputMetaModel,
    public val dependencyManager: PhpDependencyManager,
) : AbstractRenderer<PhpOptions, R, P, M>(options, presets, model, inputModel) {
    public fun renderComments(lines: String): String = renderComments(listOf(lines))

    /** The [lines] as `* line` comment lines (without the `/**`, `*/` delimiters). */
    public fun renderComments(lines: List<String>): String =
        FormatHelpers.breakLines(lines).joinToString("\n") { "* $it" }
}
