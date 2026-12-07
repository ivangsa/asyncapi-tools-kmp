@file:JvmName("TypeScriptPresets")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.typescript

import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.render.ClassPreset
import com.asyncapi.kmp.modelina.render.CommonPreset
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

// Upstream: src/generators/typescript/TypeScriptPreset.ts. Hook groups = data classes with `null` defaults (D20);
// `class`/`interface` are Kotlin keywords: groups are named `classPreset`, `interfacePreset`, ...

/** Hooks of `class` rendering ([TsModelType.CLASS]). */
public data class TsClassPreset @JvmOverloads constructor(
    override val self: PresetHook<PresetArgs<TsClassRenderer, ConstrainedObjectModel>>? = null,
    override val additionalContent: PresetHook<PresetArgs<TsClassRenderer, ConstrainedObjectModel>>? = null,
    override val ctor: PresetHook<PresetArgs<TsClassRenderer, ConstrainedObjectModel>>? = null,
    override val property: PresetHook<PropertyPresetArgs<TsClassRenderer>>? = null,
    override val getter: PresetHook<PropertyPresetArgs<TsClassRenderer>>? = null,
    override val setter: PresetHook<PropertyPresetArgs<TsClassRenderer>>? = null,
) : ClassPreset<TsClassRenderer> {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: TsClassPreset) {
        public fun self(self: PresetHook<PresetArgs<TsClassRenderer, ConstrainedObjectModel>>?): Builder =
            apply { built = built.copy(self = self) }
        public fun additionalContent(additionalContent: PresetHook<PresetArgs<TsClassRenderer, ConstrainedObjectModel>>?): Builder =
            apply { built = built.copy(additionalContent = additionalContent) }
        public fun ctor(ctor: PresetHook<PresetArgs<TsClassRenderer, ConstrainedObjectModel>>?): Builder =
            apply { built = built.copy(ctor = ctor) }
        public fun property(property: PresetHook<PropertyPresetArgs<TsClassRenderer>>?): Builder =
            apply { built = built.copy(property = property) }
        public fun getter(getter: PresetHook<PropertyPresetArgs<TsClassRenderer>>?): Builder =
            apply { built = built.copy(getter = getter) }
        public fun setter(setter: PresetHook<PropertyPresetArgs<TsClassRenderer>>?): Builder =
            apply { built = built.copy(setter = setter) }
        public fun build(): TsClassPreset = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(TsClassPreset())
    }
}

/** Hooks of `interface` rendering ([TsModelType.INTERFACE]). */
public data class TsInterfacePreset @JvmOverloads constructor(
    override val self: PresetHook<PresetArgs<TsInterfaceRenderer, ConstrainedObjectModel>>? = null,
    override val additionalContent: PresetHook<PresetArgs<TsInterfaceRenderer, ConstrainedObjectModel>>? = null,
    override val property: PresetHook<PropertyPresetArgs<TsInterfaceRenderer>>? = null,
) : InterfacePreset<TsInterfaceRenderer> {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: TsInterfacePreset) {
        public fun self(self: PresetHook<PresetArgs<TsInterfaceRenderer, ConstrainedObjectModel>>?): Builder =
            apply { built = built.copy(self = self) }
        public fun additionalContent(additionalContent: PresetHook<PresetArgs<TsInterfaceRenderer, ConstrainedObjectModel>>?): Builder =
            apply { built = built.copy(additionalContent = additionalContent) }
        public fun property(property: PresetHook<PropertyPresetArgs<TsInterfaceRenderer>>?): Builder =
            apply { built = built.copy(property = property) }
        public fun build(): TsInterfacePreset = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(TsInterfacePreset())
    }
}

/** Hooks of `enum` rendering. */
public data class TsEnumPreset @JvmOverloads constructor(
    override val self: PresetHook<PresetArgs<TsEnumRenderer, ConstrainedEnumModel>>? = null,
    override val additionalContent: PresetHook<PresetArgs<TsEnumRenderer, ConstrainedEnumModel>>? = null,
    override val item: PresetHook<EnumItemPresetArgs<TsEnumRenderer>>? = null,
) : EnumPreset<TsEnumRenderer> {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: TsEnumPreset) {
        public fun self(self: PresetHook<PresetArgs<TsEnumRenderer, ConstrainedEnumModel>>?): Builder =
            apply { built = built.copy(self = self) }
        public fun additionalContent(additionalContent: PresetHook<PresetArgs<TsEnumRenderer, ConstrainedEnumModel>>?): Builder =
            apply { built = built.copy(additionalContent = additionalContent) }
        public fun item(item: PresetHook<EnumItemPresetArgs<TsEnumRenderer>>?): Builder =
            apply { built = built.copy(item = item) }
        public fun build(): TsEnumPreset = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(TsEnumPreset())
    }
}

/** Hooks of `type` alias rendering (every model that is neither an object nor an enum). */
public data class TsTypePreset @JvmOverloads constructor(
    override val self: PresetHook<PresetArgs<TsTypeRenderer, ConstrainedMetaModel>>? = null,
    override val additionalContent: PresetHook<PresetArgs<TsTypeRenderer, ConstrainedMetaModel>>? = null,
) : CommonPreset<TsTypeRenderer, ConstrainedMetaModel> {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: TsTypePreset) {
        public fun self(self: PresetHook<PresetArgs<TsTypeRenderer, ConstrainedMetaModel>>?): Builder =
            apply { built = built.copy(self = self) }
        public fun additionalContent(additionalContent: PresetHook<PresetArgs<TsTypeRenderer, ConstrainedMetaModel>>?): Builder =
            apply { built = built.copy(additionalContent = additionalContent) }
        public fun build(): TsTypePreset = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(TsTypePreset())
    }
}

/** A TypeScript preset: hooks per renderer; `null` groups are skipped. */
public data class TypeScriptPreset @JvmOverloads constructor(
    val classPreset: TsClassPreset? = null,
    val interfacePreset: TsInterfacePreset? = null,
    val enumPreset: TsEnumPreset? = null,
    val typePreset: TsTypePreset? = null,
) {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: TypeScriptPreset) {
        public fun classPreset(classPreset: TsClassPreset?): Builder =
            apply { built = built.copy(classPreset = classPreset) }
        public fun interfacePreset(interfacePreset: TsInterfacePreset?): Builder =
            apply { built = built.copy(interfacePreset = interfacePreset) }
        public fun enumPreset(enumPreset: TsEnumPreset?): Builder =
            apply { built = built.copy(enumPreset = enumPreset) }
        public fun typePreset(typePreset: TsTypePreset?): Builder =
            apply { built = built.copy(typePreset = typePreset) }
        public fun build(): TypeScriptPreset = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(TypeScriptPreset())
    }
}

/** Built-in rendering; runs before the custom presets. Upstream: `TS_DEFAULT_PRESET`. */
public val TypeScriptDefaultPreset: TypeScriptPreset = TypeScriptPreset(
    classPreset = TsDefaultClassPreset,
    interfacePreset = TsDefaultInterfacePreset,
    enumPreset = TsDefaultEnumPreset,
    typePreset = TsDefaultTypePreset,
)
