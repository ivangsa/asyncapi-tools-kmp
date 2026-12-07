@file:JvmName("PythonPresets")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.python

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

// Upstream: src/generators/python/PythonPreset.ts. Hook groups = data classes with `null` defaults (D20);
// `class` is a Kotlin keyword: groups are named `classPreset`, `enumPreset`. `PYTHON_PRESETS` map dropped (the
// built-in presets are factory functions).

/** Hooks of `class` rendering. */
public data class PythonClassPreset @JvmOverloads constructor(
    override val self: PresetHook<PresetArgs<PythonClassRenderer, ConstrainedObjectModel>>? = null,
    override val additionalContent: PresetHook<PresetArgs<PythonClassRenderer, ConstrainedObjectModel>>? = null,
    override val ctor: PresetHook<PresetArgs<PythonClassRenderer, ConstrainedObjectModel>>? = null,
    override val property: PresetHook<PropertyPresetArgs<PythonClassRenderer>>? = null,
    override val getter: PresetHook<PropertyPresetArgs<PythonClassRenderer>>? = null,
    override val setter: PresetHook<PropertyPresetArgs<PythonClassRenderer>>? = null,
) : ClassPreset<PythonClassRenderer> {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: PythonClassPreset) {
        public fun self(self: PresetHook<PresetArgs<PythonClassRenderer, ConstrainedObjectModel>>?): Builder =
            apply { built = built.copy(self = self) }
        public fun additionalContent(additionalContent: PresetHook<PresetArgs<PythonClassRenderer, ConstrainedObjectModel>>?): Builder =
            apply { built = built.copy(additionalContent = additionalContent) }
        public fun ctor(ctor: PresetHook<PresetArgs<PythonClassRenderer, ConstrainedObjectModel>>?): Builder =
            apply { built = built.copy(ctor = ctor) }
        public fun property(property: PresetHook<PropertyPresetArgs<PythonClassRenderer>>?): Builder =
            apply { built = built.copy(property = property) }
        public fun getter(getter: PresetHook<PropertyPresetArgs<PythonClassRenderer>>?): Builder =
            apply { built = built.copy(getter = getter) }
        public fun setter(setter: PresetHook<PropertyPresetArgs<PythonClassRenderer>>?): Builder =
            apply { built = built.copy(setter = setter) }
        public fun build(): PythonClassPreset = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(PythonClassPreset())
    }
}

/** Hooks of `Enum` class rendering. */
public data class PythonEnumPreset @JvmOverloads constructor(
    override val self: PresetHook<PresetArgs<PythonEnumRenderer, ConstrainedEnumModel>>? = null,
    override val additionalContent: PresetHook<PresetArgs<PythonEnumRenderer, ConstrainedEnumModel>>? = null,
    override val item: PresetHook<EnumItemPresetArgs<PythonEnumRenderer>>? = null,
) : EnumPreset<PythonEnumRenderer> {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: PythonEnumPreset) {
        public fun self(self: PresetHook<PresetArgs<PythonEnumRenderer, ConstrainedEnumModel>>?): Builder =
            apply { built = built.copy(self = self) }
        public fun additionalContent(additionalContent: PresetHook<PresetArgs<PythonEnumRenderer, ConstrainedEnumModel>>?): Builder =
            apply { built = built.copy(additionalContent = additionalContent) }
        public fun item(item: PresetHook<EnumItemPresetArgs<PythonEnumRenderer>>?): Builder =
            apply { built = built.copy(item = item) }
        public fun build(): PythonEnumPreset = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(PythonEnumPreset())
    }
}

/** A Python preset: hooks per renderer; `null` groups are skipped. */
public data class PythonPreset @JvmOverloads constructor(
    val classPreset: PythonClassPreset? = null,
    val enumPreset: PythonEnumPreset? = null,
) {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: PythonPreset) {
        public fun classPreset(classPreset: PythonClassPreset?): Builder =
            apply { built = built.copy(classPreset = classPreset) }
        public fun enumPreset(enumPreset: PythonEnumPreset?): Builder =
            apply { built = built.copy(enumPreset = enumPreset) }
        public fun build(): PythonPreset = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(PythonPreset())
    }
}

/** Built-in rendering; runs before the custom presets. Upstream: `PYTHON_DEFAULT_PRESET`. */
public val PythonDefaultPreset: PythonPreset = PythonPreset(
    classPreset = PythonDefaultClassPreset,
    enumPreset = PythonDefaultEnumPreset,
)
