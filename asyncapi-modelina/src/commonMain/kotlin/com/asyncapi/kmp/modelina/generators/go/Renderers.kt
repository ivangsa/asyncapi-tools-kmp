package com.asyncapi.kmp.modelina.generators.go

import com.asyncapi.kmp.modelina.jscompat.jsToString
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumValueModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectPropertyModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedReferenceModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedUnionModel
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import com.asyncapi.kmp.modelina.render.PresetArgs
import com.asyncapi.kmp.modelina.util.FormatHelpers

// Upstream: src/generators/go/renderers/{Struct,Enum,Union}Renderer.ts (renderers + default presets).

/** Renderer for Go's `struct` type. Upstream: `StructRenderer`. */
public class GoStructRenderer internal constructor(
    options: GoOptions,
    presets: List<GoStructPreset>,
    model: ConstrainedObjectModel,
    inputModel: InputMetaModel,
    dependencyManager: GoDependencyManager,
) : GoRenderer<GoStructRenderer, GoStructPreset, ConstrainedObjectModel>(options, presets, model, inputModel, dependencyManager) {
    public fun defaultSelf(): String {
        val content = listOf(renderFields(), runAdditionalContentPreset())
        val discriminator = if (model.options.parents.isNullOrEmpty()) "" else runDiscriminatorFuncPreset()
        val struct = "type ${model.name} struct {\n${indent(renderBlock(content, 2))}\n}"
        return if (discriminator.isEmpty()) struct else "$struct\n\n$discriminator\n"
    }

    /** Render all the fields by calling the field preset per property. */
    public fun renderFields(): String = renderBlock(model.properties.values.map(::runFieldPreset))

    public fun runFieldPreset(field: ConstrainedObjectPropertyModel): String =
        runPreset({ it.field }) { GoStructFieldPresetArgs(model, inputModel, renderer, it, field) }

    public fun runDiscriminatorFuncPreset(): String =
        runPreset({ it.discriminator }) { PresetArgs(model, inputModel, renderer, it) }
}

/** A reference to a discriminated union is an interface value; any other reference a pointer. */
private fun isDiscriminatedUnion(model: ConstrainedMetaModel): Boolean =
    model is ConstrainedUnionModel && model.options.discriminator != null

internal val GoDefaultStructPreset: GoStructPreset = GoStructPreset(
    self = { it.renderer.defaultSelf() },
    field = { args ->
        val property = args.field.property
        val fieldType = if (property is ConstrainedReferenceModel && !isDiscriminatedUnion(property.ref)) "*${property.type}" else property.type
        "${args.field.propertyName} $fieldType"
    },
    discriminator = { args ->
        val model = args.model
        model.options.parents.orEmpty().mapNotNull { parent ->
            val discriminator = parent.options.discriminator ?: return@mapNotNull null
            "func (r ${model.name}) Is${FormatHelpers.toPascalCase(parent.name)}${FormatHelpers.toPascalCase(discriminator.discriminator)}() {}"
        }.joinToString("\n\n")
    },
)

/** Discriminated union whose members are all objects (or references to objects): rendered as an interface. */
private fun unionIncludesDiscriminator(model: ConstrainedUnionModel): Boolean =
    model.options.discriminator != null &&
        model.union.all { it is ConstrainedObjectModel || (it is ConstrainedReferenceModel && it.ref is ConstrainedObjectModel) }

/** Renderer for Go unions: a struct embedding the members, or an interface when discriminated. Upstream: `UnionRenderer`. */
public class GoUnionRenderer internal constructor(
    options: GoOptions,
    presets: List<GoUnionPreset>,
    model: ConstrainedUnionModel,
    inputModel: InputMetaModel,
    dependencyManager: GoDependencyManager,
) : GoRenderer<GoUnionRenderer, GoUnionPreset, ConstrainedUnionModel>(options, presets, model, inputModel, dependencyManager) {
    public fun defaultSelf(): String {
        if (unionIncludesDiscriminator(model)) {
            val content = listOf(runDiscriminatorAccessorPreset())
            return "type ${model.name} interface {\n${indent(renderBlock(content, 2))}\n}"
        }
        val content = listOf(renderFields(), runAdditionalContentPreset())
        return "type ${model.name} struct {\n${indent(renderBlock(content, 2))}\n}"
    }

    /** One field per member; identical rendered fields once. */
    public fun renderFields(): String = renderBlock(model.union.map(::runFieldPreset).distinct())

    public fun runFieldPreset(field: ConstrainedMetaModel): String =
        runPreset({ it.field }) { GoUnionFieldPresetArgs(model, inputModel, renderer, it, field) }

    public fun runDiscriminatorAccessorPreset(): String =
        runPreset({ it.discriminator }) { PresetArgs(model, inputModel, renderer, it) }
}

internal val GoDefaultUnionPreset: GoUnionPreset = GoUnionPreset(
    self = { it.renderer.defaultSelf() },
    field = { args ->
        val options = args.renderer.options
        val fieldType = args.field.type
        when {
            fieldType == "interface{}" -> "${options.unionAnyModelName} $fieldType"
            "map" in fieldType -> "${options.unionDictModelName} $fieldType"
            "[]" in fieldType -> "${options.unionArrModelName} $fieldType"
            else -> fieldType
        }
    },
    discriminator = { args ->
        val model = args.model
        val discriminator = model.options.discriminator?.discriminator
        if (discriminator.isNullOrEmpty()) "" else "Is${FormatHelpers.toPascalCase(model.name)}${FormatHelpers.toPascalCase(discriminator)}()"
    },
)

/**
 * Renderer for Go enums: a `uint` type with `iota` constants and value lookup tables, for every kind of enum value.
 * Upstream: `EnumRenderer`.
 */
public class GoEnumRenderer internal constructor(
    options: GoOptions,
    presets: List<GoEnumPreset>,
    model: ConstrainedEnumModel,
    inputModel: InputMetaModel,
    dependencyManager: GoDependencyManager,
) : GoRenderer<GoEnumRenderer, GoEnumPreset, ConstrainedEnumModel>(options, presets, model, inputModel, dependencyManager) {
    public fun defaultSelf(): String {
        val enumValues = renderItems()
        val valuesToEnumMap = model.values.map { "${model.name}Values[${it.key}]: ${it.key}," }
        val additionalContent = runAdditionalContentPreset()
        // values are rendered text or JSON numbers (Go enum value constraint)
        val values = model.values.joinToString(",") { it.value?.let(::jsToString) ?: "" }
        val name = model.name
        return listOf(
            "type $name uint",
            "",
            "const (",
            indent(enumValues),
            ")",
            "",
            "// Value returns the value of the enum.",
            "func (op $name) Value() any {",
            "\tif op >= $name(len(${name}Values)) {",
            "\t\treturn nil",
            "\t}",
            "\treturn ${name}Values[op]",
            "}",
            "",
            "var ${name}Values = []any{$values}",
            "var ValuesTo$name = map[any]$name{",
            indent(renderBlock(valuesToEnumMap)),
            "}",
            additionalContent,
        ).joinToString("\n")
    }

    public fun renderItems(): String = renderBlock(model.values.mapIndexed { index, item -> runItemPreset(item, index) })

    public fun runItemPreset(item: ConstrainedEnumValueModel, index: Int): String =
        runPreset({ it.item }) { GoEnumItemPresetArgs(model, inputModel, renderer, it, item, index) }
}

internal val GoDefaultEnumPreset: GoEnumPreset = GoEnumPreset(
    self = { it.renderer.defaultSelf() },
    item = { if (it.index == 0) "${it.item.key} ${it.model.name} = iota" else it.item.key },
)
