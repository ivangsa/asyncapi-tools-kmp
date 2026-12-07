package com.asyncapi.kmp.modelina.render

import com.asyncapi.kmp.modelina.generators.CommonGeneratorOptions
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import com.asyncapi.kmp.modelina.util.FormatHelpers
import com.asyncapi.kmp.modelina.util.IndentationTypes
import kotlin.jvm.JvmOverloads

/**
 * Abstract renderer with common helper methods. Built-in languages only (D21): the constructor is internal.
 *
 * Upstream: src/generators/AbstractRenderer.ts. Unused `generator` field dropped. `runPreset(name, params)` takes
 * the hook selector and an args factory instead of a hook name and a params bag.
 *
 * @param R the concrete renderer (passed to hooks as [PresetArgs.renderer])
 * @param P the preset group this renderer runs (e.g. a class preset)
 * @param M the model kind rendered
 * @property presets preset groups in run order: default preset first, then the custom ones
 */
public abstract class AbstractRenderer<O : CommonGeneratorOptions<*, *>, R : AbstractRenderer<O, R, P, M>, P : CommonPreset<R, M>, M : ConstrainedMetaModel> internal constructor(
    public val options: O,
    protected val presets: List<P>,
    public val model: M,
    public val inputModel: InputMetaModel,
) {
    /** `this` as the concrete renderer type, for hook args. */
    @Suppress("UNCHECKED_CAST")
    protected val renderer: R get() = this as R

    public fun renderLine(line: String): String = "$line\n"

    /** Joins the non-empty [lines] with [newLines] newlines. */
    @JvmOverloads
    public fun renderBlock(lines: List<String>, newLines: Int = 1): String =
        lines.filter { it.isNotEmpty() }.joinToString("\n".repeat(newLines))

    @JvmOverloads
    public fun indent(
        content: String,
        size: Int = options.indentation.size,
        type: IndentationTypes = options.indentation.type,
    ): String = FormatHelpers.indent(content, size, type)

    public fun runSelfPreset(): String =
        runPreset({ it.self }) { PresetArgs(model, inputModel, renderer, it) }

    public fun runAdditionalContentPreset(): String =
        runPreset({ it.additionalContent }) { PresetArgs(model, inputModel, renderer, it) }

    /**
     * Runs the [hook] of every preset that has it, in order, threading the content; `""` if none has it.
     *
     * @param args builds the hook args from the content rendered so far
     */
    protected fun <A> runPreset(hook: (P) -> PresetHook<A>?, args: (content: String) -> A): String =
        presets.fold("") { content, preset -> hook(preset)?.render(args(content)) ?: content }
}
