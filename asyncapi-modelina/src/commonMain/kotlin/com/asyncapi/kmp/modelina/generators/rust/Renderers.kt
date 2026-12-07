package com.asyncapi.kmp.modelina.generators.rust

import com.asyncapi.kmp.modelina.constrain.ModelNameContext
import com.asyncapi.kmp.modelina.jscompat.jsToString
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumValueModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectPropertyModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedReferenceModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedTupleModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedTupleValueModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedUnionModel
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import com.asyncapi.kmp.modelina.render.PresetArgs
import com.asyncapi.kmp.modelina.util.FormatHelpers

// Upstream: src/generators/rust/renderers/{Struct,Enum,Tuple,Union,Package}Renderer.ts (renderers + default presets).

/** Renderer for Rust's `struct` type. Upstream: `StructRenderer`. */
public class RustStructRenderer internal constructor(
    options: RustOptions,
    presets: List<RustStructPreset>,
    model: ConstrainedObjectModel,
    inputModel: InputMetaModel,
    dependencyManager: RustDependencyManager,
) : RustRenderer<RustStructRenderer, RustStructPreset, ConstrainedObjectModel>(options, presets, model, inputModel, dependencyManager) {
    public fun defaultSelf(): String {
        val content = listOf(renderFields())
        val structMacro = runStructMacroPreset()
        val doc = renderComments("${model.name} represents a ${model.name} model.")
        val additionalContent = runAdditionalContentPreset()
        return "$doc\n$structMacro\npub struct ${model.name} {\n${indent(renderBlock(content))}\n}\n$additionalContent"
    }

    /** Each field's macro and declaration. */
    public fun renderFields(): String =
        renderBlock(model.properties.values.flatMap { listOf(runFieldMacroPreset(it), runFieldPreset(it)) })

    public fun runStructMacroPreset(): String = runPreset({ it.structMacro }) { PresetArgs(model, inputModel, renderer, it) }

    public fun runFieldMacroPreset(field: ConstrainedObjectPropertyModel): String =
        runPreset({ it.fieldMacro }) { RustStructFieldPresetArgs(model, inputModel, renderer, it, field) }

    public fun runFieldPreset(field: ConstrainedObjectPropertyModel): String =
        runPreset({ it.field }) { RustStructFieldPresetArgs(model, inputModel, renderer, it, field) }
}

internal val RustDefaultStructPreset: RustStructPreset = RustStructPreset(
    self = { it.renderer.defaultSelf() },
    structMacro = { it.renderer.renderMacro(it.model) },
    fieldMacro = { args ->
        val field = args.field
        val serdeArgs = mutableListOf("rename=\"${field.unconstrainedPropertyName}\"")
        if (!field.required) {
            serdeArgs.add("skip_serializing_if = \"Option::is_none\"")
        }
        "#[serde(${serdeArgs.joinToString(", ")})]"
    },
    field = { args ->
        val field = args.field
        var fieldType = field.property.type
        if (field.property is ConstrainedReferenceModel) {
            fieldType = "Box<crate::$fieldType>"
        }
        if (!field.required) {
            fieldType = "Option<$fieldType>"
        }
        "pub ${field.propertyName}: $fieldType,"
    },
)

/** Renderer for Rust's `enum` type. Upstream: `EnumRenderer`. */
public class RustEnumRenderer internal constructor(
    options: RustOptions,
    presets: List<RustEnumPreset>,
    model: ConstrainedEnumModel,
    inputModel: InputMetaModel,
    dependencyManager: RustDependencyManager,
) : RustRenderer<RustEnumRenderer, RustEnumPreset, ConstrainedEnumModel>(options, presets, model, inputModel, dependencyManager) {
    public fun defaultSelf(): String {
        val doc = renderComments("${model.name} represents a ${model.name} model.")
        val structMacro = runStructMacroPreset()
        val items = renderItems()
        val additionalContent = runAdditionalContentPreset()
        return "$doc\n$structMacro\npub enum ${model.name} {\n${indent(items)}\n}\n$additionalContent"
    }

    /** Each item's macro and declaration. */
    public fun renderItems(): String = renderBlock(
        model.values.withIndex().flatMap { (index, value) ->
            listOf(runItemMacroPreset(value, index), "${runItemPreset(value, index)},")
        },
    )

    public fun runItemPreset(item: ConstrainedEnumValueModel, itemIndex: Int): String =
        runPreset({ it.item }) { RustEnumItemPresetArgs(model, inputModel, renderer, it, item, itemIndex) }

    public fun runItemMacroPreset(item: ConstrainedEnumValueModel, itemIndex: Int): String =
        runPreset({ it.itemMacro }) { RustEnumItemPresetArgs(model, inputModel, renderer, it, item, itemIndex) }

    public fun runStructMacroPreset(): String = runPreset({ it.structMacro }) { PresetArgs(model, inputModel, renderer, it) }

    /** The Rust type of a JSON enum value (upstream: by `typeof`; `null`, objects and arrays are `object`). */
    public fun renderEnumValueType(value: Any?): String = when (value) {
        is Boolean -> "bool"
        is Number -> "f64"
        null, is Map<*, *>, is List<*> -> ENUM_OBJECT_VALUE_TYPE
        else -> "String"
    }
}

private const val ENUM_OBJECT_VALUE_TYPE = "HashMap<String, serde_json::Value>"

/** `typeof value === 'object'` (`null` included). */
private fun isJsObject(value: Any?): Boolean = value == null || value is Map<*, *> || value is List<*>

internal val RustDefaultEnumPreset: RustEnumPreset = RustEnumPreset(
    self = { it.renderer.defaultSelf() },
    item = { args ->
        val typeOfEnumValue = args.renderer.renderEnumValueType(args.item.value)
        if (typeOfEnumValue == ENUM_OBJECT_VALUE_TYPE) "${args.item.key}($typeOfEnumValue)" else args.item.key
    },
    itemMacro = { args ->
        val value = args.item.value
        val serdeArg = if (isJsObject(value)) "flatten" else "rename=\"${jsToString(value)}\""
        "#[serde($serdeArg)]"
    },
    structMacro = { it.renderer.renderMacro(it.model) },
)

/** Renderer for Rust's tuple `struct` type. Upstream: `TupleRenderer`. */
public class RustTupleRenderer internal constructor(
    options: RustOptions,
    presets: List<RustTuplePreset>,
    model: ConstrainedTupleModel,
    inputModel: InputMetaModel,
    dependencyManager: RustDependencyManager,
) : RustRenderer<RustTupleRenderer, RustTuplePreset, ConstrainedTupleModel>(options, presets, model, inputModel, dependencyManager) {
    public fun defaultSelf(): String {
        val doc = renderComments("${model.name} represents a ${model.name} model.")
        val structMacro = runStructMacroPreset()
        val additionalContent = runAdditionalContentPreset()
        val fields = renderFields()
        return "$doc\n$structMacro\npub struct ${model.name}($fields);\n$additionalContent\n"
    }

    public fun renderFields(): String = model.tuple.joinToString(", ") { runFieldPreset(it) }

    public fun runStructMacroPreset(): String = runPreset({ it.structMacro }) { PresetArgs(model, inputModel, renderer, it) }

    public fun runFieldPreset(field: ConstrainedTupleValueModel): String =
        runPreset({ it.field }) { RustTupleFieldPresetArgs(model, inputModel, renderer, it, field) }
}

internal val RustDefaultTuplePreset: RustTuplePreset = RustTuplePreset(
    self = { it.renderer.defaultSelf() },
    structMacro = { it.renderer.renderMacro(it.model) },
    // QUIRK Q112 (fixed): upstream renders references without `crate::` (unresolved in the model's own module).
    field = { "${cratePrefix(it.field.value)}${it.field.value.type}" },
)

/** Renderer for Rust's union (`enum` of member types). Upstream: `UnionRenderer`. */
public class RustUnionRenderer internal constructor(
    options: RustOptions,
    presets: List<RustUnionPreset>,
    model: ConstrainedUnionModel,
    inputModel: InputMetaModel,
    dependencyManager: RustDependencyManager,
) : RustRenderer<RustUnionRenderer, RustUnionPreset, ConstrainedUnionModel>(options, presets, model, inputModel, dependencyManager) {
    public fun defaultSelf(): String {
        val doc = renderComments("${model.name} represents a union of types: ${model.union.joinToString(", ") { it.type }}")
        val structMacro = runStructMacroPreset()
        val variants = model.union.flatMap { listOf(runItemMacroPreset(it), "${runItemPreset(it)},") }
        val additionalContent = runAdditionalContentPreset()
        return "$doc\n$structMacro\npub enum ${model.name} {\n${indent(renderBlock(variants))}\n}\n$additionalContent\n"
    }

    public fun runStructMacroPreset(): String = runPreset({ it.structMacro }) { PresetArgs(model, inputModel, renderer, it) }

    public fun runItemMacroPreset(item: ConstrainedMetaModel): String =
        runPreset({ it.itemMacro }) { RustUnionItemPresetArgs(model, inputModel, renderer, it, item) }

    public fun runItemPreset(item: ConstrainedMetaModel): String =
        runPreset({ it.item }) { RustUnionItemPresetArgs(model, inputModel, renderer, it, item) }
}

internal val RustDefaultUnionPreset: RustUnionPreset = RustUnionPreset(
    self = { it.renderer.defaultSelf() },
    structMacro = { args ->
        val model = args.model
        val blocks = mutableListOf(args.renderer.renderMacro(model))
        val discriminator = model.options.discriminator
        if (discriminator != null) {
            // when discriminator is provided, polymorphic type is internally-tagged:
            // https://serde.rs/enum-representations.html#internally-tagged
            blocks.add("#[serde(tag = \"${discriminator.discriminator}\")]")
        } else {
            // otherwise if a discriminator field is not provided, use untagged representation
            // https://serde.rs/enum-representations.html#untagged
            // a warning is logged because this is a highly inefficient deserialization method
            args.renderer.options.logger.warn(
                "${model.name} is a polymorphic schema, but no discriminator field was found. RustGenerator will use serde's untagged data representation, which attempts to match against the first valid data representation. This is significantly slower than deserializing a tagged data representation. You should provide a discriminator field if possible. See serde tagged/untagged docs for more info: https://serde.rs/enum-representations.html#untagged",
            )
            blocks.add("#[serde(untagged)]")
        }
        args.renderer.renderBlock(blocks)
    },
    itemMacro = { "#[serde(rename=\"${it.item.name}\")]" },
    item = { args ->
        val item = args.item
        if (item is ConstrainedReferenceModel) "${item.name}(crate::${item.ref.type})" else "${item.name}(${item.type})"
    },
)

/**
 * Renderer for the crate support files; the model is a placeholder named after the file. Upstream: `PackageRenderer`.
 */
public class RustPackageRenderer internal constructor(
    options: RustOptions,
    presets: List<RustPackagePreset>,
    model: ConstrainedMetaModel,
    inputModel: InputMetaModel,
    dependencyManager: RustDependencyManager,
) : RustRenderer<RustPackageRenderer, RustPackagePreset, ConstrainedMetaModel>(options, presets, model, inputModel, dependencyManager) {
    public fun defaultSelf(): String = ""

    public fun runManifestPreset(packageOptions: RustPackageOptions): String =
        runPreset({ it.manifest }) { RustPackagePresetArgs(model, inputModel, renderer, it, packageOptions) }

    public fun runLibPreset(packageOptions: RustPackageOptions): String =
        runPreset({ it.lib }) { RustPackagePresetArgs(model, inputModel, renderer, it, packageOptions) }
}

internal val RustDefaultPackagePreset: RustPackagePreset = RustPackagePreset(
    self = { it.renderer.defaultSelf() },
    lib = { args ->
        val constrainModelName = rustModelNameConstraint()
        val imports = args.renderer.renderBlock(
            args.inputModel.models.values.map { metaModel ->
                val mod = FormatHelpers.snakeCase(constrainModelName(ModelNameContext(metaModel.name, args.renderer.options)))
                "\npub mod $mod;\npub use self::$mod::*;"
            },
        )
        "#[macro_use]\nextern crate serde;\nextern crate serde_json;\n$imports"
    },
    manifest = { args ->
        val packageOptions = args.packageOptions
        val authorsString = packageOptions.authors.joinToString(",") { "\"$it\"" }
        listOf(
            "[package]",
            "name = \"${packageOptions.packageName}\"",
            "version = \"${packageOptions.packageVersion}\"",
            "authors = [$authorsString]",
            "homepage = \"${packageOptions.homepage}\"",
            "repository = \"${packageOptions.repository}\"",
            "license = \"${packageOptions.license}\"",
            "description = \"${packageOptions.description}\"",
            "edition = \"${packageOptions.edition}\"",
            "",
            "[dependencies]",
            "serde = { version = \"1\", features = [\"derive\"] }",
            "serde_json = { version=\"1\", optional = true }",
            "",
            "[dev-dependencies]",
            "",
            "[features]",
            "default = [\"json\"]",
            "json = [\"dep:serde_json\"]",
        ).joinToString("\n")
    },
)
