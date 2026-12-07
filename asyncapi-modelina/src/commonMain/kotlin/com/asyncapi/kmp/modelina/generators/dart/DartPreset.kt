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

// Upstream: src/generators/dart/DartPreset.ts. Hook groups = data classes with `null` defaults (D20);
// `class` is a Kotlin keyword: groups are named `classPreset`, `enumPreset`.

/** Hooks of `class` rendering (the Dart renderer runs no getter/setter hooks). */
public data class DartClassPreset @JvmOverloads constructor(
    override val self: PresetHook<PresetArgs<DartClassRenderer, ConstrainedObjectModel>>? = null,
    override val additionalContent: PresetHook<PresetArgs<DartClassRenderer, ConstrainedObjectModel>>? = null,
    val ctor: PresetHook<PresetArgs<DartClassRenderer, ConstrainedObjectModel>>? = null,
    val property: PresetHook<PropertyPresetArgs<DartClassRenderer>>? = null,
) : CommonPreset<DartClassRenderer, ConstrainedObjectModel>

/** Hooks of `enum` rendering. */
public data class DartEnumPreset @JvmOverloads constructor(
    override val self: PresetHook<PresetArgs<DartEnumRenderer, ConstrainedEnumModel>>? = null,
    override val additionalContent: PresetHook<PresetArgs<DartEnumRenderer, ConstrainedEnumModel>>? = null,
    override val item: PresetHook<EnumItemPresetArgs<DartEnumRenderer>>? = null,
) : EnumPreset<DartEnumRenderer>

/** A Dart preset: hooks per renderer; `null` groups are skipped. */
public data class DartPreset @JvmOverloads constructor(
    val classPreset: DartClassPreset? = null,
    val enumPreset: DartEnumPreset? = null,
)

/** Built-in rendering; runs before the custom presets. Upstream: `DART_DEFAULT_PRESET`. */
public val DartDefaultPreset: DartPreset = DartPreset(
    classPreset = DartDefaultClassPreset,
    enumPreset = DartDefaultEnumPreset,
)
