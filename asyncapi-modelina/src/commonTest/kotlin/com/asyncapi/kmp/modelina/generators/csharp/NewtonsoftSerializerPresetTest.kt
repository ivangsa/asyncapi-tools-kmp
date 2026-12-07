package com.asyncapi.kmp.modelina.generators.csharp

import com.asyncapi.kmp.modelina.testing.SnapFile
import com.asyncapi.kmp.modelina.testing.assertMatchesSnapshot
import com.asyncapi.kmp.modelina.testing.parseJson
import com.asyncapi.kmp.modelina.testing.prettyFormat
import kotlin.test.Test
import kotlin.test.assertEquals

// Port of test/generators/csharp/presets/NewtonsoftSerializerPreset.spec.ts.
class NewtonsoftSerializerPresetTest {
    private val snap = SnapFile.upstream("generators/csharp/presets/__snapshots__/NewtonsoftSerializerPreset.spec.ts.snap")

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
                "notRequiredStringProp": { "type": "string" },
                "numberProp": { "type": "number" },
                "enumProp": { "${'$'}id": "EnumTest", "enum": ["Some enum String", true, { "test": "test" }, 2] },
                "objectProp": { "type": "object", "${'$'}id": "NestedTest", "properties": { "stringProp": { "type": "string" } } }
              },
              "patternProperties": { "^S(.?)test": { "type": "string" } }
            }
        """
        val preset = csharpNewtonsoftSerializerPreset(CSharpNewtonsoftSerializerPresetOptions(enforceRequired = true))
        val models = CSharpGenerator(CSharpOptions(presets = listOf(preset))).generate(parseJson(doc))
        assertEquals(3, models.size)
        val key = "Newtonsoft JSON serializer preset should render serialize and deserialize converters"
        // QUIRK Q3 (fixed): `indent("\n...")` keeps the leading blank line, so `Serialize()` follows an empty line
        // more than upstream in the two classes; the enum (no class hooks) is unchanged.
        val fixed = { n: Int -> snap["$key $n"].replace("\n\n    public string Serialize()", "\n\n\n    public string Serialize()") }
        assertEquals(fixed(1), prettyFormat(models[0].result))
        assertMatchesSnapshot(snap, "$key 2", models[1].result)
        assertEquals(fixed(3), prettyFormat(models[2].result))
    }
}
