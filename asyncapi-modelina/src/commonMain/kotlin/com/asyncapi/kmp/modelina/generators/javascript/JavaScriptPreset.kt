@file:JvmName("JavaScriptPresets")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.javascript

import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.render.ClassPreset
import com.asyncapi.kmp.modelina.render.PresetArgs
import com.asyncapi.kmp.modelina.render.PresetHook
import com.asyncapi.kmp.modelina.render.PropertyPresetArgs
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName
import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic

// Upstream: src/generators/javascript/JavaScriptPreset.ts. Hook groups = data classes with `null` defaults (D20);
// `class` is a Kotlin keyword: the group is named `classPreset`.

/** Hooks of `class` rendering. */
public data class JsClassPreset @JvmOverloads constructor(
    override val self: PresetHook<PresetArgs<JsClassRenderer, ConstrainedObjectModel>>? = null,
    override val additionalContent: PresetHook<PresetArgs<JsClassRenderer, ConstrainedObjectModel>>? = null,
    override val ctor: PresetHook<PresetArgs<JsClassRenderer, ConstrainedObjectModel>>? = null,
    override val property: PresetHook<PropertyPresetArgs<JsClassRenderer>>? = null,
    override val getter: PresetHook<PropertyPresetArgs<JsClassRenderer>>? = null,
    override val setter: PresetHook<PropertyPresetArgs<JsClassRenderer>>? = null,
) : ClassPreset<JsClassRenderer> {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: JsClassPreset) {
        public fun self(self: PresetHook<PresetArgs<JsClassRenderer, ConstrainedObjectModel>>?): Builder =
            apply { built = built.copy(self = self) }
        public fun additionalContent(additionalContent: PresetHook<PresetArgs<JsClassRenderer, ConstrainedObjectModel>>?): Builder =
            apply { built = built.copy(additionalContent = additionalContent) }
        public fun ctor(ctor: PresetHook<PresetArgs<JsClassRenderer, ConstrainedObjectModel>>?): Builder =
            apply { built = built.copy(ctor = ctor) }
        public fun property(property: PresetHook<PropertyPresetArgs<JsClassRenderer>>?): Builder =
            apply { built = built.copy(property = property) }
        public fun getter(getter: PresetHook<PropertyPresetArgs<JsClassRenderer>>?): Builder =
            apply { built = built.copy(getter = getter) }
        public fun setter(setter: PresetHook<PropertyPresetArgs<JsClassRenderer>>?): Builder =
            apply { built = built.copy(setter = setter) }
        public fun build(): JsClassPreset = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(JsClassPreset())
    }
}

/** A JavaScript preset: hooks per renderer; `null` groups are skipped. */
public data class JavaScriptPreset @JvmOverloads constructor(
    val classPreset: JsClassPreset? = null,
)

/** Built-in rendering; runs before the custom presets. Upstream: `JS_DEFAULT_PRESET`. */
public val JavaScriptDefaultPreset: JavaScriptPreset = JavaScriptPreset(classPreset = JsDefaultClassPreset)
