package com.asyncapi.kmp.modelina.generators.kotlin

import com.asyncapi.kmp.modelina.jscompat.jsToString
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumValueModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectPropertyModel
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import com.asyncapi.kmp.modelina.render.EnumItemPresetArgs
import com.asyncapi.kmp.modelina.render.PresetArgs
import com.asyncapi.kmp.modelina.render.PropertyPresetArgs

// Upstream: src/generators/kotlin/renderers/{Class,Enum}Renderer.ts (renderers + default presets).

/** Renderer for Kotlin's `class` type (`data class` when it has properties). Upstream: `ClassRenderer`. */
public class KotlinClassRenderer internal constructor(
    options: KotlinOptions,
    presets: List<KotlinClassPreset>,
    model: ConstrainedObjectModel,
    inputModel: InputMetaModel,
    dependencyManager: KotlinDependencyManager,
) : KotlinRenderer<KotlinClassRenderer, KotlinClassPreset, ConstrainedObjectModel>(options, presets, model, inputModel, dependencyManager) {
    public fun defaultSelf(hasProperties: Boolean): String =
        if (hasProperties) defaultWithProperties() else "class ${model.name} {}"

    private fun defaultWithProperties(): String {
        val content = listOf(renderProperties(), runAdditionalContentPreset())
        return "data class ${model.name}(\n${indent(renderBlock(content, 2))}\n)"
    }

    /** Render all the properties for the model by calling the property preset per property. */
    public fun renderProperties(): String = renderBlock(model.properties.values.map(::runPropertyPreset))

    public fun runPropertyPreset(property: ConstrainedObjectPropertyModel): String =
        runPreset({ it.property }) { PropertyPresetArgs(model, inputModel, renderer, it, property) }
}

internal val KotlinDefaultClassPreset: KotlinClassPreset = KotlinClassPreset(
    self = { it.renderer.defaultSelf(it.model.properties.isNotEmpty()) },
    property = { args ->
        val property = args.property
        "val ${property.propertyName}: ${property.property.type}${if (property.required) "" else "? = null"},"
    },
)

/** Renderer for Kotlin's `enum class` type. Upstream: `EnumRenderer`. */
public class KotlinEnumRenderer internal constructor(
    options: KotlinOptions,
    presets: List<KotlinEnumPreset>,
    model: ConstrainedEnumModel,
    inputModel: InputMetaModel,
    dependencyManager: KotlinDependencyManager,
) : KotlinRenderer<KotlinEnumRenderer, KotlinEnumPreset, ConstrainedEnumModel>(options, presets, model, inputModel, dependencyManager) {
    public fun defaultSelf(valueType: String): String {
        val content = listOf(renderItems(), runFromValuePreset(), runAdditionalContentPreset())
        return "enum class ${model.name}(val value: $valueType) {\n${indent(renderBlock(content, 2))}\n}"
    }

    public fun renderItems(): String = model.values.joinToString(", \n", postfix = ";") { runItemPreset(it) }

    public fun runItemPreset(item: ConstrainedEnumValueModel): String =
        runPreset({ it.item }) { EnumItemPresetArgs(model, inputModel, renderer, it, item) }

    public fun runFromValuePreset(): String =
        runPreset({ it.fromValue }) { PresetArgs(model, inputModel, renderer, it) }
}

internal val KotlinDefaultEnumPreset: KotlinEnumPreset = KotlinEnumPreset(
    self = { it.renderer.defaultSelf(it.model.type) },
    // values are rendered text or JSON scalars (Kotlin enum value constraint)
    item = { "${it.item.key}(${jsToString(it.item.value)})" },
)
