@file:JvmName("ScalaPresets")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.scala

import com.asyncapi.kmp.modelina.jscompat.jsToString
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.render.PresetHook
import com.asyncapi.kmp.modelina.util.FormatHelpers
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

// Upstream: src/generators/scala/presets/DescriptionPreset.ts (`SCALA_DESCRIPTION_PRESET` -> factory).

/** Whether a JSON `description` is rendered (upstream: JS truthiness: not null/false/0/""). */
private fun hasDescription(description: Any?): Boolean = when (description) {
    null, false, "" -> false
    is Number -> description.toDouble().let { it != 0.0 && !it.isNaN() }
    else -> true
}

/**
 * Scaladoc with the model description, `@property` lines (objects) and examples. Models without a JSON schema input
 * (e.g. Avro) have no description (Q120).
 */
private fun renderDescription(renderer: ScalaRenderer<*, *, *>, content: String, item: ConstrainedMetaModel): String {
    // QUIRK Q120 (fixed): upstream reads `originalInput` unguarded (TypeError without a JSON schema input)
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

/** Preset which adds descriptions (object properties and examples included) as Scaladoc to classes and enums. */
public fun scalaDescriptionPreset(): ScalaPreset = ScalaPreset(
    classPreset = ScalaClassPreset(self = PresetHook { renderDescription(it.renderer, it.content, it.model) }),
    enumPreset = ScalaEnumPreset(self = PresetHook { renderDescription(it.renderer, it.content, it.model) }),
)
