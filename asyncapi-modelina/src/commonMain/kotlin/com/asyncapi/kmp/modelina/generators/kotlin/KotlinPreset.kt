@file:JvmName("KotlinPresets")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.kotlin

import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.render.CommonPreset
import com.asyncapi.kmp.modelina.render.EnumItemPresetArgs
import com.asyncapi.kmp.modelina.render.EnumPreset
import com.asyncapi.kmp.modelina.render.PresetArgs
import com.asyncapi.kmp.modelina.render.PresetHook
import com.asyncapi.kmp.modelina.render.PropertyPresetArgs
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName
import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic

// Upstream: src/generators/kotlin/KotlinPreset.ts. Hook groups = data classes with `null` defaults (D20);
// `class` is a Kotlin keyword: groups are named `classPreset`, `enumPreset`.

/** Hooks of `class` rendering (the Kotlin renderer has no ctor/getter/setter hooks). */
public data class KotlinClassPreset @JvmOverloads constructor(
    override val self: PresetHook<PresetArgs<KotlinClassRenderer, ConstrainedObjectModel>>? = null,
    override val additionalContent: PresetHook<PresetArgs<KotlinClassRenderer, ConstrainedObjectModel>>? = null,
    val property: PresetHook<PropertyPresetArgs<KotlinClassRenderer>>? = null,
) : CommonPreset<KotlinClassRenderer, ConstrainedObjectModel> {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: KotlinClassPreset) {
        public fun self(self: PresetHook<PresetArgs<KotlinClassRenderer, ConstrainedObjectModel>>?): Builder =
            apply { built = built.copy(self = self) }
        public fun additionalContent(additionalContent: PresetHook<PresetArgs<KotlinClassRenderer, ConstrainedObjectModel>>?): Builder =
            apply { built = built.copy(additionalContent = additionalContent) }
        public fun property(property: PresetHook<PropertyPresetArgs<KotlinClassRenderer>>?): Builder =
            apply { built = built.copy(property = property) }
        public fun build(): KotlinClassPreset = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(KotlinClassPreset())
    }
}

/**
 * Hooks of `enum class` rendering.
 *
 * @property fromValue content after the items (upstream: run by the renderer, no built-in preset sets it)
 */
public data class KotlinEnumPreset @JvmOverloads constructor(
    override val self: PresetHook<PresetArgs<KotlinEnumRenderer, ConstrainedEnumModel>>? = null,
    override val additionalContent: PresetHook<PresetArgs<KotlinEnumRenderer, ConstrainedEnumModel>>? = null,
    override val item: PresetHook<EnumItemPresetArgs<KotlinEnumRenderer>>? = null,
    val fromValue: PresetHook<PresetArgs<KotlinEnumRenderer, ConstrainedEnumModel>>? = null,
) : EnumPreset<KotlinEnumRenderer> {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: KotlinEnumPreset) {
        public fun self(self: PresetHook<PresetArgs<KotlinEnumRenderer, ConstrainedEnumModel>>?): Builder =
            apply { built = built.copy(self = self) }
        public fun additionalContent(additionalContent: PresetHook<PresetArgs<KotlinEnumRenderer, ConstrainedEnumModel>>?): Builder =
            apply { built = built.copy(additionalContent = additionalContent) }
        public fun item(item: PresetHook<EnumItemPresetArgs<KotlinEnumRenderer>>?): Builder =
            apply { built = built.copy(item = item) }
        public fun fromValue(fromValue: PresetHook<PresetArgs<KotlinEnumRenderer, ConstrainedEnumModel>>?): Builder =
            apply { built = built.copy(fromValue = fromValue) }
        public fun build(): KotlinEnumPreset = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(KotlinEnumPreset())
    }
}

/** A Kotlin preset: hooks per renderer; `null` groups are skipped. */
public data class KotlinPreset @JvmOverloads constructor(
    val classPreset: KotlinClassPreset? = null,
    val enumPreset: KotlinEnumPreset? = null,
) {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: KotlinPreset) {
        public fun classPreset(classPreset: KotlinClassPreset?): Builder =
            apply { built = built.copy(classPreset = classPreset) }
        public fun enumPreset(enumPreset: KotlinEnumPreset?): Builder =
            apply { built = built.copy(enumPreset = enumPreset) }
        public fun build(): KotlinPreset = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(KotlinPreset())
    }
}

/** Built-in rendering; runs before the custom presets. Upstream: `KOTLIN_DEFAULT_PRESET`. */
public val KotlinDefaultPreset: KotlinPreset = KotlinPreset(
    classPreset = KotlinDefaultClassPreset,
    enumPreset = KotlinDefaultEnumPreset,
)
