@file:JvmName("PhpPresets")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.php

import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.render.ClassPreset
import com.asyncapi.kmp.modelina.render.EnumItemPresetArgs
import com.asyncapi.kmp.modelina.render.EnumPreset
import com.asyncapi.kmp.modelina.render.PresetArgs
import com.asyncapi.kmp.modelina.render.PresetHook
import com.asyncapi.kmp.modelina.render.PropertyPresetArgs
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName
import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic

// Upstream: src/generators/php/PhpPreset.ts. Hook groups = data classes with `null` defaults (D20);
// `class` is a Kotlin keyword: groups are named `classPreset`, `enumPreset`.

/** Hooks of `final class` rendering. */
public data class PhpClassPreset @JvmOverloads constructor(
    override val self: PresetHook<PresetArgs<PhpClassRenderer, ConstrainedObjectModel>>? = null,
    override val additionalContent: PresetHook<PresetArgs<PhpClassRenderer, ConstrainedObjectModel>>? = null,
    override val ctor: PresetHook<PresetArgs<PhpClassRenderer, ConstrainedObjectModel>>? = null,
    override val property: PresetHook<PropertyPresetArgs<PhpClassRenderer>>? = null,
    override val getter: PresetHook<PropertyPresetArgs<PhpClassRenderer>>? = null,
    override val setter: PresetHook<PropertyPresetArgs<PhpClassRenderer>>? = null,
) : ClassPreset<PhpClassRenderer> {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: PhpClassPreset) {
        public fun self(self: PresetHook<PresetArgs<PhpClassRenderer, ConstrainedObjectModel>>?): Builder =
            apply { built = built.copy(self = self) }
        public fun additionalContent(additionalContent: PresetHook<PresetArgs<PhpClassRenderer, ConstrainedObjectModel>>?): Builder =
            apply { built = built.copy(additionalContent = additionalContent) }
        public fun ctor(ctor: PresetHook<PresetArgs<PhpClassRenderer, ConstrainedObjectModel>>?): Builder =
            apply { built = built.copy(ctor = ctor) }
        public fun property(property: PresetHook<PropertyPresetArgs<PhpClassRenderer>>?): Builder =
            apply { built = built.copy(property = property) }
        public fun getter(getter: PresetHook<PropertyPresetArgs<PhpClassRenderer>>?): Builder =
            apply { built = built.copy(getter = getter) }
        public fun setter(setter: PresetHook<PropertyPresetArgs<PhpClassRenderer>>?): Builder =
            apply { built = built.copy(setter = setter) }
        public fun build(): PhpClassPreset = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(PhpClassPreset())
    }
}

/** Hooks of `enum` rendering. */
public data class PhpEnumPreset @JvmOverloads constructor(
    override val self: PresetHook<PresetArgs<PhpEnumRenderer, ConstrainedEnumModel>>? = null,
    override val additionalContent: PresetHook<PresetArgs<PhpEnumRenderer, ConstrainedEnumModel>>? = null,
    override val item: PresetHook<EnumItemPresetArgs<PhpEnumRenderer>>? = null,
) : EnumPreset<PhpEnumRenderer> {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: PhpEnumPreset) {
        public fun self(self: PresetHook<PresetArgs<PhpEnumRenderer, ConstrainedEnumModel>>?): Builder =
            apply { built = built.copy(self = self) }
        public fun additionalContent(additionalContent: PresetHook<PresetArgs<PhpEnumRenderer, ConstrainedEnumModel>>?): Builder =
            apply { built = built.copy(additionalContent = additionalContent) }
        public fun item(item: PresetHook<EnumItemPresetArgs<PhpEnumRenderer>>?): Builder =
            apply { built = built.copy(item = item) }
        public fun build(): PhpEnumPreset = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(PhpEnumPreset())
    }
}

/** A PHP preset: hooks per renderer; `null` groups are skipped. */
public data class PhpPreset @JvmOverloads constructor(
    val classPreset: PhpClassPreset? = null,
    val enumPreset: PhpEnumPreset? = null,
) {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: PhpPreset) {
        public fun classPreset(classPreset: PhpClassPreset?): Builder =
            apply { built = built.copy(classPreset = classPreset) }
        public fun enumPreset(enumPreset: PhpEnumPreset?): Builder =
            apply { built = built.copy(enumPreset = enumPreset) }
        public fun build(): PhpPreset = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(PhpPreset())
    }
}

/** Built-in rendering; runs before the custom presets. Upstream: `PHP_DEFAULT_PRESET`. */
public val PhpDefaultPreset: PhpPreset = PhpPreset(
    classPreset = PhpDefaultClassPreset,
    enumPreset = PhpDefaultEnumPreset,
)
