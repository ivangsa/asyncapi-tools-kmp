@file:JvmName("TypeScriptPresets")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.typescript

import com.asyncapi.kmp.modelina.jscompat.jsToString
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.render.PresetHook
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

// Upstream: src/generators/typescript/presets/DescriptionPreset.ts (`TS_DESCRIPTION_PRESET` -> factory).

/** Whether a JSON `examples` value is rendered (upstream: JS truthiness: not null/false/0/""). */
private fun hasExamples(examples: Any?): Boolean = when (examples) {
    null, false, "" -> false
    is Number -> examples.toDouble().let { it != 0.0 && !it.isNaN() }
    else -> true
}

/** `examples.join(', ')` for lists (null items empty), `${examples}` otherwise. */
private fun formatExamples(examples: Any?): String =
    if (examples is List<*>) examples.joinToString(", ") { if (it == null) "" else jsToString(it) } else jsToString(examples)

private fun renderDescription(renderer: TypeScriptRenderer<*, *, *>, content: String, item: ConstrainedMetaModel): String {
    val input = item.originalInput as? Map<*, *>
    // a non-string description is ignored (upstream: TypeError on `.trim`)
    val desc = (input?.get("description") as? String)?.trim()?.takeIf { it.isNotEmpty() }
    val examples = input?.get("examples")
    if (desc == null && !hasExamples(examples)) return content
    val renderedExamples = if (hasExamples(examples)) "@example ${formatExamples(examples)}" else ""
    val doc = renderer.renderComments("${desc ?: ""}\n$renderedExamples".trim())
    return "$doc\n$content"
}

/** Preset which adds descriptions (and examples) as doc comments to models and properties. */
public fun typeScriptDescriptionPreset(): TypeScriptPreset = TypeScriptPreset(
    classPreset = TsClassPreset(
        self = PresetHook { renderDescription(it.renderer, it.content, it.model) },
        getter = PresetHook { renderDescription(it.renderer, it.content, it.property.property) },
    ),
    interfacePreset = TsInterfacePreset(
        self = PresetHook { renderDescription(it.renderer, it.content, it.model) },
        property = PresetHook { renderDescription(it.renderer, it.content, it.property.property) },
    ),
    typePreset = TsTypePreset(self = PresetHook { renderDescription(it.renderer, it.content, it.model) }),
    enumPreset = TsEnumPreset(self = PresetHook { renderDescription(it.renderer, it.content, it.model) }),
)
