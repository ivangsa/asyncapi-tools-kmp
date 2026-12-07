package com.asyncapi.kmp.modelina.generators.go

import com.asyncapi.kmp.modelina.testing.SnapFile
import com.asyncapi.kmp.modelina.testing.assertMatchesSnapshot
import com.asyncapi.kmp.modelina.testing.parseJson
import kotlin.test.Test
import kotlin.test.assertEquals

// Port of test/generators/go/presets/DescriptionPreset.spec.ts.
class DescriptionPresetTest {
    private val snap = SnapFile.upstream("generators/go/presets/__snapshots__/DescriptionPreset.spec.ts.snap")
    private val generator = GoGenerator(GoOptions(presets = listOf(goDescriptionPreset())))

    @Test
    fun `should render example function for model`() {
        val doc = """
            {
              "${'$'}id": "Test",
              "type": "object",
              "additionalProperties": false,
              "required": ["string prop"],
              "description": "Main Description",
              "properties": {
                "string prop": { "type": "string" },
                "numberProp": { "type": "number", "description": "Description" },
                "objectProp": {
                  "type": "object", "additionalProperties": false, "${'$'}id": "NestedTest",
                  "properties": { "stringProp": { "type": "string", "description": "string prop" } }
                },
                "anyProp": { "type": "object", "${'$'}id": "AnyTest", "properties": {}, "description": "AnyTest description" }
              }
            }
        """
        val models = generator.generate(parseJson(doc))
        assertEquals(2, models.size)
        assertMatchesSnapshot(snap, "Description generation should render example function for model 1", models[0].result)
        assertMatchesSnapshot(snap, "Description generation should render example function for model 2", models[1].result)
    }

    // QUIRK Q91 (fixed): upstream TypeError on a non-string description
    @Test
    fun `ignores non-string descriptions`() {
        val models = generator.generate(
            parseJson("""{ "${'$'}id": "A", "type": "object", "description": 5, "additionalProperties": false, "properties": { "b": { "type": "string" } } }"""),
        )
        assertEquals("type A struct {\n  B string\n}", models[0].result)
    }
}
