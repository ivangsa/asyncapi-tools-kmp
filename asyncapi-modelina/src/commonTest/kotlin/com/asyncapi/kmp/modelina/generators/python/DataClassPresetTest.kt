package com.asyncapi.kmp.modelina.generators.python

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// Port of test/generators/python/presets/PythonDataclassPreset.test.ts and PythonAttrsPreset.test.ts.
class DataClassPresetTest {
    private val inputModel = mapOf(
        "name" to "User",
        "properties" to mapOf("name" to mapOf("type" to "string"), "age" to mapOf("type" to "integer")),
    )

    private fun render(preset: PythonPreset) = PythonGenerator(PythonOptions(presets = listOf(preset))).generate(inputModel)[0].result

    @Test
    fun `PythonDataclassPreset should generate a class with @dataclass decorator`() {
        val result = render(pythonDataClassPreset())
        assertTrue("@dataclass" in result)
        // QUIRK Q100 (fixed): upstream renders `[object Promise]` instead of the class
        assertEquals("from dataclasses import dataclass\n\n@dataclass\n${PythonGenerator().generate(inputModel)[0].result}", result)
    }

    @Test
    fun `PythonAttrsPreset should generate a class with @attr_s decorator`() {
        val result = render(pythonAttrsPreset())
        assertTrue("@attr.s(auto_attribs=True)" in result)
        assertEquals("import attr\n\n@attr.s(auto_attribs=True)\n${PythonGenerator().generate(inputModel)[0].result}", result)
    }
}
