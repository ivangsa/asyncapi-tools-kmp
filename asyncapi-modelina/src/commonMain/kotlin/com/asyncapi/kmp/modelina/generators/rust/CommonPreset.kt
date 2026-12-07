@file:JvmName("RustPresets")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.rust

import com.asyncapi.kmp.modelina.jscompat.jsToString
import com.asyncapi.kmp.modelina.jscompat.jsonValueEquals
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumValueModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedReferenceModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedUnionModel
import com.asyncapi.kmp.modelina.render.PresetHook
import com.asyncapi.kmp.modelina.util.ModelLogger
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName
import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic

// Upstream: src/generators/rust/presets/CommonPreset.ts (`RUST_COMMON_PRESET` + options -> factory, D21).

/**
 * Options of [rustCommonPreset]. Upstream option `deriveDefault` is never read: dropped.
 *
 * @property implementDefault add `impl Default` to enums (the schema `default` value, else the first value)
 * @property implementNew add a `new` constructor to structs and tuples
 */
public data class RustCommonPresetOptions @JvmOverloads constructor(
    val implementDefault: Boolean = true,
    val implementNew: Boolean = true,
) {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: RustCommonPresetOptions) {
        public fun implementDefault(implementDefault: Boolean): Builder =
            apply { built = built.copy(implementDefault = implementDefault) }
        public fun implementNew(implementNew: Boolean): Builder =
            apply { built = built.copy(implementNew = implementNew) }
        public fun build(): RustCommonPresetOptions = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(RustCommonPresetOptions())
    }
}

/** Get default first member of enum. */
private fun getEnumDefaultOrFirst(model: ConstrainedEnumModel, logger: ModelLogger): ConstrainedEnumValueModel {
    // QUIRK Q110 (fixed): upstream reads `originalInput.enum[idx]` unguarded (TypeError for enums without an `enum`
    // keyword, e.g. a discriminator `const`, or without `originalInput`) and ignores falsy defaults (0, false, "").
    val originalInput = model.originalInput as? Map<*, *>
    val originalValues = originalInput?.get("enum") as? List<*>
    val maybeDefault = if (originalInput == null || originalValues == null || !originalInput.containsKey("default")) {
        null
    } else {
        val default = originalInput["default"]
        model.values.withIndex().firstOrNull { (index, _) ->
            index < originalValues.size && jsonValueEquals(default, originalValues[index])
        }?.value
    }
    if (maybeDefault == null) {
        logger.warn(
            "Schema does not provide default value for field ${jsToString(model.originalInput)} - this is incompatible with RustGenerator's #[derive Default] implementation. Please re-run with { deriveDefault: false } option",
        )
        return model.values[0]
    }
    return maybeDefault
}

/** Render `impl Default` for enum model. */
private fun renderImplementDefault(renderer: RustEnumRenderer, model: ConstrainedEnumModel): String {
    val defaultValue = getEnumDefaultOrFirst(model, renderer.options.logger).key
    return "impl Default for ${model.name} {\n    fn default() -> ${model.name} {\n        ${model.name}::$defaultValue\n    }\n}"
}

/** Render `new` constructor function in struct impl. */
private fun renderImplementNew(renderer: RustStructRenderer, model: ConstrainedObjectModel): String {
    val args = mutableListOf<String>()
    val fields = mutableListOf<String>()
    for (v in model.properties.values) {
        val name = v.propertyName
        val property = v.property
        val fieldType = cratePrefix(property) + property.type
        if (v.required) {
            args.add("$name: $fieldType")
            fields.add(if (property is ConstrainedReferenceModel) "$name: Box::new($name)," else "$name,")
        } else if (property is ConstrainedReferenceModel || property is ConstrainedUnionModel) {
            // use map to box reference if field is optional
            args.add("$name: Option<crate::${property.type}>")
            fields.add("$name: $name.map(Box::new),")
        } else {
            args.add("$name: Option<$fieldType>")
            fields.add("$name,")
        }
    }
    val fieldsBlock = renderer.renderBlock(fields)
    return "pub fn new(${args.joinToString(", ")}) -> ${model.name} {\n    ${model.name} {\n${renderer.indent(fieldsBlock, 8)}\n    }\n}"
}

/** Preset which adds `impl Default` to enums and `new` constructors to structs and tuples. Upstream: `RUST_COMMON_PRESET`. */
@JvmOverloads
public fun rustCommonPreset(options: RustCommonPresetOptions = RustCommonPresetOptions()): RustPreset = RustPreset(
    enumPreset = RustEnumPreset(
        additionalContent = PresetHook { args ->
            val blocks = mutableListOf(args.content)
            if (options.implementDefault) {
                blocks.add(renderImplementDefault(args.renderer, args.model))
            }
            args.renderer.renderBlock(blocks, 2)
        },
    ),
    structPreset = RustStructPreset(
        additionalContent = PresetHook { args ->
            val renderer = args.renderer
            val fnBlocks = if (options.implementNew) listOf(renderImplementNew(renderer, args.model)) else emptyList()
            val fnBlock = renderer.renderBlock(fnBlocks)
            val contentBlock = "\nimpl ${args.model.name} {\n${renderer.indent(fnBlock, 4)}\n}\n"
            renderer.renderBlock(listOf(args.content, contentBlock))
        },
    ),
    tuplePreset = RustTuplePreset(
        additionalContent = PresetHook { args ->
            if (!options.implementNew) return@PresetHook args.content
            val model = args.model
            // QUIRK Q112 (fixed): `crate::` prefix for references, like the tuple fields.
            val newArgs = model.tuple.mapIndexed { index, v -> "value_$index: ${cratePrefix(v.value)}${v.value.type}" }
            val fields = model.tuple.indices.map { "value_$it" }
            val implementNew = "\nimpl ${model.name} {\n    pub fn new(${newArgs.joinToString(", ")}) -> ${model.name} {\n" +
                "        ${model.name}(${fields.joinToString(", ")})\n    }\n}\n"
            args.renderer.renderBlock(listOf(args.content, implementNew))
        },
    ),
)
