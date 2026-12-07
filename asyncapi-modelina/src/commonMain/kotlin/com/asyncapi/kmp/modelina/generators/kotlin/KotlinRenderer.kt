package com.asyncapi.kmp.modelina.generators.kotlin

import com.asyncapi.kmp.modelina.jscompat.jsToString
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import com.asyncapi.kmp.modelina.render.AbstractRenderer
import com.asyncapi.kmp.modelina.render.CommonPreset
import com.asyncapi.kmp.modelina.util.FormatHelpers
import kotlin.jvm.JvmOverloads

/** Use-site target of an annotation. Upstream: `prefix?: 'field:' | 'get:' | 'param:'`. */
public enum class KotlinAnnotationTarget(public val prefix: String) {
    FIELD("field:"),
    GET("get:"),
    PARAM("param:"),
}

/**
 * Common renderer for Kotlin.
 *
 * Upstream: src/generators/kotlin/KotlinRenderer.ts
 */
public abstract class KotlinRenderer<R : KotlinRenderer<R, P, M>, P : CommonPreset<R, M>, M : ConstrainedMetaModel> internal constructor(
    options: KotlinOptions,
    presets: List<P>,
    model: M,
    inputModel: InputMetaModel,
    public val dependencyManager: KotlinDependencyManager,
) : AbstractRenderer<KotlinOptions, R, P, M>(options, presets, model, inputModel) {
    public fun renderComments(lines: String): String = renderComments(listOf(lines))

    public fun renderComments(lines: List<String>): String {
        val renderedLines = FormatHelpers.breakLines(lines).joinToString("\n") { " * $it" }
        return "/**\n$renderedLines\n */"
    }

    /**
     * Renders `@[target:]AnnotationName` with an optional argument list.
     *
     * @param value `null` = no arguments; a map = named arguments `name=value` (an empty name renders the value
     * only); anything else = one positional argument
     */
    @JvmOverloads
    public fun renderAnnotation(annotationName: String, value: Any? = null, target: KotlinAnnotationTarget? = null): String {
        val name = "@${target?.prefix ?: ""}${FormatHelpers.upperFirst(annotationName)}"
        val entries = when (value) {
            null -> return name
            is Map<*, *> -> value.entries.map { (key, entryValue) -> jsToString(key) to entryValue }
            else -> return "$name(${jsToString(value)})"
        }
        if (entries.isEmpty()) return name
        val values = entries.joinToString(", ") { (paramName, entryValue) ->
            if (paramName.isNotEmpty()) "$paramName=${jsToString(entryValue)}" else jsToString(entryValue)
        }
        return "$name($values)"
    }
}
