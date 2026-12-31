package com.asyncapi.kmp.modelina.config

import com.asyncapi.kmp.modelina.generators.blood.BloodAdditionalProperties
import com.asyncapi.kmp.modelina.generators.blood.BloodCompleteModelOptions
import com.asyncapi.kmp.modelina.generators.blood.BloodDependencyManager
import com.asyncapi.kmp.modelina.generators.blood.BloodGenerator
import com.asyncapi.kmp.modelina.generators.blood.BloodOptions
import com.asyncapi.kmp.modelina.generators.blood.BloodPreset
import com.asyncapi.kmp.modelina.generators.blood.bloodConstraintsPreset
import com.asyncapi.kmp.modelina.generators.blood.bloodDescriptionPreset
import com.asyncapi.kmp.modelina.generators.blood.bloodTransfusionPreset

/** Config decoders of Blood ([LanguageBindings]). In its own file: `docs/blood/README.md`. */
internal val bloodBinding = LanguageBinding<BloodOptions, BloodPreset, BloodDependencyManager, BloodCompleteModelOptions>(
    language = ModelinaLanguage.BLOOD,
    defaults = BloodOptions(),
    presets = listOf(
        PresetSpec("constraints", emptyList()) { bloodConstraintsPreset() },
        PresetSpec("description", emptyList()) { bloodDescriptionPreset() },
        PresetSpec("transfusion", emptyList()) { bloodTransfusionPreset() },
    ),
    decodeOptions = { d, r ->
        d.copy(
            indentation = r.indentation(d.indentation),
            description = r.boolean("description", d.description),
            additionalProperties = r.enum<BloodAdditionalProperties>("additionalProperties", d.additionalProperties),
            denyUnknownFields = r.boolean("denyUnknownFields", d.denyUnknownFields),
        )
    },
    withPresets = { o, presets, processor -> o.copy(presets = presets, processorOptions = processor) },
    defaultComplete = BloodCompleteModelOptions(),
    decodeComplete = { d, r -> d.copy(namespace = r.string("namespace", d.namespace)) },
    newGenerator = { BloodGenerator(it) },
    packageWriter = LanguageBinding.PackageWriter(
        write = { g, input, dir, co, writer -> (g as BloodGenerator).writeToPackage(input, dir, co, writer) },
        writeResolving = { g, input, dir, co, base -> (g as BloodGenerator).generateToPackageResolvingRefs(input, dir, co, base) },
    ),
)
