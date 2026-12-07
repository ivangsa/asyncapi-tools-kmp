package com.asyncapi.kmp.modelina.generators.csharp

import com.asyncapi.kmp.modelina.testing.SnapFile
import com.asyncapi.kmp.modelina.testing.assertMatchesSnapshot
import com.asyncapi.kmp.modelina.testing.parseJson
import kotlin.test.Test
import kotlin.test.assertEquals

// Port of test/generators/csharp/presets/CommonPreset.spec.ts. Upstream passes `hashCode: false`, which is not an
// option (the option is `hash`): both tests render `GetHashCode`, as the snapshots show.
class CommonPresetTest {
    private val snap = SnapFile.upstream("generators/csharp/presets/__snapshots__/CommonPreset.spec.ts.snap")
    private val doc = """
        {
          "${'$'}id": "Test",
          "type": "object",
          "additionalProperties": true,
          "required": ["string prop"],
          "properties": {
            "string prop": { "type": "string" },
            "numberProp": { "type": "number" },
            "objectProp": { "type": "object", "${'$'}id": "NestedTest", "properties": { "stringProp": { "type": "string" } } }
          },
          "patternProperties": { "^S(.?)test": { "type": "string" } }
        }
    """

    private fun assertModels(name: String, options: CSharpCommonPresetOptions) {
        val models = CSharpGenerator(CSharpOptions(presets = listOf(csharpCommonPreset(options)))).generate(parseJson(doc))
        assertEquals(2, models.size)
        assertMatchesSnapshot(snap, "CSHARP_COMMON_PRESET $name 1", models[0].result)
        assertMatchesSnapshot(snap, "CSHARP_COMMON_PRESET $name 2", models[1].result)
    }

    @Test
    fun `should render Equals support function`() =
        assertModels("should render Equals support function", CSharpCommonPresetOptions(equal = true))

    @Test
    fun `should render GetHashCode support function`() =
        assertModels("should render GetHashCode support function", CSharpCommonPresetOptions(equal = false, hash = true))

    @Test
    fun `should render nothing when both are disabled`() {
        val preset = csharpCommonPreset(CSharpCommonPresetOptions(equal = false, hash = false))
        val plain = CSharpGenerator().generate(parseJson(doc)).map { it.result to it.dependencies }
        val models = CSharpGenerator(CSharpOptions(presets = listOf(preset))).generate(parseJson(doc))
        assertEquals(plain, models.map { it.result to it.dependencies })
    }
}
