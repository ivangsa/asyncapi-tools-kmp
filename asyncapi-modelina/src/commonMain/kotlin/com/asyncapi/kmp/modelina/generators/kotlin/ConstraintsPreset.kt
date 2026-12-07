@file:JvmName("KotlinPresets")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.kotlin

import com.asyncapi.kmp.modelina.jscompat.jsToString
import com.asyncapi.kmp.modelina.metamodel.ConstrainedArrayModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedFloatModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedIntegerModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedStringModel
import com.asyncapi.kmp.modelina.render.PresetHook
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName
import kotlin.jvm.JvmOverloads

// Upstream: src/generators/kotlin/presets/ConstraintsPreset.ts (`KOTLIN_CONSTRAINTS_PRESET` + options -> factory, D21).

/** @property useJakarta import `jakarta.validation.constraints.*` instead of `javax.validation.constraints.*` */
public data class KotlinConstraintsPresetOptions @JvmOverloads constructor(
    val useJakarta: Boolean = false,
)

/** Preset which adds Bean Validation annotations (`@get:NotNull`, `@get:Size`, ...) to class properties. */
@JvmOverloads
public fun kotlinConstraintsPreset(
    options: KotlinConstraintsPresetOptions = KotlinConstraintsPresetOptions(),
): KotlinPreset = KotlinPreset(
    classPreset = KotlinClassPreset(
        self = PresetHook { args ->
            val importFrom = if (options.useJakarta) "jakarta" else "javax"
            args.renderer.dependencyManager.addDependency("$importFrom.validation.constraints.*")
            args.content
        },
        property = PresetHook { args ->
            val annotations = mutableListOf<String>()
            if (args.property.required) {
                annotations.add(args.renderer.renderAnnotation("NotNull", null, KotlinAnnotationTarget.GET))
            }
            annotations.addAll(typeSpecificAnnotations(args.property.property, args.renderer))
            args.renderer.renderBlock(annotations + args.content)
        },
    ),
)

/** The schema keywords of [model] (no constraints for models without a JSON schema input, e.g. Avro: Q81). */
private fun schemaOf(model: ConstrainedMetaModel): Map<*, *> = model.originalInput as? Map<*, *> ?: emptyMap<String, Any?>()

/** `{name: schema[keyword], ...}` for the keywords present in [schema] (named annotation arguments). */
private fun presentArguments(schema: Map<*, *>, vararg arguments: Pair<String, String>): Map<String, Any?> =
    arguments.filter { schema.containsKey(it.second) }.associate { (name, keyword) -> name to schema[keyword] }

private fun typeSpecificAnnotations(property: ConstrainedMetaModel, renderer: KotlinClassRenderer): List<String> =
    when (property) {
        is ConstrainedStringModel -> stringAnnotations(schemaOf(property), renderer)
        is ConstrainedFloatModel, is ConstrainedIntegerModel -> numericAnnotations(schemaOf(property), renderer)
        is ConstrainedArrayModel -> sizeAnnotations(schemaOf(property), renderer, "minItems", "maxItems")
        else -> emptyList()
    }

private fun stringAnnotations(schema: Map<*, *>, renderer: KotlinClassRenderer): List<String> {
    val annotations = mutableListOf<String>()
    if (schema.containsKey("pattern")) {
        val regexp = "\"${jsToString(schema["pattern"])}\""
        annotations.add(renderer.renderAnnotation("Pattern", mapOf("regexp" to regexp), KotlinAnnotationTarget.GET))
    }
    return annotations + sizeAnnotations(schema, renderer, "minLength", "maxLength")
}

private fun sizeAnnotations(schema: Map<*, *>, renderer: KotlinClassRenderer, minKeyword: String, maxKeyword: String): List<String> {
    val arguments = presentArguments(schema, "min" to minKeyword, "max" to maxKeyword)
    return if (arguments.isEmpty()) emptyList() else listOf(renderer.renderAnnotation("Size", arguments, KotlinAnnotationTarget.GET))
}

/** [value] + [delta] keeping the JSON number kind (integers stay integers). */
private fun shift(value: Number, delta: Int): Number = if (value is Double || value is Float) value.toDouble() + delta else value.toLong() + delta

private fun numericAnnotations(schema: Map<*, *>, renderer: KotlinClassRenderer): List<String> {
    val annotations = mutableListOf<String>()
    if (schema.containsKey("minimum")) {
        annotations.add(renderer.renderAnnotation("Min", schema["minimum"], KotlinAnnotationTarget.GET))
    }
    // QUIRK Q80 (fixed): only numeric (draft-6+) exclusive bounds; upstream adds 1 to draft-4/OpenAPI booleans too
    (schema["exclusiveMinimum"] as? Number)?.let {
        annotations.add(renderer.renderAnnotation("Min", shift(it, 1), KotlinAnnotationTarget.GET))
    }
    if (schema.containsKey("maximum")) {
        annotations.add(renderer.renderAnnotation("Max", schema["maximum"], KotlinAnnotationTarget.GET))
    }
    (schema["exclusiveMaximum"] as? Number)?.let {
        annotations.add(renderer.renderAnnotation("Max", shift(it, -1), KotlinAnnotationTarget.GET))
    }
    return annotations
}
