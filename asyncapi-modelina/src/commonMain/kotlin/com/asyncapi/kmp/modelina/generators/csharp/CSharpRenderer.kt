package com.asyncapi.kmp.modelina.generators.csharp

import com.asyncapi.kmp.modelina.jscompat.jsToString
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import com.asyncapi.kmp.modelina.render.AbstractRenderer
import com.asyncapi.kmp.modelina.render.CommonPreset
import com.asyncapi.kmp.modelina.util.FormatHelpers

/**
 * Common renderer for C# types.
 *
 * Upstream: src/generators/csharp/CSharpRenderer.ts
 */
public abstract class CSharpRenderer<R : CSharpRenderer<R, P, M>, P : CommonPreset<R, M>, M : ConstrainedMetaModel> internal constructor(
    options: CSharpOptions,
    presets: List<P>,
    model: M,
    inputModel: InputMetaModel,
    public val dependencyManager: CSharpDependencyManager,
) : AbstractRenderer<CSharpOptions, R, P, M>(options, presets, model, inputModel) {
    public fun renderComments(lines: String): String = renderComments(listOf(lines))

    public fun renderComments(lines: List<String>): String = FormatHelpers.breakLines(lines).joinToString("\n") { "// $it" }
}

/**
 * Rendered `const` value of [model], if any.
 *
 * QUIRK Q60 (fixed): upstream checks only that `options.const` exists and renders `= ${value}`, so a const the
 * constant constraint has no value for (numbers, booleans, objects, unmatched enum values) renders `= undefined`.
 * Ours: such a property is rendered as a regular (non-const) property.
 */
internal fun constValueOf(model: ConstrainedMetaModel): String? = model.options.const?.value?.let(::jsToString)
