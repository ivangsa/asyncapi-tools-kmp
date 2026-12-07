package com.asyncapi.kmp.modelina.generators.typescript

import com.asyncapi.kmp.modelina.jscompat.jsToString
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumValueModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectPropertyModel
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import com.asyncapi.kmp.modelina.render.EnumItemPresetArgs
import com.asyncapi.kmp.modelina.render.PresetArgs
import com.asyncapi.kmp.modelina.render.PresetHook
import com.asyncapi.kmp.modelina.render.PropertyPresetArgs

// Upstream: src/generators/typescript/renderers/{Class,Interface,Enum,Type}Renderer.ts (renderers + default presets).

/** Renderer for TypeScript's `class` type. Upstream: `ClassRenderer`. */
public class TsClassRenderer internal constructor(
    options: TypeScriptOptions,
    presets: List<TsClassPreset>,
    model: ConstrainedObjectModel,
    inputModel: InputMetaModel,
    dependencyManager: TypeScriptDependencyManager,
) : TypeScriptObjectRenderer<TsClassRenderer, TsClassPreset>(options, presets, model, inputModel, dependencyManager) {
    override fun propertyHook(preset: TsClassPreset): PresetHook<PropertyPresetArgs<TsClassRenderer>>? = preset.property

    public fun defaultSelf(): String {
        val content = listOf(renderProperties(), runCtorPreset(), renderAccessors(), runAdditionalContentPreset())
        return "class ${model.name} {\n${indent(renderBlock(content, 2))}\n}"
    }

    public fun runCtorPreset(): String = runPreset({ it.ctor }) { PresetArgs(model, inputModel, renderer, it) }

    public fun renderAccessors(): String {
        val content = model.properties.values.map { property ->
            renderBlock(listOf(runGetterPreset(property), runSetterPreset(property)))
        }
        return renderBlock(content, 2)
    }

    public fun runGetterPreset(property: ConstrainedObjectPropertyModel): String =
        runPreset({ it.getter }) { PropertyPresetArgs(model, inputModel, renderer, it, property) }

    public fun runSetterPreset(property: ConstrainedObjectPropertyModel): String =
        runPreset({ it.setter }) { PropertyPresetArgs(model, inputModel, renderer, it, property) }
}

private fun optionalSuffix(property: ConstrainedObjectPropertyModel): String = if (!property.required) " | undefined" else ""

internal val TsDefaultClassPreset: TsClassPreset = TsClassPreset(
    self = { it.renderer.defaultSelf() },
    ctor = { args ->
        val renderer = args.renderer
        val assignments = mutableListOf<String>()
        val ctorProperties = mutableListOf<String>()
        for ((propertyName, property) in args.model.properties) {
            // if const value exists we should not render it in the constructor
            // QUIRK Q181 (fixed): upstream skips every const, also those without a rendered value (boolean/number
            // consts), which are then never initialized. Ours: skip only consts with a rendered value.
            if (constValueOf(property.property) != null) continue
            assignments.add("this._$propertyName = input.$propertyName;")
            ctorProperties.add(renderer.renderProperty(property).replaceFirst(";", ","))
        }
        "constructor(input: {\n${renderer.indent(renderer.renderBlock(ctorProperties))}\n}) {\n" +
            "${renderer.indent(renderer.renderBlock(assignments))}\n}"
    },
    property = { "private _${it.renderer.renderProperty(it.property)}" },
    getter = { args ->
        val property = args.property
        val type = constValueOf(property.property) ?: property.property.type
        "get ${property.propertyName}(): $type${optionalSuffix(property)} { return this._${property.propertyName}; }"
    },
    setter = { args ->
        val property = args.property
        // if const value exists we should not render a setter
        if (constValueOf(property.property) != null) {
            ""
        } else {
            "set ${property.propertyName}(${property.propertyName}: ${property.property.type}${optionalSuffix(property)}) " +
                "{ this._${property.propertyName} = ${property.propertyName}; }"
        }
    },
)

/** Renderer for TypeScript's `interface` type. Upstream: `InterfaceRenderer`. */
public class TsInterfaceRenderer internal constructor(
    options: TypeScriptOptions,
    presets: List<TsInterfacePreset>,
    model: ConstrainedObjectModel,
    inputModel: InputMetaModel,
    dependencyManager: TypeScriptDependencyManager,
) : TypeScriptObjectRenderer<TsInterfaceRenderer, TsInterfacePreset>(options, presets, model, inputModel, dependencyManager) {
    override fun propertyHook(preset: TsInterfacePreset): PresetHook<PropertyPresetArgs<TsInterfaceRenderer>>? = preset.property

    public fun defaultSelf(): String {
        val content = listOf(renderProperties(), runAdditionalContentPreset())
        return "interface ${model.name} {\n${indent(renderBlock(content, 2))}\n}"
    }
}

internal val TsDefaultInterfacePreset: TsInterfacePreset = TsInterfacePreset(
    self = { it.renderer.defaultSelf() },
    property = { it.renderer.renderProperty(it.property) },
)

/** Renderer for TypeScript's `enum` type. Upstream: `EnumRenderer`. */
public class TsEnumRenderer internal constructor(
    options: TypeScriptOptions,
    presets: List<TsEnumPreset>,
    model: ConstrainedEnumModel,
    inputModel: InputMetaModel,
    dependencyManager: TypeScriptDependencyManager,
) : TypeScriptRenderer<TsEnumRenderer, TsEnumPreset, ConstrainedEnumModel>(options, presets, model, inputModel, dependencyManager) {
    public fun defaultSelf(): String {
        val content = listOf(renderItems(), runAdditionalContentPreset())
        return "enum ${model.name} {\n${indent(renderBlock(content, 2))}\n}"
    }

    public fun renderUnionEnum(model: ConstrainedEnumModel): String =
        "type ${model.name} = ${model.values.joinToString(" | ") { valueText(it.value) }};"

    public fun renderItems(): String = renderBlock(model.values.map(::runItemPreset))

    public fun runItemPreset(item: ConstrainedEnumValueModel): String =
        runPreset({ it.item }) { EnumItemPresetArgs(model, inputModel, renderer, it, item) }
}

/** Enum values are rendered text (TypeScript enum value constraint); custom constraints may return other values. */
private fun valueText(value: Any?): String = jsToString(value)

internal val TsDefaultEnumPreset: TsEnumPreset = TsEnumPreset(
    self = { args ->
        if (args.renderer.options.enumType == TsEnumType.UNION) {
            args.renderer.renderUnionEnum(args.model)
        } else {
            args.renderer.defaultSelf()
        }
    },
    item = { "${it.item.key} = ${valueText(it.item.value)}," },
)

/** Renderer for TypeScript's `type` type. Upstream: `TypeRenderer`. */
public class TsTypeRenderer internal constructor(
    options: TypeScriptOptions,
    presets: List<TsTypePreset>,
    model: ConstrainedMetaModel,
    inputModel: InputMetaModel,
    dependencyManager: TypeScriptDependencyManager,
) : TypeScriptRenderer<TsTypeRenderer, TsTypePreset, ConstrainedMetaModel>(options, presets, model, inputModel, dependencyManager) {
    public fun defaultSelf(): String = "type ${model.name} = ${model.type};"
}

internal val TsDefaultTypePreset: TsTypePreset = TsTypePreset(
    self = { it.renderer.defaultSelf() },
)
