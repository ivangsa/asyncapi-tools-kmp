@file:JvmName("DartPresets")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.dart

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

// Upstream: src/generators/dart/DartPreset.ts. Hook groups = data classes with `null` defaults (D20);
// `class` is a Kotlin keyword: groups are named `classPreset`, `enumPreset`.

/** Hooks of `class` rendering (the Dart renderer runs no getter/setter hooks). */
public data class DartClassPreset @JvmOverloads constructor(
    override val self: PresetHook<PresetArgs<DartClassRenderer, ConstrainedObjectModel>>? = null,
    override val additionalContent: PresetHook<PresetArgs<DartClassRenderer, ConstrainedObjectModel>>? = null,
    val ctor: PresetHook<PresetArgs<DartClassRenderer, ConstrainedObjectModel>>? = null,
    val property: PresetHook<PropertyPresetArgs<DartClassRenderer>>? = null,
) : CommonPreset<DartClassRenderer, ConstrainedObjectModel> {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: DartClassPreset) {
        public fun self(self: PresetHook<PresetArgs<DartClassRenderer, ConstrainedObjectModel>>?): Builder =
            apply { built = built.copy(self = self) }
        public fun additionalContent(additionalContent: PresetHook<PresetArgs<DartClassRenderer, ConstrainedObjectModel>>?): Builder =
            apply { built = built.copy(additionalContent = additionalContent) }
        public fun ctor(ctor: PresetHook<PresetArgs<DartClassRenderer, ConstrainedObjectModel>>?): Builder =
            apply { built = built.copy(ctor = ctor) }
        public fun property(property: PresetHook<PropertyPresetArgs<DartClassRenderer>>?): Builder =
            apply { built = built.copy(property = property) }
        public fun build(): DartClassPreset = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(DartClassPreset())
    }
}

/** Hooks of `enum` rendering. */
public data class DartEnumPreset @JvmOverloads constructor(
    override val self: PresetHook<PresetArgs<DartEnumRenderer, ConstrainedEnumModel>>? = null,
    override val additionalContent: PresetHook<PresetArgs<DartEnumRenderer, ConstrainedEnumModel>>? = null,
    override val item: PresetHook<EnumItemPresetArgs<DartEnumRenderer>>? = null,
) : EnumPreset<DartEnumRenderer> {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: DartEnumPreset) {
        public fun self(self: PresetHook<PresetArgs<DartEnumRenderer, ConstrainedEnumModel>>?): Builder =
            apply { built = built.copy(self = self) }
        public fun additionalContent(additionalContent: PresetHook<PresetArgs<DartEnumRenderer, ConstrainedEnumModel>>?): Builder =
            apply { built = built.copy(additionalContent = additionalContent) }
        public fun item(item: PresetHook<EnumItemPresetArgs<DartEnumRenderer>>?): Builder =
            apply { built = built.copy(item = item) }
        public fun build(): DartEnumPreset = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(DartEnumPreset())
    }
}

/** A Dart preset: hooks per renderer; `null` groups are skipped. */
public data class DartPreset @JvmOverloads constructor(
    val classPreset: DartClassPreset? = null,
    val enumPreset: DartEnumPreset? = null,
) {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: DartPreset) {
        public fun classPreset(classPreset: DartClassPreset?): Builder =
            apply { built = built.copy(classPreset = classPreset) }
        public fun enumPreset(enumPreset: DartEnumPreset?): Builder =
            apply { built = built.copy(enumPreset = enumPreset) }
        public fun build(): DartPreset = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(DartPreset())
    }
}

/** Built-in rendering; runs before the custom presets. Upstream: `DART_DEFAULT_PRESET`. */
public val DartDefaultPreset: DartPreset = DartPreset(
    classPreset = DartDefaultClassPreset,
    enumPreset = DartDefaultEnumPreset,
)
