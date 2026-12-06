package com.asyncapi.kmp.modelina.generators.typescript

import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectPropertyModel
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import com.asyncapi.kmp.modelina.render.AbstractRenderer
import com.asyncapi.kmp.modelina.render.CommonPreset
import com.asyncapi.kmp.modelina.render.PresetHook
import com.asyncapi.kmp.modelina.render.PropertyPresetArgs
import com.asyncapi.kmp.modelina.util.FormatHelpers

/**
 * Common renderer for TypeScript types.
 *
 * Upstream: src/generators/typescript/TypeScriptRenderer.ts
 */
public abstract class TypeScriptRenderer<R : TypeScriptRenderer<R, P, M>, P : CommonPreset<R, M>, M : ConstrainedMetaModel> internal constructor(
    options: TypeScriptOptions,
    presets: List<P>,
    model: M,
    inputModel: InputMetaModel,
    public val dependencyManager: TypeScriptDependencyManager,
) : AbstractRenderer<TypeScriptOptions, R, P, M>(options, presets, model, inputModel) {
    public fun renderComments(lines: String): String = renderComments(listOf(lines))

    public fun renderComments(lines: List<String>): String {
        val renderedLines = FormatHelpers.breakLines(lines).joinToString("\n") { " * $it" }
        return "/**\n$renderedLines\n */"
    }
}

/**
 * Common renderer for TypeScript object models (classes and interfaces).
 *
 * Upstream: src/generators/typescript/TypeScriptObjectRenderer.ts
 */
public abstract class TypeScriptObjectRenderer<R : TypeScriptObjectRenderer<R, P>, P : CommonPreset<R, ConstrainedObjectModel>> internal constructor(
    options: TypeScriptOptions,
    presets: List<P>,
    model: ConstrainedObjectModel,
    inputModel: InputMetaModel,
    dependencyManager: TypeScriptDependencyManager,
) : TypeScriptRenderer<R, P, ConstrainedObjectModel>(options, presets, model, inputModel, dependencyManager) {
    /** The `property` hook of a preset group. */
    internal abstract fun propertyHook(preset: P): PresetHook<PropertyPresetArgs<R>>?

    /** Render all the properties for the model by calling the property preset per property. */
    public fun renderProperties(): String = renderBlock(model.properties.values.map(::runPropertyPreset))

    public fun renderProperty(property: ConstrainedObjectPropertyModel): String {
        val requiredProperty = if (!property.required) "?" else ""
        val preRenderedProperty = if (options.rawPropertyNames && options.modelType == TsModelType.INTERFACE) {
            "'${property.unconstrainedPropertyName}'"
        } else {
            property.propertyName
        }
        val renderedProperty = "$preRenderedProperty$requiredProperty"

        val constValue = constValueOf(property.property)
        if (constValue != null) {
            val initializer = if (options.modelType == TsModelType.CLASS) " = $constValue" else ""
            return "$renderedProperty: $constValue$initializer;"
        }
        return "$renderedProperty: ${property.property.type};"
    }

    public fun runPropertyPreset(property: ConstrainedObjectPropertyModel): String =
        runPreset(::propertyHook) { PropertyPresetArgs(model, inputModel, renderer, it, property) }
}
