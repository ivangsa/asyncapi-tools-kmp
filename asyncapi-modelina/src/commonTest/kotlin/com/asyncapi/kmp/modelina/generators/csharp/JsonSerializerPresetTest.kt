package com.asyncapi.kmp.modelina.generators.csharp

import com.asyncapi.kmp.modelina.testing.SnapFile
import com.asyncapi.kmp.modelina.testing.assertMatchesSnapshot
import com.asyncapi.kmp.modelina.testing.parseJson
import kotlin.test.Test
import kotlin.test.assertEquals

// Port of test/generators/csharp/presets/JsonSerializerPreset.spec.ts.
class JsonSerializerPresetTest {
    private val snap = SnapFile.upstream("generators/csharp/presets/__snapshots__/JsonSerializerPreset.spec.ts.snap")

    @Test
    fun `should render serialize and deserialize converters`() {
        val doc = """
            {
              "${'$'}id": "Test",
              "type": "object",
              "additionalProperties": true,
              "required": ["string prop"],
              "properties": {
                "string prop": { "type": "string" },
                "const string prop": { "type": "string", "const": "abc" },
                "numberProp": { "type": "number" },
                "enumProp": { "${'$'}id": "EnumTest", "enum": ["Some enum String", true, { "test": "test" }, 2] },
                "objectProp": { "type": "object", "${'$'}id": "NestedTest", "properties": { "stringProp": { "type": "string" } } }
              },
              "patternProperties": { "^S(.?)test": { "type": "string" } }
            }
        """
        val models = CSharpGenerator(CSharpOptions(presets = listOf(csharpJsonSerializerPreset()))).generate(parseJson(doc))
        assertEquals(3, models.size)
        val key = "JSON serializer preset should render serialize and deserialize converters"
        assertMatchesSnapshot(snap, "$key 1", models[0].result)
        assertMatchesSnapshot(snap, "$key 2", models[1].result)
        assertMatchesSnapshot(snap, "$key 3", models[2].result)
    }
}
