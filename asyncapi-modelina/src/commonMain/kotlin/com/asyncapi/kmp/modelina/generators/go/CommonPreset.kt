@file:JvmName("GoPresets")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.go

import com.asyncapi.kmp.modelina.metamodel.ConstrainedDictionaryModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectPropertyModel
import com.asyncapi.kmp.modelina.metamodel.DictionarySerialization
import com.asyncapi.kmp.modelina.render.PresetHook
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName
import kotlin.jvm.JvmOverloads

// Upstream: src/generators/go/presets/CommonPreset.ts (`GO_COMMON_PRESET` + options -> factory, D21).

/** @property addJsonTag add `json` struct tags to fields and JSON (un)marshalling functions to enums */
public data class GoCommonPresetOptions @JvmOverloads constructor(
    val addJsonTag: Boolean = false,
)

private fun renderJsonTag(field: ConstrainedObjectPropertyModel): String {
    val property = field.property
    if (property is ConstrainedDictionaryModel && property.serializationType == DictionarySerialization.UNWRAP) {
        return "json:\"-,omitempty\""
    }
    if (field.required) {
        return "json:\"${field.unconstrainedPropertyName}\" binding:\"required\""
    }
    return "json:\"${field.unconstrainedPropertyName},omitempty\""
}

private fun renderMarshallingFunctions(model: ConstrainedEnumModel, renderer: GoEnumRenderer): String {
    renderer.dependencyManager.addDependency("encoding/json")
    val name = model.name
    return """

func (op *$name) UnmarshalJSON(raw []byte) error {
  var v any
  if err := json.Unmarshal(raw, &v); err != nil {
  return err
  }
  *op = ValuesTo$name[v]
  return nil
}

func (op $name) MarshalJSON() ([]byte, error) {
  return json.Marshal(op.Value())
}""".removePrefix("\n")
}

/**
 * Preset which adds struct tags to fields (`json:"name,omitempty"`, `binding:"required"`, empty tag without
 * [GoCommonPresetOptions.addJsonTag]), JSON tags to union fields and JSON (un)marshalling functions to enums.
 */
@JvmOverloads
public fun goCommonPreset(options: GoCommonPresetOptions = GoCommonPresetOptions()): GoPreset = GoPreset(
    struct = GoStructPreset(
        field = PresetHook { args ->
            val blocks = if (options.addJsonTag) listOf(renderJsonTag(args.field)) else emptyList()
            "${args.content} `${blocks.joinToString(" ")}`"
        },
    ),
    enum = GoEnumPreset(
        additionalContent = PresetHook { args ->
            val blocks = if (options.addJsonTag) listOf(renderMarshallingFunctions(args.model, args.renderer)) else emptyList()
            "${args.content}\n ${blocks.joinToString("\n")}"
        },
    ),
    union = GoUnionPreset(
        field = PresetHook { args -> "${args.content} `json:\"-,omitempty\"`" },
    ),
)
