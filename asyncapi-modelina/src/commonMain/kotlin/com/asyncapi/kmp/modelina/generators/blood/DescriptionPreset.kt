@file:JvmName("BloodPresets")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.blood

import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectPropertyModel
import com.asyncapi.kmp.modelina.render.PresetHook
import com.asyncapi.kmp.modelina.util.FormatHelpers
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

/** The `description` and the `examples` of the first of [schemas] that has them, before [content]. */
private fun describe(schemas: List<RawSchema>, content: String, otherwise: String? = null, notes: List<String> = emptyList()): String {
    val description = schemas.firstNotNullOfOrNull { schema -> (schema["description"] as? String)?.trim()?.ifEmpty { null } } ?: otherwise
    val examples = schemas.firstNotNullOfOrNull { schema -> (schema["examples"] as? List<*>)?.ifEmpty { null } }
        ?.joinToString(", ", "Examples: ") { example ->
            // A string keeps its quotes, as in JSON.
            "`${if (example is String) jsonText(example) else FormatHelpers.renderJSONExamples(listOf(example))}`"
        }
    val text = (listOfNotNull(description, examples) + notes).joinToString("\n\n")
    return if (text.isEmpty()) content else "${docComment(text)}\n$content"
}

/** What the type of [field] does not say: the format of a text, and a default that the reader does not apply. */
private fun notesOf(field: ConstrainedObjectPropertyModel, schemas: List<RawSchema>): List<String> {
    val format = schemas.firstNotNullOfOrNull { it["format"] as? String }.takeIf { field.property.type == "str" }
    val default = schemas.firstOrNull { it["default"] != null }?.get("default").takeIf { !field.required }
    return listOfNotNull(
        format?.let { "Format: `$it`, not checked." },
        default?.let { "Default: `${jsonText(it)}`. A missing key stays missing." },
    )
}

/** Not those of `allOf`: they describe the base, not this type. */
private fun ownSchema(model: ConstrainedMetaModel): List<RawSchema> = listOfNotNull(model.originalInput as? Map<*, *>)

private val description: BloodPreset = BloodPreset(
    structPreset = BloodStructPreset(
        self = PresetHook { describe(ownSchema(it.model), it.content) },
        field = PresetHook { args ->
            if (args.field === args.model.additionalProperties()) describe(emptyList(), args.content, "The keys that the schema does not name.")
            else args.model.schemasOf(args.field).let { describe(it, args.content, notes = notesOf(args.field, it)) }
        },
    ),
    enumPreset = BloodEnumPreset(self = PresetHook { describe(ownSchema(it.model), it.content) }),
    tuplePreset = BloodTuplePreset(
        self = PresetHook { describe(ownSchema(it.model), it.content, "A JSON array with one type for each position.") },
    ),
    unionPreset = BloodUnionPreset(self = PresetHook { describe(ownSchema(it.model), it.content) }),
)

/** Descriptions and examples as `///` comments. [BloodOptions.description] applies it by default. */
public fun bloodDescriptionPreset(): BloodPreset = description
