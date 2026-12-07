@file:JvmName("JavaPresets")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.java

import com.asyncapi.kmp.modelina.jscompat.jsNumberToString
import com.asyncapi.kmp.modelina.metamodel.ConstrainedArrayModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedFloatModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedIntegerModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedReferenceModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedStringModel
import com.asyncapi.kmp.modelina.render.PresetHook
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName
import kotlin.jvm.JvmOverloads

// Upstream: src/generators/java/presets/ConstraintsPreset.ts (`JAVA_CONSTRAINTS_PRESET` + options -> factory, D21).

/** @property useJakarta import `jakarta.validation` instead of `javax.validation` */
public data class JavaConstraintsPresetOptions @JvmOverloads constructor(
    val useJakarta: Boolean = false,
)

/** `value + delta` of a JSON number; non-numbers have no bound. */
// QUIRK Q72 (fixed): upstream adds to any value, so a draft-04 Boolean `exclusiveMinimum: true` renders `@Min(2)`.
private fun offset(value: Any?, delta: Int): String? = (value as? Number)?.let { jsNumberToString(it.toDouble() + delta) }

/** Preset which adds `javax.validation.constraints` (or Jakarta) annotations to class properties. */
@JvmOverloads
public fun javaConstraintsPreset(options: JavaConstraintsPresetOptions = JavaConstraintsPresetOptions()): JavaPreset = JavaPreset(
    classPreset = JavaClassPreset(
        self = PresetHook { args ->
            val importFrom = if (options.useJakarta) "jakarta" else "javax"
            args.renderer.dependencyManager.addDependency("import $importFrom.validation.constraints.*;")
            args.renderer.dependencyManager.addDependency("import $importFrom.validation.Valid;")
            args.content
        },
        property = PresetHook { args ->
            val renderer = args.renderer
            val property = args.property
            val model = property.property
            if (args.model.options.isExtended) return@PresetHook ""
            val annotations = mutableListOf<String>()

            // needs cascade validation
            if (model is ConstrainedReferenceModel || model is ConstrainedObjectModel || model is ConstrainedArrayModel) {
                annotations.add(renderer.renderAnnotation("Valid"))
            }
            if (property.required) {
                annotations.add(renderer.renderAnnotation("NotNull"))
            }
            val originalInput = model.originalInput as? Map<*, *> ?: emptyMap<String, Any?>()

            // string
            if (model is ConstrainedStringModel) {
                val pattern = originalInput["pattern"]
                if (pattern is String) {
                    annotations.add(renderer.renderAnnotation("Pattern", mapOf("regexp" to renderer.renderStringLiteral(pattern))))
                }
                val minLength = originalInput["minLength"]
                val maxLength = originalInput["maxLength"]
                if (minLength != null || maxLength != null) {
                    annotations.add(renderer.renderAnnotation("Size", mapOf("min" to minLength, "max" to maxLength)))
                }
            }

            // number/integer
            if (model is ConstrainedFloatModel || model is ConstrainedIntegerModel) {
                originalInput["minimum"]?.let { annotations.add(renderer.renderAnnotation("Min", it)) }
                offset(originalInput["exclusiveMinimum"], 1)?.let { annotations.add(renderer.renderAnnotation("Min", it)) }
                originalInput["maximum"]?.let { annotations.add(renderer.renderAnnotation("Max", it)) }
                offset(originalInput["exclusiveMaximum"], -1)?.let { annotations.add(renderer.renderAnnotation("Max", it)) }
            }

            // array
            if (model is ConstrainedArrayModel) {
                val minItems = originalInput["minItems"]
                val maxItems = originalInput["maxItems"]
                if (minItems != null || maxItems != null) {
                    annotations.add(renderer.renderAnnotation("Size", mapOf("min" to minItems, "max" to maxItems)))
                }
            }

            renderer.renderBlock(annotations + args.content)
        },
    ),
)
