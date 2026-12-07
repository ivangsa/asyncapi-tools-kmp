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
import kotlin.jvm.JvmStatic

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
) : CommonPreset<RustStructRenderer, ConstrainedObjectModel> {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: RustStructPreset) {
        public fun self(self: PresetHook<PresetArgs<RustStructRenderer, ConstrainedObjectModel>>?): Builder =
            apply { built = built.copy(self = self) }
        public fun additionalContent(additionalContent: PresetHook<PresetArgs<RustStructRenderer, ConstrainedObjectModel>>?): Builder =
            apply { built = built.copy(additionalContent = additionalContent) }
        public fun field(field: PresetHook<RustStructFieldPresetArgs>?): Builder =
            apply { built = built.copy(field = field) }
        public fun fieldMacro(fieldMacro: PresetHook<RustStructFieldPresetArgs>?): Builder =
            apply { built = built.copy(fieldMacro = fieldMacro) }
        public fun structMacro(structMacro: PresetHook<PresetArgs<RustStructRenderer, ConstrainedObjectModel>>?): Builder =
            apply { built = built.copy(structMacro = structMacro) }
        public fun build(): RustStructPreset = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(RustStructPreset())
    }
}

/** Hooks of tuple `struct` rendering. */
public data class RustTuplePreset @JvmOverloads constructor(
    override val self: PresetHook<PresetArgs<RustTupleRenderer, ConstrainedTupleModel>>? = null,
    override val additionalContent: PresetHook<PresetArgs<RustTupleRenderer, ConstrainedTupleModel>>? = null,
    val field: PresetHook<RustTupleFieldPresetArgs>? = null,
    val structMacro: PresetHook<PresetArgs<RustTupleRenderer, ConstrainedTupleModel>>? = null,
) : CommonPreset<RustTupleRenderer, ConstrainedTupleModel> {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: RustTuplePreset) {
        public fun self(self: PresetHook<PresetArgs<RustTupleRenderer, ConstrainedTupleModel>>?): Builder =
            apply { built = built.copy(self = self) }
        public fun additionalContent(additionalContent: PresetHook<PresetArgs<RustTupleRenderer, ConstrainedTupleModel>>?): Builder =
            apply { built = built.copy(additionalContent = additionalContent) }
        public fun field(field: PresetHook<RustTupleFieldPresetArgs>?): Builder =
            apply { built = built.copy(field = field) }
        public fun structMacro(structMacro: PresetHook<PresetArgs<RustTupleRenderer, ConstrainedTupleModel>>?): Builder =
            apply { built = built.copy(structMacro = structMacro) }
        public fun build(): RustTuplePreset = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(RustTuplePreset())
    }
}

/** Hooks of `enum` rendering (enum models). */
public data class RustEnumPreset @JvmOverloads constructor(
    override val self: PresetHook<PresetArgs<RustEnumRenderer, ConstrainedEnumModel>>? = null,
    override val additionalContent: PresetHook<PresetArgs<RustEnumRenderer, ConstrainedEnumModel>>? = null,
    val item: PresetHook<RustEnumItemPresetArgs>? = null,
    val itemMacro: PresetHook<RustEnumItemPresetArgs>? = null,
    val structMacro: PresetHook<PresetArgs<RustEnumRenderer, ConstrainedEnumModel>>? = null,
) : CommonPreset<RustEnumRenderer, ConstrainedEnumModel> {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: RustEnumPreset) {
        public fun self(self: PresetHook<PresetArgs<RustEnumRenderer, ConstrainedEnumModel>>?): Builder =
            apply { built = built.copy(self = self) }
        public fun additionalContent(additionalContent: PresetHook<PresetArgs<RustEnumRenderer, ConstrainedEnumModel>>?): Builder =
            apply { built = built.copy(additionalContent = additionalContent) }
        public fun item(item: PresetHook<RustEnumItemPresetArgs>?): Builder = apply { built = built.copy(item = item) }
        public fun itemMacro(itemMacro: PresetHook<RustEnumItemPresetArgs>?): Builder =
            apply { built = built.copy(itemMacro = itemMacro) }
        public fun structMacro(structMacro: PresetHook<PresetArgs<RustEnumRenderer, ConstrainedEnumModel>>?): Builder =
            apply { built = built.copy(structMacro = structMacro) }
        public fun build(): RustEnumPreset = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(RustEnumPreset())
    }
}

/** Hooks of union `enum` rendering. */
public data class RustUnionPreset @JvmOverloads constructor(
    override val self: PresetHook<PresetArgs<RustUnionRenderer, ConstrainedUnionModel>>? = null,
    override val additionalContent: PresetHook<PresetArgs<RustUnionRenderer, ConstrainedUnionModel>>? = null,
    val item: PresetHook<RustUnionItemPresetArgs>? = null,
    val itemMacro: PresetHook<RustUnionItemPresetArgs>? = null,
    val structMacro: PresetHook<PresetArgs<RustUnionRenderer, ConstrainedUnionModel>>? = null,
) : CommonPreset<RustUnionRenderer, ConstrainedUnionModel> {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: RustUnionPreset) {
        public fun self(self: PresetHook<PresetArgs<RustUnionRenderer, ConstrainedUnionModel>>?): Builder =
            apply { built = built.copy(self = self) }
        public fun additionalContent(additionalContent: PresetHook<PresetArgs<RustUnionRenderer, ConstrainedUnionModel>>?): Builder =
            apply { built = built.copy(additionalContent = additionalContent) }
        public fun item(item: PresetHook<RustUnionItemPresetArgs>?): Builder = apply { built = built.copy(item = item) }
        public fun itemMacro(itemMacro: PresetHook<RustUnionItemPresetArgs>?): Builder =
            apply { built = built.copy(itemMacro = itemMacro) }
        public fun structMacro(structMacro: PresetHook<PresetArgs<RustUnionRenderer, ConstrainedUnionModel>>?): Builder =
            apply { built = built.copy(structMacro = structMacro) }
        public fun build(): RustUnionPreset = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(RustUnionPreset())
    }
}

/** Hooks of the crate support files (`Cargo.toml` = [manifest], `src/lib.rs` = [lib]). */
public data class RustPackagePreset @JvmOverloads constructor(
    override val self: PresetHook<PresetArgs<RustPackageRenderer, ConstrainedMetaModel>>? = null,
    override val additionalContent: PresetHook<PresetArgs<RustPackageRenderer, ConstrainedMetaModel>>? = null,
    val manifest: PresetHook<RustPackagePresetArgs>? = null,
    val lib: PresetHook<RustPackagePresetArgs>? = null,
) : CommonPreset<RustPackageRenderer, ConstrainedMetaModel> {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: RustPackagePreset) {
        public fun self(self: PresetHook<PresetArgs<RustPackageRenderer, ConstrainedMetaModel>>?): Builder =
            apply { built = built.copy(self = self) }
        public fun additionalContent(additionalContent: PresetHook<PresetArgs<RustPackageRenderer, ConstrainedMetaModel>>?): Builder =
            apply { built = built.copy(additionalContent = additionalContent) }
        public fun manifest(manifest: PresetHook<RustPackagePresetArgs>?): Builder =
            apply { built = built.copy(manifest = manifest) }
        public fun lib(lib: PresetHook<RustPackagePresetArgs>?): Builder = apply { built = built.copy(lib = lib) }
        public fun build(): RustPackagePreset = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(RustPackagePreset())
    }
}

/** A Rust preset: hooks per renderer; `null` groups are skipped. */
public data class RustPreset @JvmOverloads constructor(
    val structPreset: RustStructPreset? = null,
    val enumPreset: RustEnumPreset? = null,
    val tuplePreset: RustTuplePreset? = null,
    val unionPreset: RustUnionPreset? = null,
    val packagePreset: RustPackagePreset? = null,
) {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: RustPreset) {
        public fun structPreset(structPreset: RustStructPreset?): Builder =
            apply { built = built.copy(structPreset = structPreset) }
        public fun enumPreset(enumPreset: RustEnumPreset?): Builder =
            apply { built = built.copy(enumPreset = enumPreset) }
        public fun tuplePreset(tuplePreset: RustTuplePreset?): Builder =
            apply { built = built.copy(tuplePreset = tuplePreset) }
        public fun unionPreset(unionPreset: RustUnionPreset?): Builder =
            apply { built = built.copy(unionPreset = unionPreset) }
        public fun packagePreset(packagePreset: RustPackagePreset?): Builder =
            apply { built = built.copy(packagePreset = packagePreset) }
        public fun build(): RustPreset = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(RustPreset())
    }
}

/** Built-in rendering; runs before the custom presets. Upstream: `RUST_DEFAULT_PRESET`. */
public val RustDefaultPreset: RustPreset = RustPreset(
    structPreset = RustDefaultStructPreset,
    enumPreset = RustDefaultEnumPreset,
    tuplePreset = RustDefaultTuplePreset,
    unionPreset = RustDefaultUnionPreset,
    packagePreset = RustDefaultPackagePreset,
)
