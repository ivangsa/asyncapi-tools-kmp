package com.asyncapi.kmp.modelina.generators.javascript

import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.render.ClassPreset
import com.asyncapi.kmp.modelina.render.PresetArgs
import com.asyncapi.kmp.modelina.render.PresetHook
import com.asyncapi.kmp.modelina.render.PropertyPresetArgs

// Upstream: src/generators/javascript/JavaScriptPreset.ts. Hook groups = data classes with `null` defaults (D20);
// `class` is a Kotlin keyword: the group is named `classPreset`.

/** Hooks of `class` rendering. */
public data class JsClassPreset(
    override val self: PresetHook<PresetArgs<JsClassRenderer, ConstrainedObjectModel>>? = null,
    override val additionalContent: PresetHook<PresetArgs<JsClassRenderer, ConstrainedObjectModel>>? = null,
    override val ctor: PresetHook<PresetArgs<JsClassRenderer, ConstrainedObjectModel>>? = null,
    override val property: PresetHook<PropertyPresetArgs<JsClassRenderer>>? = null,
    override val getter: PresetHook<PropertyPresetArgs<JsClassRenderer>>? = null,
    override val setter: PresetHook<PropertyPresetArgs<JsClassRenderer>>? = null,
) : ClassPreset<JsClassRenderer>

/** A JavaScript preset: hooks per renderer; `null` groups are skipped. */
public data class JavaScriptPreset(
    val classPreset: JsClassPreset? = null,
)

/** Built-in rendering; runs before the custom presets. Upstream: `JS_DEFAULT_PRESET`. */
public val JavaScriptDefaultPreset: JavaScriptPreset = JavaScriptPreset(classPreset = JsDefaultClassPreset)
