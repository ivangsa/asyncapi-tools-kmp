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
import kotlin.jvm.JvmStatic

// Upstream: src/generators/scala/ScalaPreset.ts. Hook groups = data classes with `null` defaults (D20);
// `class` is a Kotlin keyword: groups are named `classPreset`, `enumPreset`.

/** Hooks of `case class` rendering (the Scala renderer has no ctor/getter/setter hooks). */
public data class ScalaClassPreset @JvmOverloads constructor(
    override val self: PresetHook<PresetArgs<ScalaClassRenderer, ConstrainedObjectModel>>? = null,
    override val additionalContent: PresetHook<PresetArgs<ScalaClassRenderer, ConstrainedObjectModel>>? = null,
    val property: PresetHook<PropertyPresetArgs<ScalaClassRenderer>>? = null,
) : CommonPreset<ScalaClassRenderer, ConstrainedObjectModel> {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: ScalaClassPreset) {
        public fun self(self: PresetHook<PresetArgs<ScalaClassRenderer, ConstrainedObjectModel>>?): Builder =
            apply { built = built.copy(self = self) }
        public fun additionalContent(additionalContent: PresetHook<PresetArgs<ScalaClassRenderer, ConstrainedObjectModel>>?): Builder =
            apply { built = built.copy(additionalContent = additionalContent) }
        public fun property(property: PresetHook<PropertyPresetArgs<ScalaClassRenderer>>?): Builder =
            apply { built = built.copy(property = property) }
        public fun build(): ScalaClassPreset = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(ScalaClassPreset())
    }
}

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
) : EnumPreset<ScalaEnumRenderer> {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: ScalaEnumPreset) {
        public fun self(self: PresetHook<PresetArgs<ScalaEnumRenderer, ConstrainedEnumModel>>?): Builder =
            apply { built = built.copy(self = self) }
        public fun additionalContent(additionalContent: PresetHook<PresetArgs<ScalaEnumRenderer, ConstrainedEnumModel>>?): Builder =
            apply { built = built.copy(additionalContent = additionalContent) }
        public fun item(item: PresetHook<EnumItemPresetArgs<ScalaEnumRenderer>>?): Builder =
            apply { built = built.copy(item = item) }
        public fun fromValue(fromValue: PresetHook<PresetArgs<ScalaEnumRenderer, ConstrainedEnumModel>>?): Builder =
            apply { built = built.copy(fromValue = fromValue) }
        public fun build(): ScalaEnumPreset = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(ScalaEnumPreset())
    }
}

/** A Scala preset: hooks per renderer; `null` groups are skipped. */
public data class ScalaPreset @JvmOverloads constructor(
    val classPreset: ScalaClassPreset? = null,
    val enumPreset: ScalaEnumPreset? = null,
) {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: ScalaPreset) {
        public fun classPreset(classPreset: ScalaClassPreset?): Builder =
            apply { built = built.copy(classPreset = classPreset) }
        public fun enumPreset(enumPreset: ScalaEnumPreset?): Builder =
            apply { built = built.copy(enumPreset = enumPreset) }
        public fun build(): ScalaPreset = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(ScalaPreset())
    }
}

/** Built-in rendering; runs before the custom presets. Upstream: `SCALA_DEFAULT_PRESET`. */
public val ScalaDefaultPreset: ScalaPreset = ScalaPreset(
    classPreset = ScalaDefaultClassPreset,
    enumPreset = ScalaDefaultEnumPreset,
)
