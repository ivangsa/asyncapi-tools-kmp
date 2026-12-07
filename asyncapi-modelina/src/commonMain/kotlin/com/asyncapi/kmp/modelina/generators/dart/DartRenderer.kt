package com.asyncapi.kmp.modelina.generators.dart

import com.asyncapi.kmp.modelina.jscompat.jsToString
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import com.asyncapi.kmp.modelina.render.AbstractRenderer
import com.asyncapi.kmp.modelina.render.CommonPreset
import com.asyncapi.kmp.modelina.util.FormatHelpers
import kotlin.jvm.JvmOverloads

/**
 * Common renderer for Dart.
 *
 * Upstream: src/generators/dart/DartRenderer.ts
 */
public abstract class DartRenderer<R : DartRenderer<R, P, M>, P : CommonPreset<R, M>, M : ConstrainedMetaModel> internal constructor(
    options: DartOptions,
    presets: List<P>,
    model: M,
    inputModel: InputMetaModel,
    public val dependencyManager: DartDependencyManager,
) : AbstractRenderer<DartOptions, R, P, M>(options, presets, model, inputModel) {
    public fun renderComments(lines: String): String = renderComments(listOf(lines))

    public fun renderComments(lines: List<String>): String {
        val renderedLines = FormatHelpers.breakLines(lines).joinToString("\n") { " * $it" }
        return "/**\n$renderedLines\n */"
    }

    /**
     * Renders `@AnnotationName` with an optional argument list.
     *
     * @param value `null` = no arguments; a map = named arguments `name=value` (an empty name renders the value
     * only); anything else = one positional argument
     */
    @JvmOverloads
    public fun renderAnnotation(annotationName: String, value: Any? = null): String {
        val name = "@${FormatHelpers.upperFirst(annotationName)}"
        val values = when (value) {
            null -> return name
            is Map<*, *> -> value.entries.joinToString(", ") { (paramName, entryValue) ->
                val paramText = jsToString(paramName)
                if (paramText.isNotEmpty()) "$paramText=${jsToString(entryValue)}" else jsToString(entryValue)
            }
            else -> jsToString(value)
        }
        return "$name($values)"
    }
}
