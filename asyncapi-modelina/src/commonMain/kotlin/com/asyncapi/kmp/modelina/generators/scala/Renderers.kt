package com.asyncapi.kmp.modelina.generators.scala

import com.asyncapi.kmp.modelina.jscompat.jsToString
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumValueModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectPropertyModel
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import com.asyncapi.kmp.modelina.render.EnumItemPresetArgs
import com.asyncapi.kmp.modelina.render.PresetArgs
import com.asyncapi.kmp.modelina.render.PropertyPresetArgs
import com.asyncapi.kmp.modelina.util.FormatHelpers

// Upstream: src/generators/scala/renderers/{Class,Enum}Renderer.ts (renderers + default presets).

/** Renderer for Scala's `class` type (`case class` when it has properties). Upstream: `ClassRenderer`. */
public class ScalaClassRenderer internal constructor(
    options: ScalaOptions,
    presets: List<ScalaClassPreset>,
    model: ConstrainedObjectModel,
    inputModel: InputMetaModel,
    dependencyManager: ScalaDependencyManager,
) : ScalaRenderer<ScalaClassRenderer, ScalaClassPreset, ConstrainedObjectModel>(options, presets, model, inputModel, dependencyManager) {
    public fun defaultSelf(hasProperties: Boolean): String =
        if (hasProperties) defaultWithProperties() else "class ${model.name} {}"

    private fun defaultWithProperties(): String {
        val content = listOf(renderProperties(), runAdditionalContentPreset())
        return "case class ${model.name}(\n${indent(renderBlock(content, 2))}\n)"
    }

    /** Render all the properties for the model by calling the property preset per property. */
    public fun renderProperties(): String = renderBlock(model.properties.values.map(::runPropertyPreset))

    public fun runPropertyPreset(property: ConstrainedObjectPropertyModel): String =
        runPreset({ it.property }) { PropertyPresetArgs(model, inputModel, renderer, it, property) }
}

internal val ScalaDefaultClassPreset: ScalaClassPreset = ScalaClassPreset(
    self = { it.renderer.defaultSelf(it.model.properties.isNotEmpty()) },
    property = { args ->
        val property = args.property
        val type = if (property.required) property.property.type else "Option[${property.property.type}]"
        "${property.propertyName}: $type,"
    },
)

/** Renderer for Scala's `Enumeration` objects. Upstream: `EnumRenderer`. */
public class ScalaEnumRenderer internal constructor(
    options: ScalaOptions,
    presets: List<ScalaEnumPreset>,
    model: ConstrainedEnumModel,
    inputModel: InputMetaModel,
    dependencyManager: ScalaDependencyManager,
) : ScalaRenderer<ScalaEnumRenderer, ScalaEnumPreset, ConstrainedEnumModel>(options, presets, model, inputModel, dependencyManager) {
    /** The `object ... extends Enumeration`; the `type` line is always indented by 2 spaces (upstream template). */
    public fun defaultSelf(): String {
        val content = listOf(renderItems(), runFromValuePreset(), runAdditionalContentPreset())
        return "object ${model.name} extends Enumeration {\n  type ${model.name} = Value\n\n${indent(renderBlock(content, 2))}\n}"
    }

    public fun renderItems(): String = model.values.joinToString("\n") { runItemPreset(it) }

    public fun runItemPreset(item: ConstrainedEnumValueModel): String =
        runPreset({ it.item }) { EnumItemPresetArgs(model, inputModel, renderer, it, item) }

    public fun runFromValuePreset(): String =
        runPreset({ it.fromValue }) { PresetArgs(model, inputModel, renderer, it) }
}

internal val ScalaDefaultEnumPreset: ScalaEnumPreset = ScalaEnumPreset(
    self = { it.renderer.defaultSelf() },
    // values are rendered text or JSON numbers (Scala enum value constraint)
    item = { "val ${FormatHelpers.toPascalCase(it.item.key)}: ${it.model.name}.Value = Value(${jsToString(it.item.value)})" },
)
