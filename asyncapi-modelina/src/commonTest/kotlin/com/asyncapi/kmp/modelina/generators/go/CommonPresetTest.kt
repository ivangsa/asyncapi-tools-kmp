package com.asyncapi.kmp.modelina.generators.go

import com.asyncapi.kmp.modelina.testing.SnapFile
import com.asyncapi.kmp.modelina.testing.assertMatchesSnapshot
import com.asyncapi.kmp.modelina.testing.parseJson
import kotlin.test.Test
import kotlin.test.assertEquals

// Port of test/generators/go/presets/CommonPreset.spec.ts.
class CommonPresetTest {
    private val snap = SnapFile.upstream("generators/go/presets/__snapshots__/CommonPreset.spec.ts.snap")
    private val generator = GoGenerator(GoOptions(presets = listOf(goCommonPreset(GoCommonPresetOptions(addJsonTag = true)))))

    @Test
    fun `should render json tags for structs`() {
        val doc = """
            { "type": "object", "additionalProperties": false,
              "properties": { "stringProp": { "type": "string" }, "numberProp": { "type": "number" }, "booleanProp": { "type": "boolean" } } }
        """
        val models = generator.generate(parseJson(doc))
        assertEquals(1, models.size)
        assertMatchesSnapshot(snap, "GO_COMMON_PRESET should render json tags for structs 1", models[0].result)
    }

    @Test
    fun `should render the marshal functions for enum`() {
        val models = generator.generate(parseJson("""{ "type": "string", "enum": ["2.6.0"] }"""))
        assertEquals(1, models.size)
        assertMatchesSnapshot(snap, "GO_COMMON_PRESET should render the marshal functions for enum 1", models[0].result)
        assertEquals(listOf("encoding/json"), models[0].dependencies)
    }

    @Test
    fun `renders empty tags without addJsonTag`() {
        val models = GoGenerator(GoOptions(presets = listOf(goCommonPreset())))
            .generate(parseJson("""{ "${'$'}id": "A", "type": "object", "additionalProperties": false, "properties": { "b": { "type": "string" } } }"""))
        assertEquals("type A struct {\n  B string ``\n}", models[0].result)
    }
}
