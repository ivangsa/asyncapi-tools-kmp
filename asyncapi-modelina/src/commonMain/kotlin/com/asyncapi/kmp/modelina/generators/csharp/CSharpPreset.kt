@file:JvmName("CSharpPresets")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.csharp

import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.render.ClassPreset
import com.asyncapi.kmp.modelina.render.EnumItemPresetArgs
import com.asyncapi.kmp.modelina.render.EnumPreset
import com.asyncapi.kmp.modelina.render.InterfacePreset
import com.asyncapi.kmp.modelina.render.PresetArgs
import com.asyncapi.kmp.modelina.render.PresetHook
import com.asyncapi.kmp.modelina.render.PropertyPresetArgs
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName
import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic

// Upstream: src/generators/csharp/CSharpPreset.ts. Hook groups = data classes with `null` defaults (D20);
// `class` is a Kotlin keyword: groups are named `classPreset`, `recordPreset`, `enumPreset`.

/** Hooks of `class` rendering ([CSharpModelType.CLASS]); [accessor] renders the C# property of a field. */
public data class CSharpClassPreset @JvmOverloads constructor(
    override val self: PresetHook<PresetArgs<CSharpClassRenderer, ConstrainedObjectModel>>? = null,
    override val additionalContent: PresetHook<PresetArgs<CSharpClassRenderer, ConstrainedObjectModel>>? = null,
    override val ctor: PresetHook<PresetArgs<CSharpClassRenderer, ConstrainedObjectModel>>? = null,
    override val property: PresetHook<PropertyPresetArgs<CSharpClassRenderer>>? = null,
    val accessor: PresetHook<PropertyPresetArgs<CSharpClassRenderer>>? = null,
    override val getter: PresetHook<PropertyPresetArgs<CSharpClassRenderer>>? = null,
    override val setter: PresetHook<PropertyPresetArgs<CSharpClassRenderer>>? = null,
) : ClassPreset<CSharpClassRenderer> {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: CSharpClassPreset) {
        public fun self(self: PresetHook<PresetArgs<CSharpClassRenderer, ConstrainedObjectModel>>?): Builder =
            apply { built = built.copy(self = self) }
        public fun additionalContent(additionalContent: PresetHook<PresetArgs<CSharpClassRenderer, ConstrainedObjectModel>>?): Builder =
            apply { built = built.copy(additionalContent = additionalContent) }
        public fun ctor(ctor: PresetHook<PresetArgs<CSharpClassRenderer, ConstrainedObjectModel>>?): Builder =
            apply { built = built.copy(ctor = ctor) }
        public fun property(property: PresetHook<PropertyPresetArgs<CSharpClassRenderer>>?): Builder =
            apply { built = built.copy(property = property) }
        public fun accessor(accessor: PresetHook<PropertyPresetArgs<CSharpClassRenderer>>?): Builder =
            apply { built = built.copy(accessor = accessor) }
        public fun getter(getter: PresetHook<PropertyPresetArgs<CSharpClassRenderer>>?): Builder =
            apply { built = built.copy(getter = getter) }
        public fun setter(setter: PresetHook<PropertyPresetArgs<CSharpClassRenderer>>?): Builder =
            apply { built = built.copy(setter = setter) }
        public fun build(): CSharpClassPreset = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(CSharpClassPreset())
    }
}

/** Hooks of `record` rendering ([CSharpModelType.RECORD]). */
public data class CSharpRecordPreset @JvmOverloads constructor(
    override val self: PresetHook<PresetArgs<CSharpRecordRenderer, ConstrainedObjectModel>>? = null,
    override val additionalContent: PresetHook<PresetArgs<CSharpRecordRenderer, ConstrainedObjectModel>>? = null,
    override val property: PresetHook<PropertyPresetArgs<CSharpRecordRenderer>>? = null,
    val getter: PresetHook<PropertyPresetArgs<CSharpRecordRenderer>>? = null,
    val setter: PresetHook<PropertyPresetArgs<CSharpRecordRenderer>>? = null,
) : InterfacePreset<CSharpRecordRenderer> {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: CSharpRecordPreset) {
        public fun self(self: PresetHook<PresetArgs<CSharpRecordRenderer, ConstrainedObjectModel>>?): Builder =
            apply { built = built.copy(self = self) }
        public fun additionalContent(additionalContent: PresetHook<PresetArgs<CSharpRecordRenderer, ConstrainedObjectModel>>?): Builder =
            apply { built = built.copy(additionalContent = additionalContent) }
        public fun property(property: PresetHook<PropertyPresetArgs<CSharpRecordRenderer>>?): Builder =
            apply { built = built.copy(property = property) }
        public fun getter(getter: PresetHook<PropertyPresetArgs<CSharpRecordRenderer>>?): Builder =
            apply { built = built.copy(getter = getter) }
        public fun setter(setter: PresetHook<PropertyPresetArgs<CSharpRecordRenderer>>?): Builder =
            apply { built = built.copy(setter = setter) }
        public fun build(): CSharpRecordPreset = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(CSharpRecordPreset())
    }
}

/** Hooks of `enum` rendering. */
public data class CSharpEnumPreset @JvmOverloads constructor(
    override val self: PresetHook<PresetArgs<CSharpEnumRenderer, ConstrainedEnumModel>>? = null,
    override val additionalContent: PresetHook<PresetArgs<CSharpEnumRenderer, ConstrainedEnumModel>>? = null,
    override val item: PresetHook<EnumItemPresetArgs<CSharpEnumRenderer>>? = null,
) : EnumPreset<CSharpEnumRenderer> {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: CSharpEnumPreset) {
        public fun self(self: PresetHook<PresetArgs<CSharpEnumRenderer, ConstrainedEnumModel>>?): Builder =
            apply { built = built.copy(self = self) }
        public fun additionalContent(additionalContent: PresetHook<PresetArgs<CSharpEnumRenderer, ConstrainedEnumModel>>?): Builder =
            apply { built = built.copy(additionalContent = additionalContent) }
        public fun item(item: PresetHook<EnumItemPresetArgs<CSharpEnumRenderer>>?): Builder =
            apply { built = built.copy(item = item) }
        public fun build(): CSharpEnumPreset = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(CSharpEnumPreset())
    }
}

/** A C# preset: hooks per renderer; `null` groups are skipped. */
public data class CSharpPreset @JvmOverloads constructor(
    val classPreset: CSharpClassPreset? = null,
    val recordPreset: CSharpRecordPreset? = null,
    val enumPreset: CSharpEnumPreset? = null,
) {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: CSharpPreset) {
        public fun classPreset(classPreset: CSharpClassPreset?): Builder =
            apply { built = built.copy(classPreset = classPreset) }
        public fun recordPreset(recordPreset: CSharpRecordPreset?): Builder =
            apply { built = built.copy(recordPreset = recordPreset) }
        public fun enumPreset(enumPreset: CSharpEnumPreset?): Builder =
            apply { built = built.copy(enumPreset = enumPreset) }
        public fun build(): CSharpPreset = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(CSharpPreset())
    }
}

/** Built-in rendering; runs before the custom presets. Upstream: `CSHARP_DEFAULT_PRESET`. */
public val CSharpDefaultPreset: CSharpPreset = CSharpPreset(
    classPreset = CSharpDefaultClassPreset,
    recordPreset = CSharpDefaultRecordPreset,
    enumPreset = CSharpDefaultEnumPreset,
)
