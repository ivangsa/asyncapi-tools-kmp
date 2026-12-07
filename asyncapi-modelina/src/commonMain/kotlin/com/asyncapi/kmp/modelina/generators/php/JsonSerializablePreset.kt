@file:JvmName("PhpPresets")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.php

import com.asyncapi.kmp.modelina.jscompat.jsToString
import com.asyncapi.kmp.modelina.metamodel.ConstrainedDictionaryModel
import com.asyncapi.kmp.modelina.metamodel.DictionarySerialization
import com.asyncapi.kmp.modelina.render.PresetHook
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

// Upstream: src/generators/php/presets/JsonSerializablePreset.ts (`PHP_JSON_SERIALIZABLE_PRESET` -> factory).

/** [content] with ` implements \JsonSerializable` appended to its declaration line (starting with [declaration]). */
private fun renderSelf(content: String, declaration: String): String {
    val lines = content.split("\n").toMutableList()
    // QUIRK Q151 (fixed): upstream appends to the first line, i.e. to a doc comment rendered by a preset that ran before
    val index = lines.indexOfFirst { it.startsWith(declaration) }.takeIf { it >= 0 } ?: 0
    lines[index] += " implements \\JsonSerializable"
    return lines.joinToString("\n")
}

/**
 * Preset which implements PHP's `JsonSerializable` interface, so models serialize with `json_encode()`: classes map
 * the original property names to their values (unwrapped dictionaries are spread), enums their cases to their values.
 */
public fun phpJsonSerializablePreset(): PhpPreset = PhpPreset(
    classPreset = PhpClassPreset(
        self = PresetHook { renderSelf(it.content, "final class ") },
        additionalContent = PresetHook { args ->
            val renderer = args.renderer
            val serializedProperties = args.model.properties.values.map { property ->
                val dictionary = property.property as? ConstrainedDictionaryModel
                if (dictionary?.serializationType == DictionarySerialization.UNWRAP) {
                    "...\$this->${property.propertyName},"
                } else {
                    // QUIRK Q152 (fixed): upstream does not escape the original name in the PHP string literal
                    val key = property.unconstrainedPropertyName.replace("\\", "\\\\").replace("'", "\\'")
                    "'$key' => \$this->${property.propertyName},"
                }
            }
            args.content + renderer.renderBlock(
                listOf(
                    "public function jsonSerialize(): array",
                    "{",
                    renderer.indent(
                        renderer.renderBlock(listOf("return [", renderer.indent(renderer.renderBlock(serializedProperties)), "];")),
                    ),
                    "}",
                ),
            )
        },
    ),
    enumPreset = PhpEnumPreset(
        self = PresetHook { renderSelf(it.content, "enum ") },
        additionalContent = PresetHook { args ->
            val renderer = args.renderer
            // values are rendered text or JSON numbers (PHP enum value constraint)
            val cases = args.model.values.map { "self::${it.key} => ${jsToString(it.value)}," }
            args.content + renderer.renderBlock(
                listOf(
                    "public function jsonSerialize(): mixed",
                    "{",
                    renderer.indent(renderer.renderBlock(listOf("return match(\$this) {", renderer.indent(renderer.renderBlock(cases)), "};"))),
                    "}",
                ),
            )
        },
    ),
)
