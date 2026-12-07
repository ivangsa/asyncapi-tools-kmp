package com.asyncapi.kmp.modelina.generators.rust

import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import com.asyncapi.kmp.modelina.render.AbstractRenderer
import com.asyncapi.kmp.modelina.render.CommonPreset
import com.asyncapi.kmp.modelina.util.FormatHelpers

/**
 * Common renderer for Rust types.
 *
 * Upstream: src/generators/rust/RustRenderer.ts
 */
public abstract class RustRenderer<R : RustRenderer<R, P, M>, P : CommonPreset<R, M>, M : ConstrainedMetaModel> internal constructor(
    options: RustOptions,
    presets: List<P>,
    model: M,
    inputModel: InputMetaModel,
    public val dependencyManager: RustDependencyManager,
) : AbstractRenderer<RustOptions, R, P, M>(options, presets, model, inputModel) {
    public fun renderComments(lines: String): String = renderComments(listOf(lines))

    public fun renderComments(lines: List<String>): String = FormatHelpers.breakLines(lines).joinToString("\n") { "// $it" }

    /** `#[derive(...)]` with the traits [model] can derive, sorted. */
    public fun renderMacro(model: ConstrainedMetaModel): String {
        val derive = mutableListOf("Serialize", "Deserialize", "Clone", "Debug", "PartialEq")
        if (deriveHash(model)) derive.add("Hash")
        if (deriveCopy(model)) derive.add("Copy")
        if (deriveEq(model)) derive.add("Eq")
        if (derivePartialOrd(model)) derive.add("PartialOrd")
        if (deriveOrd(model)) derive.add("Ord")
        return "#[derive(${derive.sorted().joinToString(", ")})]"
    }
}
