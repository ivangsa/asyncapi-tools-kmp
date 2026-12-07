package com.asyncapi.kmp.modelina.generators.python

import com.asyncapi.kmp.modelina.testing.SnapFile
import com.asyncapi.kmp.modelina.testing.assertMatchesSnapshot
import com.asyncapi.kmp.modelina.testing.parseJson
import kotlin.test.Test
import kotlin.test.assertEquals

// Port of test/generators/python/presets/JsonSerializer.spec.ts.
class JsonSerializerPresetTest {
    private val snap = SnapFile.upstream("generators/python/presets/__snapshots__/JsonSerializer.spec.ts.snap")
    private val generator = PythonGenerator(PythonOptions(presets = listOf(pythonJsonSerializerPreset())))

    @Test
    fun `should render serializer and deserializer for class`() {
        val models = generator.generate(
            parseJson("""{ "${'$'}id": "Test", "type": "object", "properties": { "prop": { "type": "string" } } }"""),
        )
        assertEquals(1, models.size)
        assertMatchesSnapshot(snap, "PYTHON_JSON_SERIALIZER_PRESET should render serializer and deserializer for class 1", models[0].result)
        assertEquals(listOf("from __future__ import annotations", "import json", "from typing import Any, Dict"), models[0].dependencies)
    }
}
