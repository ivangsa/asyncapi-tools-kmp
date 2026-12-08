package com.asyncapi.kmp.modelina.config

/**
 * Registry of the built-in presets by name (D29).
 *
 * Canonical name = the Kotlin factory name without the language prefix and the `Preset` suffix, in kebab-case
 * (`csharpNewtonsoftSerializerPreset` -> `newtonsoft-serializer`). Names are scoped by language. Matching ignores
 * case, `-` and `_`, and upstream constant names (`TS_COMMON_PRESET`, see [aliases]) are accepted too.
 * Preset options are the properties of the preset option data class (e.g. `TsCommonPresetOptions.marshalling`).
 */
public object ModelinaPresets {
    /** Canonical preset names of [language], in a stable order; empty if it has no built-in presets (C++). */
    public fun names(language: ModelinaLanguage): List<String> = LanguageBindings.of(language).presetNames

    /** Upstream constant names accepted for [name] of [language] (e.g. `TS_COMMON_PRESET`); empty if unknown. */
    public fun aliases(language: ModelinaLanguage, name: String): List<String> =
        LanguageBindings.of(language).presetAliases(name)

    /**
     * The canonical name for [name] (canonical or alias) of [language], `null` if there is no such preset.
     */
    public fun canonicalName(language: ModelinaLanguage, name: String): String? =
        LanguageBindings.of(language).presetSpec(name)?.name
}
