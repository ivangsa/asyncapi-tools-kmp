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
) : ClassPreset<CSharpClassRenderer>

/** Hooks of `record` rendering ([CSharpModelType.RECORD]). */
public data class CSharpRecordPreset @JvmOverloads constructor(
    override val self: PresetHook<PresetArgs<CSharpRecordRenderer, ConstrainedObjectModel>>? = null,
    override val additionalContent: PresetHook<PresetArgs<CSharpRecordRenderer, ConstrainedObjectModel>>? = null,
    override val property: PresetHook<PropertyPresetArgs<CSharpRecordRenderer>>? = null,
    val getter: PresetHook<PropertyPresetArgs<CSharpRecordRenderer>>? = null,
    val setter: PresetHook<PropertyPresetArgs<CSharpRecordRenderer>>? = null,
) : InterfacePreset<CSharpRecordRenderer>

/** Hooks of `enum` rendering. */
public data class CSharpEnumPreset @JvmOverloads constructor(
    override val self: PresetHook<PresetArgs<CSharpEnumRenderer, ConstrainedEnumModel>>? = null,
    override val additionalContent: PresetHook<PresetArgs<CSharpEnumRenderer, ConstrainedEnumModel>>? = null,
    override val item: PresetHook<EnumItemPresetArgs<CSharpEnumRenderer>>? = null,
) : EnumPreset<CSharpEnumRenderer>

/** A C# preset: hooks per renderer; `null` groups are skipped. */
public data class CSharpPreset @JvmOverloads constructor(
    val classPreset: CSharpClassPreset? = null,
    val recordPreset: CSharpRecordPreset? = null,
    val enumPreset: CSharpEnumPreset? = null,
)

/** Built-in rendering; runs before the custom presets. Upstream: `CSHARP_DEFAULT_PRESET`. */
public val CSharpDefaultPreset: CSharpPreset = CSharpPreset(
    classPreset = CSharpDefaultClassPreset,
    recordPreset = CSharpDefaultRecordPreset,
    enumPreset = CSharpDefaultEnumPreset,
)
