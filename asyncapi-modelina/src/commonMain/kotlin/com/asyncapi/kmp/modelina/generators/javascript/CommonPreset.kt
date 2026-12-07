@file:JvmName("JavaScriptPresets")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.javascript

import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedReferenceModel
import com.asyncapi.kmp.modelina.render.PresetHook
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName
import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic

// Upstream: src/generators/javascript/presets/CommonPreset.ts (`JS_COMMON_PRESET` + options -> factory, D21).

/**
 * @property marshalling add `marshal()` and `unmarshal(json)` to classes
 * @property example add a static `example()` factory to classes
 */
public data class JsCommonPresetOptions @JvmOverloads constructor(
    val marshalling: Boolean = false,
    val example: Boolean = false,
) {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: JsCommonPresetOptions) {
        public fun marshalling(marshalling: Boolean): Builder = apply { built = built.copy(marshalling = marshalling) }
        public fun example(example: Boolean): Builder = apply { built = built.copy(example = example) }
        public fun build(): JsCommonPresetOptions = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(JsCommonPresetOptions())
    }
}

/** Preset which adds `marshal`, `unmarshal`, `example` functions to class. */
@JvmOverloads
public fun javaScriptCommonPreset(options: JsCommonPresetOptions = JsCommonPresetOptions()): JavaScriptPreset = JavaScriptPreset(
    classPreset = JsClassPreset(
        additionalContent = PresetHook { args ->
            val blocks = mutableListOf(args.content)
            if (options.marshalling) {
                blocks.add(renderMarshal(args.renderer, args.model))
                blocks.add(renderUnmarshal(args.renderer, args.model))
            }
            if (options.example) {
                blocks.add(renderExampleFunction(args.model))
            }
            args.renderer.renderBlock(blocks, 2)
        },
    ),
)

private fun realizePropertyFactory(prop: String): String =
    "\${typeof $prop === 'number' || typeof $prop === 'boolean' ? $prop : JSON.stringify($prop)}"

private fun renderMarshalProperty(modelInstanceVariable: String, model: ConstrainedMetaModel): String =
    //Referenced enums only need standard marshalling, so lets filter those away
    if (model is ConstrainedReferenceModel && model.ref !is ConstrainedEnumModel) {
        "\${$modelInstanceVariable.marshal()}"
    } else {
        realizePropertyFactory(modelInstanceVariable)
    }

private fun renderMarshalProperties(model: ConstrainedObjectModel): String =
    model.properties.entries.joinToString("\n") { (prop, propModel) ->
        val modelInstanceVariable = "this.$prop"
        val propMarshalCode = renderMarshalProperty(modelInstanceVariable, propModel.property)
        val marshalCode = "json += `\"${propModel.unconstrainedPropertyName}\": $propMarshalCode,`;"
        "if($modelInstanceVariable !== undefined) {\n  $marshalCode \n}"
    }

/** Render `marshal` function based on model. */
private fun renderMarshal(renderer: JsClassRenderer, model: ConstrainedObjectModel): String =
    "marshal(){\n" +
        "  let json = '{'\n" +
        "${renderer.indent(renderMarshalProperties(model))}\n" +
        "\n" +
        "  //Remove potential last comma \n" +
        "  return `\${json.charAt(json.length-1) === ',' ? json.slice(0, json.length-1) : json}}`;\n" +
        "}"

// QUIRK Q141 (kept): upstream splits "normal" and "unwrap" dictionary properties with `instanceof
// ConstrainedDictionaryModel` on the property wrapper, which never matches: every property is unmarshalled as a
// normal (nested) key, matching `marshal`, and the unwrap section is always empty.
private fun renderUnmarshalProperties(model: ConstrainedObjectModel): String {
    val unmarshalNormalProperties = model.properties.entries.map { (prop, propModel) ->
        val modelInstanceVariable = "obj[\"${propModel.unconstrainedPropertyName}\"]"
        // upstream `${type}.unmarshal(value)` branch for referenced enums dropped: JS splits only objects, so
        // references never point to enums
        "if ($modelInstanceVariable !== undefined) {\n  instance.$prop = $modelInstanceVariable;\n}"
    }
    return "\n${unmarshalNormalProperties.joinToString("\n")}\n\n"
}

/** The (always empty, Q141) loop over the remaining JSON keys. */
private fun renderUnmarshalUnwrapProperties(model: ConstrainedObjectModel, renderer: JsClassRenderer): String {
    val propertyNames = model.properties.values.joinToString(",") { "\"${it.unconstrainedPropertyName}\"" }
    return "\n//Not part of core properties\n\n" +
        "//Only go over remaining. properties \n" +
        "for (const [key, value] of Object.entries(obj).filter((([key,]) => {return ![$propertyNames].includes(key);}))) {\n" +
        "${renderer.indent("", 2)}\n" +
        "}"
}

/** Render `unmarshal` function based on model. */
private fun renderUnmarshal(renderer: JsClassRenderer, model: ConstrainedObjectModel): String =
    "unmarshal(json){\n" +
        "  const obj = typeof json === \"object\" ? json : JSON.parse(json);\n" +
        "  const instance = new ${model.name}({});\n" +
        "\n" +
        "${renderer.indent(renderUnmarshalProperties(model))}\n" +
        "\n" +
        "${renderer.indent(renderUnmarshalUnwrapProperties(model, renderer))}\n" +
        "\n" +
        "  return instance;\n" +
        "}"
