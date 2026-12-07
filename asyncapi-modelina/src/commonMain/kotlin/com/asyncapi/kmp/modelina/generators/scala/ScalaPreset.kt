@file:JvmName("ScalaPresets")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.scala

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

// Upstream: src/generators/scala/ScalaPreset.ts. Hook groups = data classes with `null` defaults (D20);
// `class` is a Kotlin keyword: groups are named `classPreset`, `enumPreset`.

/** Hooks of `case class` rendering (the Scala renderer has no ctor/getter/setter hooks). */
public data class ScalaClassPreset @JvmOverloads constructor(
    override val self: PresetHook<PresetArgs<ScalaClassRenderer, ConstrainedObjectModel>>? = null,
    override val additionalContent: PresetHook<PresetArgs<ScalaClassRenderer, ConstrainedObjectModel>>? = null,
    val property: PresetHook<PropertyPresetArgs<ScalaClassRenderer>>? = null,
) : CommonPreset<ScalaClassRenderer, ConstrainedObjectModel>

/**
 * Hooks of `Enumeration` object rendering.
 *
 * @property fromValue content after the items (upstream: run by the renderer, no built-in preset sets it)
 */
public data class ScalaEnumPreset @JvmOverloads constructor(
    override val self: PresetHook<PresetArgs<ScalaEnumRenderer, ConstrainedEnumModel>>? = null,
    override val additionalContent: PresetHook<PresetArgs<ScalaEnumRenderer, ConstrainedEnumModel>>? = null,
    override val item: PresetHook<EnumItemPresetArgs<ScalaEnumRenderer>>? = null,
    val fromValue: PresetHook<PresetArgs<ScalaEnumRenderer, ConstrainedEnumModel>>? = null,
) : EnumPreset<ScalaEnumRenderer>

/** A Scala preset: hooks per renderer; `null` groups are skipped. */
public data class ScalaPreset @JvmOverloads constructor(
    val classPreset: ScalaClassPreset? = null,
    val enumPreset: ScalaEnumPreset? = null,
)

/** Built-in rendering; runs before the custom presets. Upstream: `SCALA_DEFAULT_PRESET`. */
public val ScalaDefaultPreset: ScalaPreset = ScalaPreset(
    classPreset = ScalaDefaultClassPreset,
    enumPreset = ScalaDefaultEnumPreset,
)
