package com.asyncapi.kmp.modelina.generators.java

import com.asyncapi.kmp.modelina.jscompat.jsToString
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import com.asyncapi.kmp.modelina.render.AbstractRenderer
import com.asyncapi.kmp.modelina.render.CommonPreset
import com.asyncapi.kmp.modelina.util.FormatHelpers
import kotlin.jvm.JvmOverloads

private const val BACKSLASH = '\\'

/** Java escapes (after a backslash) of the characters `renderStringLiteral` escapes. */
private val STRING_LITERAL_ESCAPES: Map<Char, Char> = mapOf(
    BACKSLASH to BACKSLASH,
    '\t' to 't',
    '\n' to 'n',
    '\r' to 'r',
    '\u000C' to 'f',
    '"' to '"',
)

/**
 * Java string literal of [value] (escapes backslash, tab, newline, CR, form feed, double quote).
 * Upstream: static `JavaRenderer.renderStringLiteral`.
 */
internal fun javaStringLiteral(value: String): String = buildString {
    append('"')
    for (char in value) {
        val escape = STRING_LITERAL_ESCAPES[char]
        if (escape != null) append(BACKSLASH).append(escape) else append(char)
    }
    append('"')
}

/**
 * Common renderer for Java types.
 *
 * Upstream: src/generators/java/JavaRenderer.ts
 */
public abstract class JavaRenderer<R : JavaRenderer<R, P, M>, P : CommonPreset<R, M>, M : ConstrainedMetaModel> internal constructor(
    options: JavaOptions,
    presets: List<P>,
    model: M,
    inputModel: InputMetaModel,
    public val dependencyManager: JavaDependencyManager,
) : AbstractRenderer<JavaOptions, R, P, M>(options, presets, model, inputModel) {
    public fun renderComments(lines: String): String = renderComments(listOf(lines))

    public fun renderComments(lines: List<String>): String {
        val renderedLines = FormatHelpers.breakLines(lines).joinToString("\n") { " * $it" }
        return "/**\n$renderedLines\n */"
    }

    /**
     * `@Name`, `@Name(value)` or, for a map, `@Name(key=value, ...)` (entries with `null` values skipped; an entry with an
     * empty key renders its value only). Values render as JS `${'$'}{value}`.
     */
    @JvmOverloads
    public fun renderAnnotation(annotationName: String, value: Any? = null): String {
        val name = "@${FormatHelpers.upperFirst(annotationName)}"
        val values = when (value) {
            null -> return name
            is Map<*, *> -> value.entries
                .filter { it.value != null }
                .joinToString(", ") { (paramName, newValue) ->
                    if (paramName != null && paramName != "") "$paramName=${jsToString(newValue)}" else jsToString(newValue)
                }
            else -> jsToString(value)
        }
        return "$name($values)"
    }

    public fun renderStringLiteral(value: String): String = javaStringLiteral(value)
}
