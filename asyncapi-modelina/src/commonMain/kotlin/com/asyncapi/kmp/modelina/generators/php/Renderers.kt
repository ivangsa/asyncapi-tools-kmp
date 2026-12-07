package com.asyncapi.kmp.modelina.generators.php

import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumValueModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectPropertyModel
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import com.asyncapi.kmp.modelina.render.EnumItemPresetArgs
import com.asyncapi.kmp.modelina.render.PresetArgs
import com.asyncapi.kmp.modelina.render.PropertyPresetArgs
import com.asyncapi.kmp.modelina.util.FormatHelpers

// Upstream: src/generators/php/renderers/{Class,Enum}Renderer.ts (renderers + default presets).

/** Renderer for PHP's `final class` type. Upstream: `ClassRenderer`. */
public class PhpClassRenderer internal constructor(
    options: PhpOptions,
    presets: List<PhpClassPreset>,
    model: ConstrainedObjectModel,
    inputModel: InputMetaModel,
    dependencyManager: PhpDependencyManager,
) : PhpRenderer<PhpClassRenderer, PhpClassPreset, ConstrainedObjectModel>(options, presets, model, inputModel, dependencyManager) {
    public fun defaultSelf(): String {
        val content = listOf(renderProperties(), runCtorPreset(), renderAccessors(), runAdditionalContentPreset())
        return "final class ${model.name}\n{\n${indent(renderBlock(content, 2))}\n}\n"
    }

    public fun runCtorPreset(): String = runPreset({ it.ctor }) { PresetArgs(model, inputModel, renderer, it) }

    /** Render all the properties for the class. */
    public fun renderProperties(): String = renderBlock(model.properties.values.map(::runPropertyPreset))

    public fun runPropertyPreset(property: ConstrainedObjectPropertyModel): String =
        runPreset({ it.property }) { PropertyPresetArgs(model, inputModel, renderer, it, property) }

    /** Render all the accessors (getter and setter) for the properties. */
    public fun renderAccessors(): String = renderBlock(
        model.properties.values.map { renderBlock(listOf(runGetterPreset(it), runSetterPreset(it))) },
        2,
    )

    public fun runGetterPreset(property: ConstrainedObjectPropertyModel): String =
        runPreset({ it.getter }) { PropertyPresetArgs(model, inputModel, renderer, it, property) }

    public fun runSetterPreset(property: ConstrainedObjectPropertyModel): String =
        runPreset({ it.setter }) { PropertyPresetArgs(model, inputModel, renderer, it, property) }
}

/** Declared type of [property]: optional properties are nullable (`?type`), except `mixed`. */
private fun propertyType(property: ConstrainedObjectPropertyModel): String {
    val type = property.property.type
    return if (property.required || type == "mixed") type else "?$type"
}

internal val PhpDefaultClassPreset: PhpClassPreset = PhpClassPreset(
    self = { it.renderer.defaultSelf() },
    property = { "private ${propertyType(it.property)} \$${it.property.propertyName};" },
    getter = {
        val name = it.property.propertyName
        "public function get${FormatHelpers.toPascalCase(name)}(): ${propertyType(it.property)} { return \$this->$name; }"
    },
    setter = {
        val name = it.property.propertyName
        "public function set${FormatHelpers.toPascalCase(name)}(${propertyType(it.property)} \$$name): void { \$this->$name = \$$name; }"
    },
)

/** Renderer for PHP's `enum` type. Upstream: `EnumRenderer`. */
public class PhpEnumRenderer internal constructor(
    options: PhpOptions,
    presets: List<PhpEnumPreset>,
    model: ConstrainedEnumModel,
    inputModel: InputMetaModel,
    dependencyManager: PhpDependencyManager,
) : PhpRenderer<PhpEnumRenderer, PhpEnumPreset, ConstrainedEnumModel>(options, presets, model, inputModel, dependencyManager) {
    public fun defaultSelf(): String {
        val content = listOf(renderItems(), runAdditionalContentPreset())
        return "enum ${model.name}\n{\n${indent(renderBlock(content, 2))}\n}\n"
    }

    public fun renderItems(): String = model.values.joinToString("\n") { runItemPreset(it) }

    public fun runItemPreset(item: ConstrainedEnumValueModel): String =
        runPreset({ it.item }) { EnumItemPresetArgs(model, inputModel, renderer, it, item) }
}

internal val PhpDefaultEnumPreset: PhpEnumPreset = PhpEnumPreset(
    self = { it.renderer.defaultSelf() },
    item = { "case ${it.item.key};" },
)
