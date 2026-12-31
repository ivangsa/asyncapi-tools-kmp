package com.asyncapi.kmp.modelina.generators.blood

import com.asyncapi.kmp.modelina.jscompat.jsonStringify
import com.asyncapi.kmp.modelina.metamodel.ConstrainedDictionaryModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectPropertyModel
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import com.asyncapi.kmp.modelina.render.PresetArgs

/** How a struct field says that its key is not there. */
internal enum class FieldPresence(val default: String) {
    /** The key is always written. */
    REQUIRED(""),
    OPTION(" = .None"),

    /** Optional and nullable: a missing key, `null` and a value are three things. */
    PATCH(" = .Unchanged"),
}

internal fun presenceOf(property: ConstrainedObjectPropertyModel): FieldPresence = when {
    property.required -> FieldPresence.REQUIRED
    // `null` is a value of a property with no type (B4).
    property.property.options.isNullable || property.property.type == BLOOD_ANY -> FieldPresence.PATCH
    else -> FieldPresence.OPTION
}

internal fun fieldType(property: ConstrainedObjectPropertyModel): String = when (presenceOf(property)) {
    FieldPresence.REQUIRED -> valueType(property.property)
    FieldPresence.OPTION -> "Option<${property.property.type}>"
    FieldPresence.PATCH -> "std.FieldPatch<${property.property.type}>"
}

/** Renderer for objects: a struct with a derived `std.Json`, or with a hand-written one if it keeps other keys. */
public class BloodStructRenderer internal constructor(
    options: BloodOptions,
    presets: List<BloodStructPreset>,
    model: ConstrainedObjectModel,
    inputModel: InputMetaModel,
    dependencyManager: BloodDependencyManager,
) : BloodRenderer<BloodStructRenderer, BloodStructPreset, ConstrainedObjectModel>(options, presets, model, inputModel, dependencyManager) {
    private val additional = model.additionalProperties()
    private val named = model.namedProperties()

    public fun defaultSelf(): String {
        named.firstOrNull { it.unconstrainedPropertyName.isEmpty() }?.let {
            throw IllegalArgumentException("Blood: cannot generate ${model.name}: Blood has no JSON name for a property with an empty key")
        }
        val derive = renderDerive(runDerivePreset())
        val strict = if (options.denyUnknownFields && model.isClosed()) "@std.Json(deny_unknown_fields)" else ""
        val fields = model.properties.values.map { runFieldPreset(it) }
        val struct = if (fields.isEmpty()) "pub struct ${model.name} {}"
        else (listOf("pub struct ${model.name} {") + fields.flatMap { it.split('\n') }.indented() + "}").joinToString("\n")
        return renderParts(
            listOf(derive, strict, struct),
            if (additional == null) "" else renderNamedKeys(),
            if (additional == null) "" else renderJsonImpl(renderWriter(additional), renderReader(additional)),
            runAdditionalContentPreset(),
        )
    }

    public fun runDerivePreset(): String = runPreset({ it.derive }) { PresetArgs(model, inputModel, renderer, it) }

    public fun runFieldPreset(field: ConstrainedObjectPropertyModel): String =
        runPreset({ it.field }) { BloodFieldPresetArgs(model, inputModel, renderer, it, field) }

    /** `pub name: Type,`, with the JSON attribute if the derive needs one. */
    internal fun defaultField(field: ConstrainedObjectPropertyModel): String {
        if (field === additional) return "pub ${field.propertyName}: ${field.property.type},"
        val attribute = if (additional == null) attribute(field, omitEmpty = !field.required) else ""
        return "${attribute}pub ${field.propertyName}: ${fieldType(field)}${presenceOf(field).default},"
    }

    internal fun defaultDerive(): String = if (additional == null) "std.Json, Eq, Show" else "Eq, Show"

    private fun attribute(field: ConstrainedObjectPropertyModel, omitEmpty: Boolean): String {
        val key = field.unconstrainedPropertyName
        val parts = listOfNotNull(
            if (field.propertyName.removePrefix("r#") != key) "rename: ${bloodString(key)}" else null,
            if (omitEmpty) "omit_empty" else null,
        )
        return if (parts.isEmpty()) "" else "@std.Json(${parts.joinToString(", ")}) "
    }

    // An object that keeps the keys that its schema does not name

    private fun renderNamedKeys(): String {
        val fields = named.map { "${attribute(it, omitEmpty = false)}${it.propertyName}: ${fieldType(it)}," }
        return (
            listOf("/// The keys of `${model.name}` that the schema names.", "@derive(std.Json)", "priv struct ${namedKeysType(model.name)} {") +
                fields.indented() + "}"
            ).joinToString("\n")
    }

    private fun keyPattern(): String = named.joinToString(" | ") { bloodString(it.unconstrainedPropertyName) }

    private fun renderWriter(additional: ConstrainedObjectPropertyModel): List<String> {
        // With a required key first, there is always something before the next comma.
        val open = named.first().required
        val lines = mutableListOf<String>()
        if (!open) lines += listOf(put("{"), "let comma = \"\"")
        fun write(key: String, value: String): List<String> =
            if (open) listOf(put(",$key:"), "std.Json.to_json($value, $OUT)")
            else listOf("std.json.put($OUT, comma)", put("$key:"), "std.Json.to_json($value, $OUT)", "comma = \",\"")
        named.forEachIndexed { index, field ->
            val key = jsonStringify(field.unconstrainedPropertyName)
            val name = "x.${field.propertyName}"
            lines += when (presenceOf(field)) {
                FieldPresence.REQUIRED -> if (index == 0) listOf(put("{$key:"), "std.Json.to_json($name, $OUT)") else write(key, name)
                FieldPresence.OPTION -> listOf("if $name is .Some(v) {") + write(key, "v").indented() + "}"
                FieldPresence.PATCH -> listOf("if !$name.is_unchanged() {") + write(key, name).indented() + "}"
            }
        }
        val map = "x.${additional.propertyName}"
        lines += listOf("for key in $map.keys_view() {") + (
            listOf(
                "// The field has the value of these keys.",
                "match key {",
                "    ${keyPattern()} => continue,",
                "    _ => {}",
                "}",
                "if $map.get_view(key) is .Some(v) {",
            ) + (
                listOf(if (open) put(",") else "std.json.put($OUT, comma)", "std.json.put_str($OUT, key)", put(":"), "std.Json.to_json(v, $OUT)") +
                    listOfNotNull(if (open) null else "comma = \",\"")
                ).indented() + "}"
            ).indented() + "}"
        lines += put("}")
        return lines
    }

    private fun renderReader(additional: ConstrainedObjectPropertyModel): List<String> {
        val map = additional.propertyName
        val type = (additional.property as ConstrainedDictionaryModel).type
        val fields = named.map { "${it.propertyName}: move fields.${it.propertyName}" } +
            if (map == ADDITIONAL) ADDITIONAL else "$map: $ADDITIONAL"
        return listOf(
            "let start = std.json.skip_ws(bytes, at)",
            "let fields: ${namedKeysType(model.name)} = std.Json.from_json_at(bytes, mut at, depth)?",
            "let $ADDITIONAL: $type = Map.new()",
            "let object = std.json.Pull.new(bytes[start..at])",
            "object.enter_object()?",
            "while object.next_field_key()? is .Some(raw) {",
            "    match std.json.key_str(raw)? {",
            "        ${keyPattern()} => object.skip_value()?,",
            "        key => {",
            "            let value_at = start + object.offset()",
            "            object.skip_value()?",
            "            $ADDITIONAL.insert(key.clone(), std.Json.from_json_at(bytes, mut value_at, depth + 1)?)",
            "        }",
            "    }",
            "}",
        ) + renderBody(model.name, fields).split('\n')
    }

    private companion object {
        const val ADDITIONAL = "additional_properties"
    }
}

internal val BloodDefaultStructPreset: BloodStructPreset = BloodStructPreset(
    self = { it.renderer.defaultSelf() },
    derive = { it.renderer.defaultDerive() },
    field = { it.renderer.defaultField(it.field) },
)
