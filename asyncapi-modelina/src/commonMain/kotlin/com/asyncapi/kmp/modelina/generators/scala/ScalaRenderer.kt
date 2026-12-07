package com.asyncapi.kmp.modelina.generators.scala

import com.asyncapi.kmp.modelina.jscompat.jsToString
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import com.asyncapi.kmp.modelina.render.AbstractRenderer
import com.asyncapi.kmp.modelina.render.CommonPreset
import com.asyncapi.kmp.modelina.util.FormatHelpers
import kotlin.jvm.JvmOverloads

/**
 * Common renderer for Scala.
 *
 * Upstream: src/generators/scala/ScalaRenderer.ts
 */
public abstract class ScalaRenderer<R : ScalaRenderer<R, P, M>, P : CommonPreset<R, M>, M : ConstrainedMetaModel> internal constructor(
    options: ScalaOptions,
    presets: List<P>,
    model: M,
    inputModel: InputMetaModel,
    public val dependencyManager: ScalaDependencyManager,
) : AbstractRenderer<ScalaOptions, R, P, M>(options, presets, model, inputModel) {
    public fun renderComments(lines: String): String = renderComments(listOf(lines))

    public fun renderComments(lines: List<String>): String {
        val renderedLines = FormatHelpers.breakLines(lines).joinToString("\n") { " * $it" }
        return "/**\n$renderedLines\n */"
    }

    /**
     * Renders `@AnnotationName` with an optional argument list.
     *
     * @param value `null` = no arguments; a map = named arguments `name=value` (an empty name renders the value
     * only); a list = arguments named by index (upstream `Object.entries`); anything else = one positional argument
     */
    @JvmOverloads
    public fun renderAnnotation(annotationName: String, value: Any? = null): String {
        val name = "@$annotationName"
        val entries = when (value) {
            null -> return name
            is Map<*, *> -> value.entries.map { (key, entryValue) -> jsToString(key) to entryValue }
            is List<*> -> value.mapIndexed { index, entryValue -> index.toString() to entryValue }
            else -> return "$name(${jsToString(value)})"
        }
        if (entries.isEmpty()) return name
        val values = entries.joinToString(", ") { (paramName, entryValue) ->
            when {
                paramName.isNotEmpty() -> "$paramName=${jsToString(entryValue)}"
                // JS `Array.join` renders a `null` entry as empty
                entryValue == null -> ""
                else -> jsToString(entryValue)
            }
        }
        return "$name($values)"
    }
}
