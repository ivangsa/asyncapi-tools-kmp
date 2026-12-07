@file:JvmName("CplusplusPresets")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.cplusplus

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

// Upstream: src/generators/cplusplus/CplusplusPreset.ts. Hook groups = data classes with `null` defaults (D20);
// `class` is a Kotlin keyword: groups are named `classPreset`, `enumPreset`.

/** Hooks of `struct` rendering (upstream's `ctor` hook is never run by the renderer: dropped). */
public data class CplusplusClassPreset @JvmOverloads constructor(
    override val self: PresetHook<PresetArgs<CplusplusClassRenderer, ConstrainedObjectModel>>? = null,
    override val additionalContent: PresetHook<PresetArgs<CplusplusClassRenderer, ConstrainedObjectModel>>? = null,
    val property: PresetHook<PropertyPresetArgs<CplusplusClassRenderer>>? = null,
) : CommonPreset<CplusplusClassRenderer, ConstrainedObjectModel> {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: CplusplusClassPreset) {
        public fun self(self: PresetHook<PresetArgs<CplusplusClassRenderer, ConstrainedObjectModel>>?): Builder =
            apply { built = built.copy(self = self) }
        public fun additionalContent(additionalContent: PresetHook<PresetArgs<CplusplusClassRenderer, ConstrainedObjectModel>>?): Builder =
            apply { built = built.copy(additionalContent = additionalContent) }
        public fun property(property: PresetHook<PropertyPresetArgs<CplusplusClassRenderer>>?): Builder =
            apply { built = built.copy(property = property) }
        public fun build(): CplusplusClassPreset = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(CplusplusClassPreset())
    }
}

/** Hooks of `enum class` rendering. */
public data class CplusplusEnumPreset @JvmOverloads constructor(
    override val self: PresetHook<PresetArgs<CplusplusEnumRenderer, ConstrainedEnumModel>>? = null,
    override val additionalContent: PresetHook<PresetArgs<CplusplusEnumRenderer, ConstrainedEnumModel>>? = null,
    override val item: PresetHook<EnumItemPresetArgs<CplusplusEnumRenderer>>? = null,
) : EnumPreset<CplusplusEnumRenderer> {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: CplusplusEnumPreset) {
        public fun self(self: PresetHook<PresetArgs<CplusplusEnumRenderer, ConstrainedEnumModel>>?): Builder =
            apply { built = built.copy(self = self) }
        public fun additionalContent(additionalContent: PresetHook<PresetArgs<CplusplusEnumRenderer, ConstrainedEnumModel>>?): Builder =
            apply { built = built.copy(additionalContent = additionalContent) }
        public fun item(item: PresetHook<EnumItemPresetArgs<CplusplusEnumRenderer>>?): Builder =
            apply { built = built.copy(item = item) }
        public fun build(): CplusplusEnumPreset = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(CplusplusEnumPreset())
    }
}

/** A C++ preset: hooks per renderer; `null` groups are skipped. */
public data class CplusplusPreset @JvmOverloads constructor(
    val classPreset: CplusplusClassPreset? = null,
    val enumPreset: CplusplusEnumPreset? = null,
) {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: CplusplusPreset) {
        public fun classPreset(classPreset: CplusplusClassPreset?): Builder =
            apply { built = built.copy(classPreset = classPreset) }
        public fun enumPreset(enumPreset: CplusplusEnumPreset?): Builder =
            apply { built = built.copy(enumPreset = enumPreset) }
        public fun build(): CplusplusPreset = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(CplusplusPreset())
    }
}

/** Built-in rendering; runs before the custom presets. Upstream: `CPLUSPLUS_DEFAULT_PRESET`. */
public val CplusplusDefaultPreset: CplusplusPreset = CplusplusPreset(
    classPreset = CplusplusDefaultClassPreset,
    enumPreset = CplusplusDefaultEnumPreset,
)
