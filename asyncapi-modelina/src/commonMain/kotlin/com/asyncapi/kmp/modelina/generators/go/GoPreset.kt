@file:JvmName("GoPresets")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.go

import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumValueModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectPropertyModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedUnionModel
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import com.asyncapi.kmp.modelina.render.CommonPreset
import com.asyncapi.kmp.modelina.render.PresetArgs
import com.asyncapi.kmp.modelina.render.PresetHook
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName
import kotlin.jvm.JvmOverloads

// Upstream: src/generators/go/GoPreset.ts. Hook groups = data classes with `null` defaults (D20).

/** Arguments of the struct `field` hook. Upstream: `PresetArgs & FieldArgs`. */
public class GoStructFieldPresetArgs(
    model: ConstrainedObjectModel,
    inputModel: InputMetaModel,
    renderer: GoStructRenderer,
    content: String,
    public val field: ConstrainedObjectPropertyModel,
) : PresetArgs<GoStructRenderer, ConstrainedObjectModel>(model, inputModel, renderer, content)

/** Arguments of the union `field` hook: one union member. Upstream: `PresetArgs & UnionFieldArgs`. */
public class GoUnionFieldPresetArgs(
    model: ConstrainedUnionModel,
    inputModel: InputMetaModel,
    renderer: GoUnionRenderer,
    content: String,
    public val field: ConstrainedMetaModel,
) : PresetArgs<GoUnionRenderer, ConstrainedUnionModel>(model, inputModel, renderer, content)

/** Arguments of the enum `item` hook; [index] = position of [item] in the enum. */
public class GoEnumItemPresetArgs(
    model: ConstrainedEnumModel,
    inputModel: InputMetaModel,
    renderer: GoEnumRenderer,
    content: String,
    public val item: ConstrainedEnumValueModel,
    public val index: Int,
) : PresetArgs<GoEnumRenderer, ConstrainedEnumModel>(model, inputModel, renderer, content)

/**
 * Hooks of `struct` rendering.
 *
 * @property discriminator methods marking the struct as member of its discriminated union parents
 */
public data class GoStructPreset @JvmOverloads constructor(
    override val self: PresetHook<PresetArgs<GoStructRenderer, ConstrainedObjectModel>>? = null,
    override val additionalContent: PresetHook<PresetArgs<GoStructRenderer, ConstrainedObjectModel>>? = null,
    val field: PresetHook<GoStructFieldPresetArgs>? = null,
    val discriminator: PresetHook<PresetArgs<GoStructRenderer, ConstrainedObjectModel>>? = null,
) : CommonPreset<GoStructRenderer, ConstrainedObjectModel>

/**
 * Hooks of union rendering (a struct of members, or an interface for a discriminated union of objects).
 *
 * @property discriminator method signature of the discriminated union interface
 */
public data class GoUnionPreset @JvmOverloads constructor(
    override val self: PresetHook<PresetArgs<GoUnionRenderer, ConstrainedUnionModel>>? = null,
    override val additionalContent: PresetHook<PresetArgs<GoUnionRenderer, ConstrainedUnionModel>>? = null,
    val field: PresetHook<GoUnionFieldPresetArgs>? = null,
    val discriminator: PresetHook<PresetArgs<GoUnionRenderer, ConstrainedUnionModel>>? = null,
) : CommonPreset<GoUnionRenderer, ConstrainedUnionModel>

/** Hooks of enum rendering (`uint` type + `iota` constants). */
public data class GoEnumPreset @JvmOverloads constructor(
    override val self: PresetHook<PresetArgs<GoEnumRenderer, ConstrainedEnumModel>>? = null,
    override val additionalContent: PresetHook<PresetArgs<GoEnumRenderer, ConstrainedEnumModel>>? = null,
    val item: PresetHook<GoEnumItemPresetArgs>? = null,
) : CommonPreset<GoEnumRenderer, ConstrainedEnumModel>

/** A Go preset: hooks per renderer; `null` groups are skipped. */
public data class GoPreset @JvmOverloads constructor(
    val struct: GoStructPreset? = null,
    val enum: GoEnumPreset? = null,
    val union: GoUnionPreset? = null,
)

/** Built-in rendering; runs before the custom presets. Upstream: `GO_DEFAULT_PRESET`. */
public val GoDefaultPreset: GoPreset = GoPreset(
    struct = GoDefaultStructPreset,
    enum = GoDefaultEnumPreset,
    union = GoDefaultUnionPreset,
)
