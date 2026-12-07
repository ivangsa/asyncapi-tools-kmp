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
) : ClassPreset<PythonClassRenderer>

/** Hooks of `Enum` class rendering. */
public data class PythonEnumPreset @JvmOverloads constructor(
    override val self: PresetHook<PresetArgs<PythonEnumRenderer, ConstrainedEnumModel>>? = null,
    override val additionalContent: PresetHook<PresetArgs<PythonEnumRenderer, ConstrainedEnumModel>>? = null,
    override val item: PresetHook<EnumItemPresetArgs<PythonEnumRenderer>>? = null,
) : EnumPreset<PythonEnumRenderer>

/** A Python preset: hooks per renderer; `null` groups are skipped. */
public data class PythonPreset @JvmOverloads constructor(
    val classPreset: PythonClassPreset? = null,
    val enumPreset: PythonEnumPreset? = null,
)

/** Built-in rendering; runs before the custom presets. Upstream: `PYTHON_DEFAULT_PRESET`. */
public val PythonDefaultPreset: PythonPreset = PythonPreset(
    classPreset = PythonDefaultClassPreset,
    enumPreset = PythonDefaultEnumPreset,
)
