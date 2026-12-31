@file:JvmName("BloodPresets")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.blood

import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumValueModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectPropertyModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedTupleModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedUnionModel
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import com.asyncapi.kmp.modelina.render.CommonPreset
import com.asyncapi.kmp.modelina.render.PresetArgs
import com.asyncapi.kmp.modelina.render.PresetHook
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName
import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic

/** Arguments of the struct `field` hook: the content is the whole field, attribute and comma included. */
public class BloodFieldPresetArgs(
    model: ConstrainedObjectModel,
    inputModel: InputMetaModel,
    renderer: BloodStructRenderer,
    content: String,
    public val field: ConstrainedObjectPropertyModel,
) : PresetArgs<BloodStructRenderer, ConstrainedObjectModel>(model, inputModel, renderer, content)

/** Arguments of the enum `item` hook. */
public class BloodEnumItemPresetArgs(
    model: ConstrainedEnumModel,
    inputModel: InputMetaModel,
    renderer: BloodEnumRenderer,
    content: String,
    public val item: ConstrainedEnumValueModel,
) : PresetArgs<BloodEnumRenderer, ConstrainedEnumModel>(model, inputModel, renderer, content)

/** Hooks of struct (object models) rendering. `derive` has the names inside `@derive(...)`. */
public data class BloodStructPreset @JvmOverloads constructor(
    override val self: PresetHook<PresetArgs<BloodStructRenderer, ConstrainedObjectModel>>? = null,
    override val additionalContent: PresetHook<PresetArgs<BloodStructRenderer, ConstrainedObjectModel>>? = null,
    val derive: PresetHook<PresetArgs<BloodStructRenderer, ConstrainedObjectModel>>? = null,
    val field: PresetHook<BloodFieldPresetArgs>? = null,
) : CommonPreset<BloodStructRenderer, ConstrainedObjectModel> {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: BloodStructPreset) {
        public fun self(self: PresetHook<PresetArgs<BloodStructRenderer, ConstrainedObjectModel>>?): Builder =
            apply { built = built.copy(self = self) }
        public fun additionalContent(additionalContent: PresetHook<PresetArgs<BloodStructRenderer, ConstrainedObjectModel>>?): Builder =
            apply { built = built.copy(additionalContent = additionalContent) }
        public fun derive(derive: PresetHook<PresetArgs<BloodStructRenderer, ConstrainedObjectModel>>?): Builder =
            apply { built = built.copy(derive = derive) }
        public fun field(field: PresetHook<BloodFieldPresetArgs>?): Builder =
            apply { built = built.copy(field = field) }
        public fun build(): BloodStructPreset = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(BloodStructPreset())
    }
}

/** Hooks of enum (enum models) rendering. `derive` has the names inside `@derive(...)`. */
public data class BloodEnumPreset @JvmOverloads constructor(
    override val self: PresetHook<PresetArgs<BloodEnumRenderer, ConstrainedEnumModel>>? = null,
    override val additionalContent: PresetHook<PresetArgs<BloodEnumRenderer, ConstrainedEnumModel>>? = null,
    val derive: PresetHook<PresetArgs<BloodEnumRenderer, ConstrainedEnumModel>>? = null,
    val item: PresetHook<BloodEnumItemPresetArgs>? = null,
) : CommonPreset<BloodEnumRenderer, ConstrainedEnumModel> {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: BloodEnumPreset) {
        public fun self(self: PresetHook<PresetArgs<BloodEnumRenderer, ConstrainedEnumModel>>?): Builder =
            apply { built = built.copy(self = self) }
        public fun additionalContent(additionalContent: PresetHook<PresetArgs<BloodEnumRenderer, ConstrainedEnumModel>>?): Builder =
            apply { built = built.copy(additionalContent = additionalContent) }
        public fun derive(derive: PresetHook<PresetArgs<BloodEnumRenderer, ConstrainedEnumModel>>?): Builder =
            apply { built = built.copy(derive = derive) }
        public fun item(item: PresetHook<BloodEnumItemPresetArgs>?): Builder =
            apply { built = built.copy(item = item) }
        public fun build(): BloodEnumPreset = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(BloodEnumPreset())
    }
}

/** Hooks of tuple struct rendering. `derive` has the names inside `@derive(...)`. */
public data class BloodTuplePreset @JvmOverloads constructor(
    override val self: PresetHook<PresetArgs<BloodTupleRenderer, ConstrainedTupleModel>>? = null,
    override val additionalContent: PresetHook<PresetArgs<BloodTupleRenderer, ConstrainedTupleModel>>? = null,
    val derive: PresetHook<PresetArgs<BloodTupleRenderer, ConstrainedTupleModel>>? = null,
) : CommonPreset<BloodTupleRenderer, ConstrainedTupleModel> {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: BloodTuplePreset) {
        public fun self(self: PresetHook<PresetArgs<BloodTupleRenderer, ConstrainedTupleModel>>?): Builder =
            apply { built = built.copy(self = self) }
        public fun additionalContent(additionalContent: PresetHook<PresetArgs<BloodTupleRenderer, ConstrainedTupleModel>>?): Builder =
            apply { built = built.copy(additionalContent = additionalContent) }
        public fun derive(derive: PresetHook<PresetArgs<BloodTupleRenderer, ConstrainedTupleModel>>?): Builder =
            apply { built = built.copy(derive = derive) }
        public fun build(): BloodTuplePreset = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(BloodTuplePreset())
    }
}

/** Hooks of union enum rendering. `derive` has the names inside `@derive(...)`. */
public data class BloodUnionPreset @JvmOverloads constructor(
    override val self: PresetHook<PresetArgs<BloodUnionRenderer, ConstrainedUnionModel>>? = null,
    override val additionalContent: PresetHook<PresetArgs<BloodUnionRenderer, ConstrainedUnionModel>>? = null,
    val derive: PresetHook<PresetArgs<BloodUnionRenderer, ConstrainedUnionModel>>? = null,
) : CommonPreset<BloodUnionRenderer, ConstrainedUnionModel> {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: BloodUnionPreset) {
        public fun self(self: PresetHook<PresetArgs<BloodUnionRenderer, ConstrainedUnionModel>>?): Builder =
            apply { built = built.copy(self = self) }
        public fun additionalContent(additionalContent: PresetHook<PresetArgs<BloodUnionRenderer, ConstrainedUnionModel>>?): Builder =
            apply { built = built.copy(additionalContent = additionalContent) }
        public fun derive(derive: PresetHook<PresetArgs<BloodUnionRenderer, ConstrainedUnionModel>>?): Builder =
            apply { built = built.copy(derive = derive) }
        public fun build(): BloodUnionPreset = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(BloodUnionPreset())
    }
}

/** A Blood preset: hooks per renderer; `null` groups are skipped. */
public data class BloodPreset @JvmOverloads constructor(
    val structPreset: BloodStructPreset? = null,
    val enumPreset: BloodEnumPreset? = null,
    val tuplePreset: BloodTuplePreset? = null,
    val unionPreset: BloodUnionPreset? = null,
) {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: BloodPreset) {
        public fun structPreset(structPreset: BloodStructPreset?): Builder =
            apply { built = built.copy(structPreset = structPreset) }
        public fun enumPreset(enumPreset: BloodEnumPreset?): Builder =
            apply { built = built.copy(enumPreset = enumPreset) }
        public fun tuplePreset(tuplePreset: BloodTuplePreset?): Builder =
            apply { built = built.copy(tuplePreset = tuplePreset) }
        public fun unionPreset(unionPreset: BloodUnionPreset?): Builder =
            apply { built = built.copy(unionPreset = unionPreset) }
        public fun build(): BloodPreset = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(BloodPreset())
    }
}

/** Built-in rendering; runs before the other presets. */
public val BloodDefaultPreset: BloodPreset = BloodPreset(
    structPreset = BloodDefaultStructPreset,
    enumPreset = BloodDefaultEnumPreset,
    tuplePreset = BloodDefaultTuplePreset,
    unionPreset = BloodDefaultUnionPreset,
)
