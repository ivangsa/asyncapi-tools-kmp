@file:JvmName("CSharpPresets")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.csharp

import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.render.PresetHook
import com.asyncapi.kmp.modelina.util.FormatHelpers
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName
import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic

// Upstream: src/generators/csharp/presets/CommonPreset.ts (`CSHARP_COMMON_PRESET` + options -> factory, D21).

/**
 * @property equal add `Equals(object)` to classes
 * @property hash add `GetHashCode()` to classes (adds `using System;`)
 */
public data class CSharpCommonPresetOptions @JvmOverloads constructor(
    val equal: Boolean = true,
    val hash: Boolean = true,
) {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: CSharpCommonPresetOptions) {
        public fun equal(equal: Boolean): Builder = apply { built = built.copy(equal = equal) }
        public fun hash(hash: Boolean): Builder = apply { built = built.copy(hash = hash) }
        public fun build(): CSharpCommonPresetOptions = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(CSharpCommonPresetOptions())
    }
}

/** Render `Equals` function based on model's properties. */
private fun renderEqual(renderer: CSharpClassRenderer, model: ConstrainedObjectModel): String {
    val equalProperties = model.properties.keys.joinToString(" && \n") { propertyName ->
        val accessorMethodProp = FormatHelpers.upperFirst(propertyName)
        "Object.Equals($accessorMethodProp, model.$accessorMethodProp)"
    }.ifEmpty { "true" }
    val methodContent = "if(obj is ${model.name} model)\n{\n" +
        "${renderer.indent("if(ReferenceEquals(this, model)) { return true; }")}\n" +
        "${renderer.indent("return $equalProperties")};\n}\n\nreturn false;"
    return "public override bool Equals(object obj)\n{\n${renderer.indent(methodContent)}\n}"
}

/** Render `GetHashCode` function based on model's properties. */
private fun renderHashCode(renderer: CSharpClassRenderer, model: ConstrainedObjectModel): String {
    val hashProperties = model.properties.keys.joinToString("\n") { "hash.Add(${FormatHelpers.upperFirst(it)});" }
    return "public override int GetHashCode()\n{\n  HashCode hash = new HashCode();\n" +
        "${renderer.indent(hashProperties, 2)}\n  return hash.ToHashCode();\n}"
}

/** Preset which adds `Equals`, `GetHashCode` functions to classes. */
@JvmOverloads
public fun csharpCommonPreset(options: CSharpCommonPresetOptions = CSharpCommonPresetOptions()): CSharpPreset = CSharpPreset(
    classPreset = CSharpClassPreset(
        additionalContent = PresetHook { args ->
            val blocks = mutableListOf(args.content)
            if (options.equal) {
                blocks.add(renderEqual(args.renderer, args.model))
            }
            if (options.hash) {
                args.renderer.dependencyManager.addDependency("using System;")
                blocks.add(renderHashCode(args.renderer, args.model))
            }
            args.renderer.renderBlock(blocks, 2)
        },
    ),
)
