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
import kotlin.jvm.JvmStatic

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
) : CommonPreset<GoStructRenderer, ConstrainedObjectModel> {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: GoStructPreset) {
        public fun self(self: PresetHook<PresetArgs<GoStructRenderer, ConstrainedObjectModel>>?): Builder =
            apply { built = built.copy(self = self) }
        public fun additionalContent(additionalContent: PresetHook<PresetArgs<GoStructRenderer, ConstrainedObjectModel>>?): Builder =
            apply { built = built.copy(additionalContent = additionalContent) }
        public fun field(field: PresetHook<GoStructFieldPresetArgs>?): Builder =
            apply { built = built.copy(field = field) }
        public fun discriminator(discriminator: PresetHook<PresetArgs<GoStructRenderer, ConstrainedObjectModel>>?): Builder =
            apply { built = built.copy(discriminator = discriminator) }
        public fun build(): GoStructPreset = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(GoStructPreset())
    }
}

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
) : CommonPreset<GoUnionRenderer, ConstrainedUnionModel> {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: GoUnionPreset) {
        public fun self(self: PresetHook<PresetArgs<GoUnionRenderer, ConstrainedUnionModel>>?): Builder =
            apply { built = built.copy(self = self) }
        public fun additionalContent(additionalContent: PresetHook<PresetArgs<GoUnionRenderer, ConstrainedUnionModel>>?): Builder =
            apply { built = built.copy(additionalContent = additionalContent) }
        public fun field(field: PresetHook<GoUnionFieldPresetArgs>?): Builder =
            apply { built = built.copy(field = field) }
        public fun discriminator(discriminator: PresetHook<PresetArgs<GoUnionRenderer, ConstrainedUnionModel>>?): Builder =
            apply { built = built.copy(discriminator = discriminator) }
        public fun build(): GoUnionPreset = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(GoUnionPreset())
    }
}

/** Hooks of enum rendering (`uint` type + `iota` constants). */
public data class GoEnumPreset @JvmOverloads constructor(
    override val self: PresetHook<PresetArgs<GoEnumRenderer, ConstrainedEnumModel>>? = null,
    override val additionalContent: PresetHook<PresetArgs<GoEnumRenderer, ConstrainedEnumModel>>? = null,
    val item: PresetHook<GoEnumItemPresetArgs>? = null,
) : CommonPreset<GoEnumRenderer, ConstrainedEnumModel> {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: GoEnumPreset) {
        public fun self(self: PresetHook<PresetArgs<GoEnumRenderer, ConstrainedEnumModel>>?): Builder =
            apply { built = built.copy(self = self) }
        public fun additionalContent(additionalContent: PresetHook<PresetArgs<GoEnumRenderer, ConstrainedEnumModel>>?): Builder =
            apply { built = built.copy(additionalContent = additionalContent) }
        public fun item(item: PresetHook<GoEnumItemPresetArgs>?): Builder = apply { built = built.copy(item = item) }
        public fun build(): GoEnumPreset = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(GoEnumPreset())
    }
}

/** A Go preset: hooks per renderer; `null` groups are skipped. */
public data class GoPreset @JvmOverloads constructor(
    val struct: GoStructPreset? = null,
    val enum: GoEnumPreset? = null,
    val union: GoUnionPreset? = null,
) {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: GoPreset) {
        public fun struct(struct: GoStructPreset?): Builder = apply { built = built.copy(struct = struct) }
        /** `enum` is a Java keyword: `enumPreset(...)` from Java. */
        @JvmName("enumPreset")
        public fun enum(enum: GoEnumPreset?): Builder = apply { built = built.copy(enum = enum) }
        public fun union(union: GoUnionPreset?): Builder = apply { built = built.copy(union = union) }
        public fun build(): GoPreset = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(GoPreset())
    }
}

/** Built-in rendering; runs before the custom presets. Upstream: `GO_DEFAULT_PRESET`. */
public val GoDefaultPreset: GoPreset = GoPreset(
    struct = GoDefaultStructPreset,
    enum = GoDefaultEnumPreset,
    union = GoDefaultUnionPreset,
)
