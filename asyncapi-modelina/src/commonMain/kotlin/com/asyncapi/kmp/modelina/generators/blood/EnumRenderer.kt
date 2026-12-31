package com.asyncapi.kmp.modelina.generators.blood

import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumValueModel
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import com.asyncapi.kmp.modelina.render.PresetArgs
import com.asyncapi.kmp.modelina.util.FormatHelpers

/** `rename_all` styles, and what they make of a variant name. */
private val STYLES: List<Pair<String, (String) -> String>> = listOf(
    "lowercase" to { name -> name.lowercase() },
    "UPPERCASE" to { name -> name.uppercase() },
    "camelCase" to { name -> FormatHelpers.lowerFirst(name) },
    "snake_case" to { name -> FormatHelpers.snakeCase(name) },
    "SCREAMING_SNAKE_CASE" to { name -> FormatHelpers.snakeCase(name).uppercase() },
    "kebab-case" to { name -> FormatHelpers.snakeCase(name).replace('_', '-') },
)

/** `InProgress`: words of a capital and small letters, where every implementation of the styles agrees. */
private val PLAIN_VARIANT = Regex("([A-Z][a-z]+)+")

/** Renderer for enums: variants without data. Only an enum of strings can derive `std.Json`. */
public class BloodEnumRenderer internal constructor(
    options: BloodOptions,
    presets: List<BloodEnumPreset>,
    model: ConstrainedEnumModel,
    inputModel: InputMetaModel,
    dependencyManager: BloodDependencyManager,
) : BloodRenderer<BloodEnumRenderer, BloodEnumPreset, ConstrainedEnumModel>(options, presets, model, inputModel, dependencyManager) {
    private val texts = model.values.map { it.originalInput as? String }
    private val strings = texts.all { it != null }

    /** The derive has no way to write `""`. */
    private val derived = strings && "" !in texts

    private val style: String? = if (!derived || model.values.size < 2 || model.values.all { it.key == it.originalInput }) null else {
        STYLES.firstOrNull { (_, rename) -> model.values.all { PLAIN_VARIANT.matches(it.key) && rename(it.key) == it.originalInput } }?.first
    }

    public fun defaultSelf(): String = renderParts(
        listOf(
            renderDerive(runDerivePreset()),
            style?.let { "@std.Json(rename_all: ${bloodString(it)})" } ?: "",
            renderBody("pub enum ${model.name}", model.values.map { runItemPreset(it) }),
        ),
        if (derived) "" else renderJsonImpl(renderWriter(), renderReader()),
        runAdditionalContentPreset(),
    )

    public fun runDerivePreset(): String = runPreset({ it.derive }) { PresetArgs(model, inputModel, renderer, it) }

    public fun runItemPreset(item: ConstrainedEnumValueModel): String =
        runPreset({ it.item }) { BloodEnumItemPresetArgs(model, inputModel, renderer, it, item) }

    internal fun defaultDerive(): String = if (derived) "std.Json, Copy, Eq, Show" else "Copy, Eq, Show"

    internal fun defaultItem(item: ConstrainedEnumValueModel): String {
        val renamed = derived && style == null && item.key != item.originalInput
        return if (renamed) "@std.Json(rename: ${bloodString(item.originalInput as String)}) ${item.key}" else item.key
    }

    private fun renderWriter(): List<String> {
        val put = if (strings) "std.json.put_str" else "std.json.put"
        val arms = model.values.map { ".${it.key} => ${if (strings) bloodString(it.originalInput as String) else bloodString(jsonText(it.originalInput))}," }
        return listOf("$put($OUT, match x {") + arms.indented() + "})"
    }

    private fun renderReader(): List<String> {
        val start = "let start = std.json.skip_ws(bytes, at)"
        fun byLiteral(type: String, found: String, literal: (Any?) -> String) = listOf(start, "let value: $type = std.Json.from_json_at(bytes, mut at, depth)?", "match value {") +
            (model.values.map { "${literal(it.originalInput)} => .${it.key}," } + "_ => fail std.json.Bad { at: start, expected: ${bloodString(model.name)}, found: $found },").indented() + "}"
        return when {
            strings -> byLiteral("str", ".Str") { bloodString(it as String) }
            model.values.all { isI64(it.originalInput) } -> byLiteral("i64", ".Number") { jsonText(it) }
            else -> listOf(
                start,
                "let value: $BLOOD_ANY = std.Json.from_json_at(bytes, mut at, depth)?",
                "let text = std.json.encode(value)",
            ) + model.values.map { "if text == ${bloodString(jsonText(it.originalInput))} { return .${it.key} }" } + listOf(
                "at = start",
                "fail std.json.Bad { at: start, expected: ${bloodString(model.name)}, found: std.json.lex(bytes, mut at) }",
            )
        }
    }
}

internal val BloodDefaultEnumPreset: BloodEnumPreset = BloodEnumPreset(
    self = { it.renderer.defaultSelf() },
    derive = { it.renderer.defaultDerive() },
    item = { it.renderer.defaultItem(it.item) },
)
