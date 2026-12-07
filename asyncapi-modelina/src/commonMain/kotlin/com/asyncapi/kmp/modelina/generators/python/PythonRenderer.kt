package com.asyncapi.kmp.modelina.generators.python

import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import com.asyncapi.kmp.modelina.render.AbstractRenderer
import com.asyncapi.kmp.modelina.render.CommonPreset
import com.asyncapi.kmp.modelina.util.FormatHelpers

/**
 * Common renderer for Python.
 *
 * Upstream: src/generators/python/PythonRenderer.ts
 */
public abstract class PythonRenderer<R : PythonRenderer<R, P, M>, P : CommonPreset<R, M>, M : ConstrainedMetaModel> internal constructor(
    options: PythonOptions,
    presets: List<P>,
    model: M,
    inputModel: InputMetaModel,
    public val dependencyManager: PythonDependencyManager,
) : AbstractRenderer<PythonOptions, R, P, M>(options, presets, model, inputModel) {
    public fun renderComments(lines: String): String = renderComments(listOf(lines))

    /** A docstring (`"""` block) of the [lines]. */
    public fun renderComments(lines: List<String>): String =
        "\"\"\"\n${FormatHelpers.breakLines(lines).joinToString("\n")}\n\"\"\""
}
