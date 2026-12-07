@file:JvmName("KotlinPresets")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.kotlin

import com.asyncapi.kmp.modelina.jscompat.jsToString
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.render.PresetHook
import com.asyncapi.kmp.modelina.util.FormatHelpers
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

// Upstream: src/generators/kotlin/presets/DescriptionPreset.ts (`KOTLIN_DESCRIPTION_PRESET` -> factory).

/** Whether a JSON `description` is rendered (upstream: JS truthiness: not null/false/0/""). */
private fun hasDescription(description: Any?): Boolean = when (description) {
    null, false, "" -> false
    is Number -> description.toDouble().let { it != 0.0 && !it.isNaN() }
    else -> true
}

/**
 * KDoc with the model description, `@property` lines (objects) and examples. Models without a JSON schema input
 * (e.g. Avro) have no description (Q81).
 */
private fun renderDescription(renderer: KotlinRenderer<*, *, *>, content: String, item: ConstrainedMetaModel): String {
    val input = item.originalInput as? Map<*, *>
    val description = input?.get("description")
    if (!hasDescription(description)) return content

    var comment = jsToString(description)
    if (item is ConstrainedObjectModel) {
        val properties = item.properties.values.joinToString("\n") { model ->
            val property = "@property ${model.propertyName}"
            val propertyInput = model.property.originalInput as? Map<*, *>
            if (propertyInput != null && propertyInput.containsKey("description")) {
                "$property ${jsToString(propertyInput["description"])}"
            } else {
                property
            }
        }
        comment += "\n\n$properties"
    }

    val examples = input?.get("examples")
    if (examples is List<*>) {
        comment += "\n\nExamples: \n${FormatHelpers.renderJSONExamples(examples)}"
    }
    return "${renderer.renderComments(comment)}\n$content"
}

/** Preset which adds descriptions (object properties and examples included) as KDoc to classes and enums. */
public fun kotlinDescriptionPreset(): KotlinPreset = KotlinPreset(
    classPreset = KotlinClassPreset(self = PresetHook { renderDescription(it.renderer, it.content, it.model) }),
    enumPreset = KotlinEnumPreset(self = PresetHook { renderDescription(it.renderer, it.content, it.model) }),
)
