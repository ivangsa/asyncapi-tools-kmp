package com.asyncapi.kmp.modelina.generators.dart

import com.asyncapi.kmp.modelina.jscompat.jsToString
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumValueModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectPropertyModel
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import com.asyncapi.kmp.modelina.render.EnumItemPresetArgs
import com.asyncapi.kmp.modelina.render.PresetArgs
import com.asyncapi.kmp.modelina.render.PropertyPresetArgs

// Upstream: src/generators/dart/renderers/{Class,Enum}Renderer.ts (renderers + default presets).

/** Renderer for Dart's `class` type. Upstream: `ClassRenderer` (its always-empty `renderAccessors` dropped). */
public class DartClassRenderer internal constructor(
    options: DartOptions,
    presets: List<DartClassPreset>,
    model: ConstrainedObjectModel,
    inputModel: InputMetaModel,
    dependencyManager: DartDependencyManager,
) : DartRenderer<DartClassRenderer, DartClassPreset, ConstrainedObjectModel>(options, presets, model, inputModel, dependencyManager) {
    public fun defaultSelf(): String {
        val content = listOf(renderProperties(), runCtorPreset(), runAdditionalContentPreset())
        return "class ${model.name} {\n${indent(renderBlock(content, 2))}\n}"
    }

    public fun runCtorPreset(): String = runPreset({ it.ctor }) { PresetArgs(model, inputModel, renderer, it) }

    /** Render all the properties for the class. */
    public fun renderProperties(): String = renderBlock(model.properties.values.map(::runPropertyPreset))

    public fun runPropertyPreset(property: ConstrainedObjectPropertyModel): String =
        runPreset({ it.property }) { PropertyPresetArgs(model, inputModel, renderer, it, property) }
}

internal val DartDefaultClassPreset: DartClassPreset = DartClassPreset(
    self = { it.renderer.defaultSelf() },
    property = { "${it.property.property.type}? ${it.property.propertyName};" },
    ctor = { "${it.model.name}();" },
)

/** Renderer for Dart's `enum` type. Upstream: `EnumRenderer`. */
public class DartEnumRenderer internal constructor(
    options: DartOptions,
    presets: List<DartEnumPreset>,
    model: ConstrainedEnumModel,
    inputModel: InputMetaModel,
    dependencyManager: DartDependencyManager,
) : DartRenderer<DartEnumRenderer, DartEnumPreset, ConstrainedEnumModel>(options, presets, model, inputModel, dependencyManager) {
    public fun defaultSelf(): String = "enum ${model.name} {\n${indent(renderBlock(listOf(renderItems()), 2))}\n}"

    /** The items, comma separated. */
    public fun renderItems(): String = model.values.joinToString(", ") { runItemPreset(it) }

    public fun runItemPreset(item: ConstrainedEnumValueModel): String =
        runPreset({ it.item }) { EnumItemPresetArgs(model, inputModel, renderer, it, item) }
}

internal val DartDefaultEnumPreset: DartEnumPreset = DartEnumPreset(
    self = { it.renderer.defaultSelf() },
    item = { jsToString(it.item.value) },
)
