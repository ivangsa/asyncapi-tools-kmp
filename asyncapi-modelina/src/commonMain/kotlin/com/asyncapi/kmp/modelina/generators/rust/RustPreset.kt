@file:JvmName("RustPresets")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.rust

import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumValueModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectPropertyModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedTupleModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedTupleValueModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedUnionModel
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import com.asyncapi.kmp.modelina.render.CommonPreset
import com.asyncapi.kmp.modelina.render.PresetArgs
import com.asyncapi.kmp.modelina.render.PresetHook
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName
import kotlin.jvm.JvmOverloads

// Upstream: src/generators/rust/RustPreset.ts. Hook groups = data classes with `null` defaults (D20); groups are
// named `structPreset`, ... (`package` is a Kotlin keyword). Hook args: `StructFieldArgs`, `TupleFieldArgs`,
// `EnumArgs`, `UnionArgs`, `PackageArgs` -> `Rust*PresetArgs`.

/** Arguments of the struct `field`/`fieldMacro` hooks. */
public class RustStructFieldPresetArgs(
    model: ConstrainedObjectModel,
    inputModel: InputMetaModel,
    renderer: RustStructRenderer,
    content: String,
    public val field: ConstrainedObjectPropertyModel,
) : PresetArgs<RustStructRenderer, ConstrainedObjectModel>(model, inputModel, renderer, content)

/** Arguments of the tuple `field` hook (upstream declares a `fieldIndex` it never passes: [field] has the index). */
public class RustTupleFieldPresetArgs(
    model: ConstrainedTupleModel,
    inputModel: InputMetaModel,
    renderer: RustTupleRenderer,
    content: String,
    public val field: ConstrainedTupleValueModel,
) : PresetArgs<RustTupleRenderer, ConstrainedTupleModel>(model, inputModel, renderer, content)

/** Arguments of the enum `item`/`itemMacro` hooks. */
public class RustEnumItemPresetArgs(
    model: ConstrainedEnumModel,
    inputModel: InputMetaModel,
    renderer: RustEnumRenderer,
    content: String,
    public val item: ConstrainedEnumValueModel,
    public val itemIndex: Int,
) : PresetArgs<RustEnumRenderer, ConstrainedEnumModel>(model, inputModel, renderer, content)

/** Arguments of the union `item`/`itemMacro` hooks: [item] = one union member. */
public class RustUnionItemPresetArgs(
    model: ConstrainedUnionModel,
    inputModel: InputMetaModel,
    renderer: RustUnionRenderer,
    content: String,
    public val item: ConstrainedMetaModel,
) : PresetArgs<RustUnionRenderer, ConstrainedUnionModel>(model, inputModel, renderer, content)

/** Arguments of the package `manifest`/`lib` hooks; the model is the support file placeholder. */
public class RustPackagePresetArgs(
    model: ConstrainedMetaModel,
    inputModel: InputMetaModel,
    renderer: RustPackageRenderer,
    content: String,
    public val packageOptions: RustPackageOptions,
) : PresetArgs<RustPackageRenderer, ConstrainedMetaModel>(model, inputModel, renderer, content)

/** Hooks of `struct` rendering (object models). */
public data class RustStructPreset @JvmOverloads constructor(
    override val self: PresetHook<PresetArgs<RustStructRenderer, ConstrainedObjectModel>>? = null,
    override val additionalContent: PresetHook<PresetArgs<RustStructRenderer, ConstrainedObjectModel>>? = null,
    val field: PresetHook<RustStructFieldPresetArgs>? = null,
    val fieldMacro: PresetHook<RustStructFieldPresetArgs>? = null,
    val structMacro: PresetHook<PresetArgs<RustStructRenderer, ConstrainedObjectModel>>? = null,
) : CommonPreset<RustStructRenderer, ConstrainedObjectModel>

/** Hooks of tuple `struct` rendering. */
public data class RustTuplePreset @JvmOverloads constructor(
    override val self: PresetHook<PresetArgs<RustTupleRenderer, ConstrainedTupleModel>>? = null,
    override val additionalContent: PresetHook<PresetArgs<RustTupleRenderer, ConstrainedTupleModel>>? = null,
    val field: PresetHook<RustTupleFieldPresetArgs>? = null,
    val structMacro: PresetHook<PresetArgs<RustTupleRenderer, ConstrainedTupleModel>>? = null,
) : CommonPreset<RustTupleRenderer, ConstrainedTupleModel>

/** Hooks of `enum` rendering (enum models). */
public data class RustEnumPreset @JvmOverloads constructor(
    override val self: PresetHook<PresetArgs<RustEnumRenderer, ConstrainedEnumModel>>? = null,
    override val additionalContent: PresetHook<PresetArgs<RustEnumRenderer, ConstrainedEnumModel>>? = null,
    val item: PresetHook<RustEnumItemPresetArgs>? = null,
    val itemMacro: PresetHook<RustEnumItemPresetArgs>? = null,
    val structMacro: PresetHook<PresetArgs<RustEnumRenderer, ConstrainedEnumModel>>? = null,
) : CommonPreset<RustEnumRenderer, ConstrainedEnumModel>

/** Hooks of union `enum` rendering. */
public data class RustUnionPreset @JvmOverloads constructor(
    override val self: PresetHook<PresetArgs<RustUnionRenderer, ConstrainedUnionModel>>? = null,
    override val additionalContent: PresetHook<PresetArgs<RustUnionRenderer, ConstrainedUnionModel>>? = null,
    val item: PresetHook<RustUnionItemPresetArgs>? = null,
    val itemMacro: PresetHook<RustUnionItemPresetArgs>? = null,
    val structMacro: PresetHook<PresetArgs<RustUnionRenderer, ConstrainedUnionModel>>? = null,
) : CommonPreset<RustUnionRenderer, ConstrainedUnionModel>

/** Hooks of the crate support files (`Cargo.toml` = [manifest], `src/lib.rs` = [lib]). */
public data class RustPackagePreset @JvmOverloads constructor(
    override val self: PresetHook<PresetArgs<RustPackageRenderer, ConstrainedMetaModel>>? = null,
    override val additionalContent: PresetHook<PresetArgs<RustPackageRenderer, ConstrainedMetaModel>>? = null,
    val manifest: PresetHook<RustPackagePresetArgs>? = null,
    val lib: PresetHook<RustPackagePresetArgs>? = null,
) : CommonPreset<RustPackageRenderer, ConstrainedMetaModel>

/** A Rust preset: hooks per renderer; `null` groups are skipped. */
public data class RustPreset @JvmOverloads constructor(
    val structPreset: RustStructPreset? = null,
    val enumPreset: RustEnumPreset? = null,
    val tuplePreset: RustTuplePreset? = null,
    val unionPreset: RustUnionPreset? = null,
    val packagePreset: RustPackagePreset? = null,
)

/** Built-in rendering; runs before the custom presets. Upstream: `RUST_DEFAULT_PRESET`. */
public val RustDefaultPreset: RustPreset = RustPreset(
    structPreset = RustDefaultStructPreset,
    enumPreset = RustDefaultEnumPreset,
    tuplePreset = RustDefaultTuplePreset,
    unionPreset = RustDefaultUnionPreset,
    packagePreset = RustDefaultPackagePreset,
)
