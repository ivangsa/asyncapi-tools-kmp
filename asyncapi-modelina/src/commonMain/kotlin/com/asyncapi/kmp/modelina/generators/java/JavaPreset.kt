@file:JvmName("JavaPresets")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.java

import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedUnionModel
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

// Upstream: src/generators/java/JavaPreset.ts. Hook groups = data classes with `null` defaults (D20);
// `class`/`enum` are Kotlin keywords: groups are named `classPreset`, `enumPreset`, ...

/** Hooks of `class` rendering ([JavaModelType.CLASS]). */
public data class JavaClassPreset @JvmOverloads constructor(
    override val self: PresetHook<PresetArgs<JavaClassRenderer, ConstrainedObjectModel>>? = null,
    override val additionalContent: PresetHook<PresetArgs<JavaClassRenderer, ConstrainedObjectModel>>? = null,
    override val ctor: PresetHook<PresetArgs<JavaClassRenderer, ConstrainedObjectModel>>? = null,
    override val property: PresetHook<PropertyPresetArgs<JavaClassRenderer>>? = null,
    override val getter: PresetHook<PropertyPresetArgs<JavaClassRenderer>>? = null,
    override val setter: PresetHook<PropertyPresetArgs<JavaClassRenderer>>? = null,
) : ClassPreset<JavaClassRenderer>

/** Hooks of `record` rendering ([JavaModelType.RECORD]). Upstream: `RecordPresetType` (+ `ctor`, which the renderer runs). */
public data class JavaRecordPreset @JvmOverloads constructor(
    override val self: PresetHook<PresetArgs<JavaRecordRenderer, ConstrainedObjectModel>>? = null,
    override val additionalContent: PresetHook<PresetArgs<JavaRecordRenderer, ConstrainedObjectModel>>? = null,
    val ctor: PresetHook<PresetArgs<JavaRecordRenderer, ConstrainedObjectModel>>? = null,
    override val property: PresetHook<PropertyPresetArgs<JavaRecordRenderer>>? = null,
) : InterfacePreset<JavaRecordRenderer>

/** Hooks of `enum` rendering. Upstream: `EnumPresetType`. */
public data class JavaEnumPreset @JvmOverloads constructor(
    override val self: PresetHook<PresetArgs<JavaEnumRenderer, ConstrainedEnumModel>>? = null,
    override val additionalContent: PresetHook<PresetArgs<JavaEnumRenderer, ConstrainedEnumModel>>? = null,
    override val item: PresetHook<EnumItemPresetArgs<JavaEnumRenderer>>? = null,
    val ctor: PresetHook<PresetArgs<JavaEnumRenderer, ConstrainedEnumModel>>? = null,
    val getValue: PresetHook<PresetArgs<JavaEnumRenderer, ConstrainedEnumModel>>? = null,
    val fromValue: PresetHook<PresetArgs<JavaEnumRenderer, ConstrainedEnumModel>>? = null,
) : EnumPreset<JavaEnumRenderer>

/** Hooks of union `interface` rendering (unions of objects). Upstream: `UnionPresetType`. */
public data class JavaUnionPreset @JvmOverloads constructor(
    override val self: PresetHook<PresetArgs<JavaUnionRenderer, ConstrainedUnionModel>>? = null,
    override val additionalContent: PresetHook<PresetArgs<JavaUnionRenderer, ConstrainedUnionModel>>? = null,
    val discriminatorGetter: PresetHook<PresetArgs<JavaUnionRenderer, ConstrainedUnionModel>>? = null,
) : CommonPreset<JavaUnionRenderer, ConstrainedUnionModel>

/** A Java preset: hooks per renderer; `null` groups are skipped. */
public data class JavaPreset @JvmOverloads constructor(
    val classPreset: JavaClassPreset? = null,
    val recordPreset: JavaRecordPreset? = null,
    val enumPreset: JavaEnumPreset? = null,
    val unionPreset: JavaUnionPreset? = null,
)

/** Built-in rendering; runs before the custom presets. Upstream: `JAVA_DEFAULT_PRESET`. */
public val JavaDefaultPreset: JavaPreset = JavaPreset(
    classPreset = JavaDefaultClassPreset,
    recordPreset = JavaDefaultRecordPreset,
    enumPreset = JavaDefaultEnumPreset,
    unionPreset = JavaDefaultUnionPreset,
)
