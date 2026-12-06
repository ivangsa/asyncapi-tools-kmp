package com.asyncapi.kmp.modelina.generators.kotlin

import com.asyncapi.kmp.modelina.testing.SnapFile
import com.asyncapi.kmp.modelina.testing.assertMatchesSnapshot
import com.asyncapi.kmp.modelina.testing.parseJson
import kotlin.test.Test
import kotlin.test.assertEquals

// Port of test/generators/kotlin/presets/DescriptionPreset.spec.ts.
class DescriptionPresetTest {
    private val snap = SnapFile.upstream("generators/kotlin/presets/__snapshots__/DescriptionPreset.spec.ts.snap")
    private val generator = KotlinGenerator(KotlinOptions(presets = listOf(kotlinDescriptionPreset())))

    private fun assertSingleModel(name: String, doc: String) {
        val models = generator.generate(parseJson(doc))
        assertEquals(1, models.size)
        assertMatchesSnapshot(snap, "KOTLIN_DESCRIPTION_PRESET $name 1", models[0].result)
    }

    @Test
    fun `should render description and examples for class`() = assertSingleModel(
        "should render description and examples for class",
        """
        {
          "${'$'}id": "Clazz",
          "type": "object",
          "description": "Description for class",
          "examples": [{ "prop": "value" }],
          "properties": {
            "prop": { "type": "string", "description": "Description for prop", "examples": ["exampleValue"] },
            "anyProp": { "type": "object", "${'$'}id": "AnyTest", "properties": {}, "description": "AnyTest description" }
          }
        }
        """,
    )

    @Test
    fun `should render description and examples for enum`() = assertSingleModel(
        "should render description and examples for enum",
        """{ "${'$'}id": "Enum", "type": "string", "description": "Description for enum", "examples": ["value"], "enum": ["on", "off"] }""",
    )

    @Test
    fun `renders nothing without a description`() {
        val models = generator.generate(parseJson("""{ "${'$'}id": "Plain", "type": "object", "examples": [1], "additionalProperties": false, "properties": { "a": { "type": "string" } } }"""))
        assertEquals("data class Plain(\n    val a: String? = null,\n)", models[0].result)
    }
}
