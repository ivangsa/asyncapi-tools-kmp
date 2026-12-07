@file:JvmName("PythonPresets")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.python

import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

// Upstream: src/generators/python/presets/PythonDataClassPreset.ts, src/generators/python/presets/PythonAttrsPreset.ts

/**
 * Preset decorating classes with `@dataclass`. Upstream: `PYTHON_DATACLASS_PRESET`.
 *
 * QUIRK Q100 (fixed): upstream interpolates the un-awaited `defaultSelf()` promise (`[object Promise]`); ours
 * renders the class.
 */
public fun pythonDataClassPreset(): PythonPreset = PythonPreset(
    classPreset = PythonClassPreset(
        self = { "from dataclasses import dataclass\n\n@dataclass\n${it.renderer.defaultSelf()}" },
    ),
)

/**
 * Preset decorating classes with `@attr.s(auto_attribs=True)`. Upstream: `PYTHON_ATTRS_PRESET`.
 *
 * QUIRK Q100 (fixed): see [pythonDataClassPreset].
 */
public fun pythonAttrsPreset(): PythonPreset = PythonPreset(
    classPreset = PythonClassPreset(
        self = { "import attr\n\n@attr.s(auto_attribs=True)\n${it.renderer.defaultSelf()}" },
    ),
)
