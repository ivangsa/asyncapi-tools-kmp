@file:JvmName("TypeScriptPresets")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.typescript

import com.asyncapi.kmp.modelina.render.PresetHook
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName
import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic

// Upstream: src/generators/typescript/presets/CommonPreset.ts (`TS_COMMON_PRESET` + options -> factory, D21).

/**
 * @property marshalling add `marshal()` and static `unmarshal(json)` to classes
 * @property example add a static `example()` factory to classes
 */
public data class TsCommonPresetOptions @JvmOverloads constructor(
    val marshalling: Boolean = false,
    val example: Boolean = false,
) {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: TsCommonPresetOptions) {
        public fun marshalling(marshalling: Boolean): Builder = apply { built = built.copy(marshalling = marshalling) }
        public fun example(example: Boolean): Builder = apply { built = built.copy(example = example) }
        public fun build(): TsCommonPresetOptions = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(TsCommonPresetOptions())
    }
}

/** Preset which adds `marshal`, `unmarshal`, `example` functions to class. */
@JvmOverloads
public fun typeScriptCommonPreset(options: TsCommonPresetOptions = TsCommonPresetOptions()): TypeScriptPreset = TypeScriptPreset(
    classPreset = TsClassPreset(
        additionalContent = PresetHook { args ->
            val blocks = mutableListOf(args.content)
            if (options.marshalling) {
                blocks.add(renderMarshal(args.renderer, args.model))
                blocks.add(renderUnmarshal(args.renderer, args.model))
            }
            if (options.example) {
                blocks.add(renderExampleFunction(args.model))
            }
            args.renderer.renderBlock(blocks, 2)
        },
    ),
)
