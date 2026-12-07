@file:JvmName("PhpPresets")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.php

import com.asyncapi.kmp.modelina.jscompat.jsToString
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.render.PresetHook
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

// Upstream: src/generators/php/presets/DescriptionPreset.ts (`PHP_DESCRIPTION_PRESET` -> factory).

/** Whether a JSON `description` is rendered (upstream: JS truthiness: not null/false/0/""). */
private fun hasDescription(description: Any?): Boolean = when (description) {
    null, false, "" -> false
    is Number -> description.toDouble().let { it != 0.0 && !it.isNaN() }
    else -> true
}

/**
 * The model `description` as a `/** ... */` doc comment before [content]. Models without a JSON schema input (e.g.
 * Avro) have no description (Q150).
 */
private fun renderDescription(content: String, model: ConstrainedMetaModel): String {
    // QUIRK Q150 (fixed): upstream reads `model.originalInput['description']` unguarded (TypeError without a JSON schema input)
    val description = (model.originalInput as? Map<*, *>)?.get("description")
    if (!hasDescription(description)) return content
    return "/**\n * ${jsToString(description)}\n */\n$content"
}

/** Preset which adds the description as a doc comment to classes and enums. */
public fun phpDescriptionPreset(): PhpPreset = PhpPreset(
    classPreset = PhpClassPreset(self = PresetHook { renderDescription(it.content, it.model) }),
    enumPreset = PhpEnumPreset(self = PresetHook { renderDescription(it.content, it.model) }),
)
