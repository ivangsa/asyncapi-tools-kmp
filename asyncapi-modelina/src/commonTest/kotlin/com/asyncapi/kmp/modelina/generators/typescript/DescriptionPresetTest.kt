package com.asyncapi.kmp.modelina.generators.typescript

import com.asyncapi.kmp.modelina.testing.SnapFile
import com.asyncapi.kmp.modelina.testing.assertMatchesSnapshot
import com.asyncapi.kmp.modelina.testing.parseJson
import kotlin.test.Test
import kotlin.test.assertEquals

// Port of test/generators/typescript/preset/DescriptionPreset.spec.ts.
class DescriptionPresetTest {
    private val snap = SnapFile.upstream("generators/typescript/preset/__snapshots__/DescriptionPreset.spec.ts.snap")
    private val doc = """
        {
          "${'$'}id": "Test",
          "type": "object",
          "additionalProperties": true,
          "required": ["string prop"],
          "description": "Main Description",
          "properties": {
            "string prop": { "type": "string" },
            "numberProp": { "type": "number", "description": "Description", "examples": "Example" },
            "objectProp": {
              "type": "object", "${'$'}id": "NestedTest",
              "properties": { "stringProp": { "type": "string" } },
              "examples": ["Example 1", "Example 2"]
            },
            "anyProp": { "type": "object", "${'$'}id": "AnyTest", "properties": {}, "description": "AnyTest description" }
          }
        }
    """

    @Test
    fun `Description generation should render example function for model`() {
        val generator = TypeScriptGenerator(TypeScriptOptions(presets = listOf(typeScriptDescriptionPreset())))
        val models = generator.generate(parseJson(doc))
        assertEquals(2, models.size)
        assertMatchesSnapshot(snap, "Description generation should render example function for model 1", models[0].result)
        assertMatchesSnapshot(snap, "Description generation should render example function for model 2", models[1].result)
    }
}
