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
import kotlin.jvm.JvmStatic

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
) : ClassPreset<JavaClassRenderer> {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: JavaClassPreset) {
        public fun self(self: PresetHook<PresetArgs<JavaClassRenderer, ConstrainedObjectModel>>?): Builder =
            apply { built = built.copy(self = self) }
        public fun additionalContent(additionalContent: PresetHook<PresetArgs<JavaClassRenderer, ConstrainedObjectModel>>?): Builder =
            apply { built = built.copy(additionalContent = additionalContent) }
        public fun ctor(ctor: PresetHook<PresetArgs<JavaClassRenderer, ConstrainedObjectModel>>?): Builder =
            apply { built = built.copy(ctor = ctor) }
        public fun property(property: PresetHook<PropertyPresetArgs<JavaClassRenderer>>?): Builder =
            apply { built = built.copy(property = property) }
        public fun getter(getter: PresetHook<PropertyPresetArgs<JavaClassRenderer>>?): Builder =
            apply { built = built.copy(getter = getter) }
        public fun setter(setter: PresetHook<PropertyPresetArgs<JavaClassRenderer>>?): Builder =
            apply { built = built.copy(setter = setter) }
        public fun build(): JavaClassPreset = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(JavaClassPreset())
    }
}

/** Hooks of `record` rendering ([JavaModelType.RECORD]). Upstream: `RecordPresetType` (+ `ctor`, which the renderer runs). */
public data class JavaRecordPreset @JvmOverloads constructor(
    override val self: PresetHook<PresetArgs<JavaRecordRenderer, ConstrainedObjectModel>>? = null,
    override val additionalContent: PresetHook<PresetArgs<JavaRecordRenderer, ConstrainedObjectModel>>? = null,
    val ctor: PresetHook<PresetArgs<JavaRecordRenderer, ConstrainedObjectModel>>? = null,
    override val property: PresetHook<PropertyPresetArgs<JavaRecordRenderer>>? = null,
) : InterfacePreset<JavaRecordRenderer> {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: JavaRecordPreset) {
        public fun self(self: PresetHook<PresetArgs<JavaRecordRenderer, ConstrainedObjectModel>>?): Builder =
            apply { built = built.copy(self = self) }
        public fun additionalContent(additionalContent: PresetHook<PresetArgs<JavaRecordRenderer, ConstrainedObjectModel>>?): Builder =
            apply { built = built.copy(additionalContent = additionalContent) }
        public fun ctor(ctor: PresetHook<PresetArgs<JavaRecordRenderer, ConstrainedObjectModel>>?): Builder =
            apply { built = built.copy(ctor = ctor) }
        public fun property(property: PresetHook<PropertyPresetArgs<JavaRecordRenderer>>?): Builder =
            apply { built = built.copy(property = property) }
        public fun build(): JavaRecordPreset = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(JavaRecordPreset())
    }
}

/** Hooks of `enum` rendering. Upstream: `EnumPresetType`. */
public data class JavaEnumPreset @JvmOverloads constructor(
    override val self: PresetHook<PresetArgs<JavaEnumRenderer, ConstrainedEnumModel>>? = null,
    override val additionalContent: PresetHook<PresetArgs<JavaEnumRenderer, ConstrainedEnumModel>>? = null,
    override val item: PresetHook<EnumItemPresetArgs<JavaEnumRenderer>>? = null,
    val ctor: PresetHook<PresetArgs<JavaEnumRenderer, ConstrainedEnumModel>>? = null,
    val getValue: PresetHook<PresetArgs<JavaEnumRenderer, ConstrainedEnumModel>>? = null,
    val fromValue: PresetHook<PresetArgs<JavaEnumRenderer, ConstrainedEnumModel>>? = null,
) : EnumPreset<JavaEnumRenderer> {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: JavaEnumPreset) {
        public fun self(self: PresetHook<PresetArgs<JavaEnumRenderer, ConstrainedEnumModel>>?): Builder =
            apply { built = built.copy(self = self) }
        public fun additionalContent(additionalContent: PresetHook<PresetArgs<JavaEnumRenderer, ConstrainedEnumModel>>?): Builder =
            apply { built = built.copy(additionalContent = additionalContent) }
        public fun item(item: PresetHook<EnumItemPresetArgs<JavaEnumRenderer>>?): Builder =
            apply { built = built.copy(item = item) }
        public fun ctor(ctor: PresetHook<PresetArgs<JavaEnumRenderer, ConstrainedEnumModel>>?): Builder =
            apply { built = built.copy(ctor = ctor) }
        public fun getValue(getValue: PresetHook<PresetArgs<JavaEnumRenderer, ConstrainedEnumModel>>?): Builder =
            apply { built = built.copy(getValue = getValue) }
        public fun fromValue(fromValue: PresetHook<PresetArgs<JavaEnumRenderer, ConstrainedEnumModel>>?): Builder =
            apply { built = built.copy(fromValue = fromValue) }
        public fun build(): JavaEnumPreset = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(JavaEnumPreset())
    }
}

/** Hooks of union `interface` rendering (unions of objects). Upstream: `UnionPresetType`. */
public data class JavaUnionPreset @JvmOverloads constructor(
    override val self: PresetHook<PresetArgs<JavaUnionRenderer, ConstrainedUnionModel>>? = null,
    override val additionalContent: PresetHook<PresetArgs<JavaUnionRenderer, ConstrainedUnionModel>>? = null,
    val discriminatorGetter: PresetHook<PresetArgs<JavaUnionRenderer, ConstrainedUnionModel>>? = null,
) : CommonPreset<JavaUnionRenderer, ConstrainedUnionModel> {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: JavaUnionPreset) {
        public fun self(self: PresetHook<PresetArgs<JavaUnionRenderer, ConstrainedUnionModel>>?): Builder =
            apply { built = built.copy(self = self) }
        public fun additionalContent(additionalContent: PresetHook<PresetArgs<JavaUnionRenderer, ConstrainedUnionModel>>?): Builder =
            apply { built = built.copy(additionalContent = additionalContent) }
        public fun discriminatorGetter(discriminatorGetter: PresetHook<PresetArgs<JavaUnionRenderer, ConstrainedUnionModel>>?): Builder =
            apply { built = built.copy(discriminatorGetter = discriminatorGetter) }
        public fun build(): JavaUnionPreset = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(JavaUnionPreset())
    }
}

/** A Java preset: hooks per renderer; `null` groups are skipped. */
public data class JavaPreset @JvmOverloads constructor(
    val classPreset: JavaClassPreset? = null,
    val recordPreset: JavaRecordPreset? = null,
    val enumPreset: JavaEnumPreset? = null,
    val unionPreset: JavaUnionPreset? = null,
) {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: JavaPreset) {
        public fun classPreset(classPreset: JavaClassPreset?): Builder =
            apply { built = built.copy(classPreset = classPreset) }
        public fun recordPreset(recordPreset: JavaRecordPreset?): Builder =
            apply { built = built.copy(recordPreset = recordPreset) }
        public fun enumPreset(enumPreset: JavaEnumPreset?): Builder =
            apply { built = built.copy(enumPreset = enumPreset) }
        public fun unionPreset(unionPreset: JavaUnionPreset?): Builder =
            apply { built = built.copy(unionPreset = unionPreset) }
        public fun build(): JavaPreset = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(JavaPreset())
    }
}

/** Built-in rendering; runs before the custom presets. Upstream: `JAVA_DEFAULT_PRESET`. */
public val JavaDefaultPreset: JavaPreset = JavaPreset(
    classPreset = JavaDefaultClassPreset,
    recordPreset = JavaDefaultRecordPreset,
    enumPreset = JavaDefaultEnumPreset,
    unionPreset = JavaDefaultUnionPreset,
)
