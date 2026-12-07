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

// Upstream: src/generators/cplusplus/CplusplusPreset.ts. Hook groups = data classes with `null` defaults (D20);
// `class` is a Kotlin keyword: groups are named `classPreset`, `enumPreset`.

/** Hooks of `struct` rendering (upstream's `ctor` hook is never run by the renderer: dropped). */
public data class CplusplusClassPreset @JvmOverloads constructor(
    override val self: PresetHook<PresetArgs<CplusplusClassRenderer, ConstrainedObjectModel>>? = null,
    override val additionalContent: PresetHook<PresetArgs<CplusplusClassRenderer, ConstrainedObjectModel>>? = null,
    val property: PresetHook<PropertyPresetArgs<CplusplusClassRenderer>>? = null,
) : CommonPreset<CplusplusClassRenderer, ConstrainedObjectModel>

/** Hooks of `enum class` rendering. */
public data class CplusplusEnumPreset @JvmOverloads constructor(
    override val self: PresetHook<PresetArgs<CplusplusEnumRenderer, ConstrainedEnumModel>>? = null,
    override val additionalContent: PresetHook<PresetArgs<CplusplusEnumRenderer, ConstrainedEnumModel>>? = null,
    override val item: PresetHook<EnumItemPresetArgs<CplusplusEnumRenderer>>? = null,
) : EnumPreset<CplusplusEnumRenderer>

/** A C++ preset: hooks per renderer; `null` groups are skipped. */
public data class CplusplusPreset @JvmOverloads constructor(
    val classPreset: CplusplusClassPreset? = null,
    val enumPreset: CplusplusEnumPreset? = null,
)

/** Built-in rendering; runs before the custom presets. Upstream: `CPLUSPLUS_DEFAULT_PRESET`. */
public val CplusplusDefaultPreset: CplusplusPreset = CplusplusPreset(
    classPreset = CplusplusDefaultClassPreset,
    enumPreset = CplusplusDefaultEnumPreset,
)
