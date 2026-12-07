@file:JvmName("JavaPresets")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.java

import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.render.PresetHook
import com.asyncapi.kmp.modelina.util.FormatHelpers
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

// Upstream: src/generators/java/presets/DescriptionPreset.ts (`JAVA_DESCRIPTION_PRESET` -> factory).

// QUIRK Q73 (fixed): upstream reads `item.originalInput['description']` unguarded (TypeError for models without
// `originalInput`, e.g. Avro); here such models have no description. Non-string descriptions are ignored.
private fun renderDescription(renderer: JavaRenderer<*, *, *>, content: String, item: ConstrainedMetaModel): String {
    val input = item.originalInput as? Map<*, *>
    var desc = (input?.get("description") as? String)?.takeIf { it.isNotEmpty() }
    val examples = input?.get("examples")
    if (examples is List<*>) {
        val exampleDesc = "Examples: ${FormatHelpers.renderJSONExamples(examples)}"
        desc = if (desc != null) "$desc\n$exampleDesc" else exampleDesc
    }
    return if (desc != null) "${renderer.renderComments(desc)}\n$content" else content
}

/** Preset which adds descriptions (and examples) as doc comments to classes, getters and enums. */
public fun javaDescriptionPreset(): JavaPreset = JavaPreset(
    classPreset = JavaClassPreset(
        self = PresetHook { renderDescription(it.renderer, it.content, it.model) },
        getter = PresetHook { args ->
            if (args.model.options.isExtended && isDiscriminatorOrDictionary(args.model, args.property)) {
                ""
            } else {
                renderDescription(args.renderer, args.content, args.property.property)
            }
        },
    ),
    enumPreset = JavaEnumPreset(
        self = PresetHook { renderDescription(it.renderer, it.content, it.model) },
    ),
)
