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
) : ClassPreset<PhpClassRenderer>

/** Hooks of `enum` rendering. */
public data class PhpEnumPreset @JvmOverloads constructor(
    override val self: PresetHook<PresetArgs<PhpEnumRenderer, ConstrainedEnumModel>>? = null,
    override val additionalContent: PresetHook<PresetArgs<PhpEnumRenderer, ConstrainedEnumModel>>? = null,
    override val item: PresetHook<EnumItemPresetArgs<PhpEnumRenderer>>? = null,
) : EnumPreset<PhpEnumRenderer>

/** A PHP preset: hooks per renderer; `null` groups are skipped. */
public data class PhpPreset @JvmOverloads constructor(
    val classPreset: PhpClassPreset? = null,
    val enumPreset: PhpEnumPreset? = null,
)

/** Built-in rendering; runs before the custom presets. Upstream: `PHP_DEFAULT_PRESET`. */
public val PhpDefaultPreset: PhpPreset = PhpPreset(
    classPreset = PhpDefaultClassPreset,
    enumPreset = PhpDefaultEnumPreset,
)
