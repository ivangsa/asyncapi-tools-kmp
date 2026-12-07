@file:JvmName("GoPresets")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.go

import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.render.PresetHook
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

// Upstream: src/generators/go/presets/DescriptionPreset.ts (`GO_DESCRIPTION_PRESET` -> factory).

/**
 * The trimmed `description` of [item] as `//` comment lines before [content]. Models without a JSON schema input
 * (e.g. Avro) or with a non-string description have none (Q91).
 */
private fun renderDescription(renderer: GoRenderer<*, *, *>, content: String, item: ConstrainedMetaModel): String {
    // QUIRK Q91 (fixed): upstream reads `originalInput.description.trim()` unguarded (TypeError)
    val description = ((item.originalInput as? Map<*, *>)?.get("description") as? String)?.trim()
    if (description.isNullOrEmpty()) return content
    return "${renderer.renderComments(description)}\n$content"
}

/** Preset which adds descriptions as comments to structs, struct fields and enums. */
public fun goDescriptionPreset(): GoPreset = GoPreset(
    struct = GoStructPreset(
        self = PresetHook { renderDescription(it.renderer, it.content, it.model) },
        field = PresetHook { renderDescription(it.renderer, it.content, it.field.property) },
    ),
    enum = GoEnumPreset(self = PresetHook { renderDescription(it.renderer, it.content, it.model) }),
)
