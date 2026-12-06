package com.asyncapi.kmp.modelina.render

import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumValueModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectPropertyModel
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel

// Upstream: src/models/Preset.ts. Hooks are sync `fun interface`s returning String (D8). No `options` arg:
// presets with options are factory functions capturing them; generator options via `renderer.options` (D21).
// `PresetWithOptions`/`Presets` and `utils/guards.ts` (`isPresetWithOptions`) dropped; unused `PropertyType` dropped.

/**
 * One preset hook. Presets run in order (default preset first); each hook gets the content rendered so far in
 * [PresetArgs.content] and returns the new content (return it unchanged to keep it, `""` to clear it).
 */
public fun interface PresetHook<in A> {
    public fun render(args: A): String
}

/** Arguments of every hook. [R] = the renderer running the hook. */
public open class PresetArgs<out R, out M : ConstrainedMetaModel>(
    public val model: M,
    public val inputModel: InputMetaModel,
    public val renderer: R,
    /** Output of the previous presets for this hook (`""` for the first one). */
    public val content: String,
)

/** Arguments of property hooks (`property`, `getter`, `setter`). */
public class PropertyPresetArgs<out R>(
    model: ConstrainedObjectModel,
    inputModel: InputMetaModel,
    renderer: R,
    content: String,
    public val property: ConstrainedObjectPropertyModel,
) : PresetArgs<R, ConstrainedObjectModel>(model, inputModel, renderer, content)

/** Arguments of the enum `item` hook. */
public class EnumItemPresetArgs<out R>(
    model: ConstrainedEnumModel,
    inputModel: InputMetaModel,
    renderer: R,
    content: String,
    public val item: ConstrainedEnumValueModel,
) : PresetArgs<R, ConstrainedEnumModel>(model, inputModel, renderer, content)

/** Hooks every preset group has. Languages implement the groups as data classes with `null` defaults. */
public interface CommonPreset<R, M : ConstrainedMetaModel> {
    public val self: PresetHook<PresetArgs<R, M>>?
    public val additionalContent: PresetHook<PresetArgs<R, M>>?
}

public interface ClassPreset<R> : CommonPreset<R, ConstrainedObjectModel> {
    public val ctor: PresetHook<PresetArgs<R, ConstrainedObjectModel>>?
    public val property: PresetHook<PropertyPresetArgs<R>>?
    public val getter: PresetHook<PropertyPresetArgs<R>>?
    public val setter: PresetHook<PropertyPresetArgs<R>>?
}

public interface InterfacePreset<R> : CommonPreset<R, ConstrainedObjectModel> {
    public val property: PresetHook<PropertyPresetArgs<R>>?
}

public interface EnumPreset<R> : CommonPreset<R, ConstrainedEnumModel> {
    public val item: PresetHook<EnumItemPresetArgs<R>>?
}
