package com.asyncapi.kmp.modelina.generators.cplusplus

import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumValueModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectPropertyModel
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import com.asyncapi.kmp.modelina.render.EnumItemPresetArgs
import com.asyncapi.kmp.modelina.render.PropertyPresetArgs

// Upstream: src/generators/cplusplus/renderers/{Class,Enum}Renderer.ts (renderers + default presets).

/** Renderer for C++'s `struct` type. Upstream: `ClassRenderer`. */
public class CplusplusClassRenderer internal constructor(
    options: CplusplusOptions,
    presets: List<CplusplusClassPreset>,
    model: ConstrainedObjectModel,
    inputModel: InputMetaModel,
    dependencyManager: CplusplusDependencyManager,
) : CplusplusRenderer<CplusplusClassRenderer, CplusplusClassPreset, ConstrainedObjectModel>(
    options,
    presets,
    model,
    inputModel,
    dependencyManager,
) {
    public fun defaultSelf(): String {
        val content = listOf(renderProperties(), runAdditionalContentPreset())
        return "struct ${model.name} {\n${indent(renderBlock(content, 2))}\n};"
    }

    /** Render all the properties for the class by calling the property preset per property. */
    public fun renderProperties(): String = renderBlock(model.properties.values.map(::runPropertyPreset))

    public fun runPropertyPreset(property: ConstrainedObjectPropertyModel): String =
        runPreset({ it.property }) { PropertyPresetArgs(model, inputModel, renderer, it, property) }
}

internal val CplusplusDefaultClassPreset: CplusplusClassPreset = CplusplusClassPreset(
    self = { it.renderer.defaultSelf() },
    property = { "${it.property.property.type} ${it.property.propertyName};" },
)

/** Renderer for C++'s `enum class` type. Upstream: `EnumRenderer`. */
public class CplusplusEnumRenderer internal constructor(
    options: CplusplusOptions,
    presets: List<CplusplusEnumPreset>,
    model: ConstrainedEnumModel,
    inputModel: InputMetaModel,
    dependencyManager: CplusplusDependencyManager,
) : CplusplusRenderer<CplusplusEnumRenderer, CplusplusEnumPreset, ConstrainedEnumModel>(
    options,
    presets,
    model,
    inputModel,
    dependencyManager,
) {
    public fun defaultSelf(): String {
        val content = listOf(renderItems(), runAdditionalContentPreset())
        return "enum class ${model.name} {\n${indent(renderBlock(content, 2))}\n};"
    }

    /** The items, comma separated on one line. */
    public fun renderItems(): String = model.values.joinToString(", ") { runItemPreset(it) }

    public fun runItemPreset(item: ConstrainedEnumValueModel): String =
        runPreset({ it.item }) { EnumItemPresetArgs(model, inputModel, renderer, it, item) }
}

internal val CplusplusDefaultEnumPreset: CplusplusEnumPreset = CplusplusEnumPreset(
    self = { it.renderer.defaultSelf() },
    // QUIRK Q162 (kept): upstream's `key = value` branch tests `item.value instanceof ConstrainedIntegerModel`, never
    // true for an enum value: items are keys only
    item = { it.item.key },
)
