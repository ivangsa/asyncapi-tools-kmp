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

// Upstream: src/generators/typescript/TypeScriptPreset.ts. Hook groups = data classes with `null` defaults (D20);
// `class`/`interface` are Kotlin keywords: groups are named `classPreset`, `interfacePreset`, ...

/** Hooks of `class` rendering ([TsModelType.CLASS]). */
public data class TsClassPreset(
    override val self: PresetHook<PresetArgs<TsClassRenderer, ConstrainedObjectModel>>? = null,
    override val additionalContent: PresetHook<PresetArgs<TsClassRenderer, ConstrainedObjectModel>>? = null,
    override val ctor: PresetHook<PresetArgs<TsClassRenderer, ConstrainedObjectModel>>? = null,
    override val property: PresetHook<PropertyPresetArgs<TsClassRenderer>>? = null,
    override val getter: PresetHook<PropertyPresetArgs<TsClassRenderer>>? = null,
    override val setter: PresetHook<PropertyPresetArgs<TsClassRenderer>>? = null,
) : ClassPreset<TsClassRenderer>

/** Hooks of `interface` rendering ([TsModelType.INTERFACE]). */
public data class TsInterfacePreset(
    override val self: PresetHook<PresetArgs<TsInterfaceRenderer, ConstrainedObjectModel>>? = null,
    override val additionalContent: PresetHook<PresetArgs<TsInterfaceRenderer, ConstrainedObjectModel>>? = null,
    override val property: PresetHook<PropertyPresetArgs<TsInterfaceRenderer>>? = null,
) : InterfacePreset<TsInterfaceRenderer>

/** Hooks of `enum` rendering. */
public data class TsEnumPreset(
    override val self: PresetHook<PresetArgs<TsEnumRenderer, ConstrainedEnumModel>>? = null,
    override val additionalContent: PresetHook<PresetArgs<TsEnumRenderer, ConstrainedEnumModel>>? = null,
    override val item: PresetHook<EnumItemPresetArgs<TsEnumRenderer>>? = null,
) : EnumPreset<TsEnumRenderer>

/** Hooks of `type` alias rendering (every model that is neither an object nor an enum). */
public data class TsTypePreset(
    override val self: PresetHook<PresetArgs<TsTypeRenderer, ConstrainedMetaModel>>? = null,
    override val additionalContent: PresetHook<PresetArgs<TsTypeRenderer, ConstrainedMetaModel>>? = null,
) : CommonPreset<TsTypeRenderer, ConstrainedMetaModel>

/** A TypeScript preset: hooks per renderer; `null` groups are skipped. */
public data class TypeScriptPreset(
    val classPreset: TsClassPreset? = null,
    val interfacePreset: TsInterfacePreset? = null,
    val enumPreset: TsEnumPreset? = null,
    val typePreset: TsTypePreset? = null,
)

/** Built-in rendering; runs before the custom presets. Upstream: `TS_DEFAULT_PRESET`. */
public val TypeScriptDefaultPreset: TypeScriptPreset = TypeScriptPreset(
    classPreset = TsDefaultClassPreset,
    interfacePreset = TsDefaultInterfacePreset,
    enumPreset = TsDefaultEnumPreset,
    typePreset = TsDefaultTypePreset,
)
