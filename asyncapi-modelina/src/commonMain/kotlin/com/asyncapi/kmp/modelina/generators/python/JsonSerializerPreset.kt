@file:JvmName("PythonPresets")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.python

import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

// Upstream: src/generators/python/presets/JsonSerializer.ts

private val PythonJsonSerializerPreset: PythonPreset = PythonPreset(
    classPreset = PythonClassPreset(
        additionalContent = { args ->
            args.renderer.dependencyManager.addDependency("import json")
            val serializeContent = "def serialize_to_json(self):\n" +
                "  return json.dumps(self.__dict__, default=lambda o: o.__dict__, indent=2)"
            val deserializeContent = "@staticmethod\ndef deserialize_from_json(json_string):\n" +
                "  return ${args.model.name}(**json.loads(json_string))"
            args.renderer.renderBlock(listOf(args.content, serializeContent, deserializeContent), 2)
        },
    ),
)

/**
 * Preset adding JSON serialization (`serialize_to_json`) and deserialization (`deserialize_from_json`) to the
 * generated classes. Upstream: `PYTHON_JSON_SERIALIZER_PRESET`.
 */
public fun pythonJsonSerializerPreset(): PythonPreset = PythonJsonSerializerPreset
