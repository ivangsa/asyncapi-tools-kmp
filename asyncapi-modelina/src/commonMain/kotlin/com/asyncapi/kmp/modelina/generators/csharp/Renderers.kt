package com.asyncapi.kmp.modelina.generators.csharp

import com.asyncapi.kmp.modelina.jscompat.jsToString
import com.asyncapi.kmp.modelina.jscompat.pascalCase
import com.asyncapi.kmp.modelina.metamodel.ConstrainedDictionaryModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumValueModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectPropertyModel
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import com.asyncapi.kmp.modelina.render.EnumItemPresetArgs
import com.asyncapi.kmp.modelina.render.PresetArgs
import com.asyncapi.kmp.modelina.render.PropertyPresetArgs

// Upstream: src/generators/csharp/renderers/{Class,Record,Enum}Renderer.ts (renderers + default presets).

/** Lists and dictionaries need `System.Collections.Generic`. */
private fun addCollectionsDependency(options: CSharpOptions, model: ConstrainedObjectModel, dependencyManager: CSharpDependencyManager) {
    if (options.collectionType == CSharpCollectionType.LIST || model.containsPropertyType<ConstrainedDictionaryModel>()) {
        dependencyManager.addDependency("using System.Collections.Generic;")
    }
}

/** Renderer for C#'s `class` type. Upstream: `ClassRenderer`. */
public class CSharpClassRenderer internal constructor(
    options: CSharpOptions,
    presets: List<CSharpClassPreset>,
    model: ConstrainedObjectModel,
    inputModel: InputMetaModel,
    dependencyManager: CSharpDependencyManager,
) : CSharpRenderer<CSharpClassRenderer, CSharpClassPreset, ConstrainedObjectModel>(options, presets, model, inputModel, dependencyManager) {
    public fun defaultSelf(): String {
        val content = listOf(renderProperties(), runCtorPreset(), renderAccessors(), runAdditionalContentPreset())
        addCollectionsDependency(options, model, dependencyManager)
        return "public partial class ${model.name}\n{\n${indent(renderBlock(content, 2))}\n}"
    }

    public fun renderProperties(): String = renderBlock(model.properties.values.map(::runPropertyPreset))

    public fun renderAccessors(): String = renderBlock(model.properties.values.map(::runAccessorPreset), 2)

    public fun runCtorPreset(): String = runPreset({ it.ctor }) { PresetArgs(model, inputModel, renderer, it) }

    public fun runAccessorPreset(property: ConstrainedObjectPropertyModel): String =
        runPreset({ it.accessor }) { PropertyPresetArgs(model, inputModel, renderer, it, property) }

    public fun runPropertyPreset(property: ConstrainedObjectPropertyModel): String =
        runPreset({ it.property }) { PropertyPresetArgs(model, inputModel, renderer, it, property) }

    public fun runGetterPreset(property: ConstrainedObjectPropertyModel): String =
        runPreset({ it.getter }) { PropertyPresetArgs(model, inputModel, renderer, it, property) }

    public fun runSetterPreset(property: ConstrainedObjectPropertyModel): String =
        runPreset({ it.setter }) { PropertyPresetArgs(model, inputModel, renderer, it, property) }
}

internal val CSharpDefaultClassPreset: CSharpClassPreset = CSharpClassPreset(
    self = { it.renderer.defaultSelf() },
    property = { args ->
        val renderer = args.renderer
        val options = renderer.options
        val property = args.property
        val type = property.property.type
        val constValue = constValueOf(property.property)
        val nullablePropertyEnding = if (options.handleNullable && property.required &&
            !isPrimitive(property) && !isEnum(property) && !isStringRenderingType(property)
        ) {
            " = null!"
        } else {
            ""
        }
        if (options.autoImplementedProperties) {
            val getter = renderer.runGetterPreset(property)
            val setter = renderer.runSetterPreset(property)
            if (constValue != null) {
                "public const $type ${pascalCase(property.propertyName)} { $getter } = $constValue;"
            } else {
                val semiColon = if (nullablePropertyEnding != "") ";" else ""
                "public $type ${pascalCase(property.propertyName)} { $getter $setter }$nullablePropertyEnding$semiColon"
            }
        } else if (constValue != null) {
            "private const $type ${property.propertyName} = $constValue;"
        } else {
            "private $type ${property.propertyName}$nullablePropertyEnding;"
        }
    },
    accessor = { args ->
        val renderer = args.renderer
        val property = args.property
        val formattedAccessorName = pascalCase(property.propertyName)
        if (renderer.options.autoImplementedProperties) {
            ""
        } else if (constValueOf(property.property) != null) {
            "public ${property.property.type} $formattedAccessorName \n{\n  ${renderer.runGetterPreset(property)}\n}"
        } else {
            "public ${property.property.type} $formattedAccessorName \n{\n  ${renderer.runGetterPreset(property)}\n" +
                "  ${renderer.runSetterPreset(property)}\n}"
        }
    },
    getter = { args ->
        if (args.renderer.options.autoImplementedProperties) "get;" else "get { return ${args.property.propertyName}; }"
    },
    setter = { args ->
        if (args.renderer.options.autoImplementedProperties) "set;" else "set { this.${args.property.propertyName} = value; }"
    },
)

/** Renderer for C#'s `record` type. Upstream: `RecordRenderer`. */
public class CSharpRecordRenderer internal constructor(
    options: CSharpOptions,
    presets: List<CSharpRecordPreset>,
    model: ConstrainedObjectModel,
    inputModel: InputMetaModel,
    dependencyManager: CSharpDependencyManager,
) : CSharpRenderer<CSharpRecordRenderer, CSharpRecordPreset, ConstrainedObjectModel>(options, presets, model, inputModel, dependencyManager) {
    public fun defaultSelf(): String {
        val content = listOf(renderProperties(), runAdditionalContentPreset())
        addCollectionsDependency(options, model, dependencyManager)
        return "public partial record ${model.name}\n{\n${indent(renderBlock(content, 2))}\n}"
    }

    public fun renderProperties(): String = renderBlock(model.properties.values.map(::runPropertyPreset))

    public fun runPropertyPreset(property: ConstrainedObjectPropertyModel): String =
        runPreset({ it.property }) { PropertyPresetArgs(model, inputModel, renderer, it, property) }

    public fun runGetterPreset(property: ConstrainedObjectPropertyModel): String =
        runPreset({ it.getter }) { PropertyPresetArgs(model, inputModel, renderer, it, property) }

    public fun runSetterPreset(property: ConstrainedObjectPropertyModel): String =
        runPreset({ it.setter }) { PropertyPresetArgs(model, inputModel, renderer, it, property) }
}

internal val CSharpDefaultRecordPreset: CSharpRecordPreset = CSharpRecordPreset(
    self = { it.renderer.defaultSelf() },
    property = { args ->
        val property = args.property
        val getter = args.renderer.runGetterPreset(property)
        val setter = args.renderer.runSetterPreset(property)
        val constValue = constValueOf(property.property)
        if (constValue != null) {
            "public const ${property.property.type} ${pascalCase(property.propertyName)} = $constValue;"
        } else {
            val required = if (property.required) "required " else ""
            "public $required${property.property.type} ${pascalCase(property.propertyName)} { $getter $setter }"
        }
    },
    getter = { "get;" },
    setter = { "init;" },
    additionalContent = { "" },
)

/** Renderer for C#'s `enum` type (plus an extension class converting from/to the raw values). Upstream: `EnumRenderer`. */
public class CSharpEnumRenderer internal constructor(
    options: CSharpOptions,
    presets: List<CSharpEnumPreset>,
    model: ConstrainedEnumModel,
    inputModel: InputMetaModel,
    dependencyManager: CSharpDependencyManager,
) : CSharpRenderer<CSharpEnumRenderer, CSharpEnumPreset, ConstrainedEnumModel>(options, presets, model, inputModel, dependencyManager) {
    public fun defaultSelf(): String {
        val enumItems = renderItems()
        val enumValueSwitch = "switch (enumValue)\n{\n${indent(getValueCaseItemValues())}\n}\nreturn null;"
        val valueSwitch = "switch (value)\n{\n${indent(toEnumCaseItemValues())}\n}\nreturn null;"
        val classContent = "public static ${model.type}? GetValue(this ${model.name} enumValue)\n{\n${indent(enumValueSwitch)}\n}\n\n" +
            "public static ${model.name}? To${model.name}(dynamic? value)\n{\n${indent(valueSwitch)}\n}"
        return "public enum ${model.name}\n{\n${indent(enumItems)}\n}\n\n" +
            "public static class ${model.name}Extensions\n{\n${indent(classContent)}\n}\n"
    }

    public fun renderItems(): String = model.values.joinToString(",\n", transform = ::runItemPreset)

    public fun toEnumCaseItemValues(): String =
        model.values.joinToString("\n") { "case ${valueText(it.value)}: return ${model.name}.${it.key};" }

    public fun getValueCaseItemValues(): String =
        model.values.joinToString("\n") { "case ${model.name}.${it.key}: return ${valueText(it.value)};" }

    public fun runItemPreset(item: ConstrainedEnumValueModel): String =
        runPreset({ it.item }) { EnumItemPresetArgs(model, inputModel, renderer, it, item) }
}

/** Enum values are rendered literals (C# enum value constraint); custom constraints may return other values. */
private fun valueText(value: Any?): String = jsToString(value)

internal val CSharpDefaultEnumPreset: CSharpEnumPreset = CSharpEnumPreset(
    self = { it.renderer.defaultSelf() },
    item = { it.item.key },
)
