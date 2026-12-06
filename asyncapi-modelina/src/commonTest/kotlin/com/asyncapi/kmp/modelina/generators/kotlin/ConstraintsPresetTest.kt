package com.asyncapi.kmp.modelina.generators.kotlin

import com.asyncapi.kmp.modelina.testing.SnapFile
import com.asyncapi.kmp.modelina.testing.assertMatchesSnapshot
import com.asyncapi.kmp.modelina.testing.parseJson
import kotlin.test.Test
import kotlin.test.assertEquals

// Port of test/generators/kotlin/presets/ConstraintsPreset.spec.ts.
class ConstraintsPresetTest {
    private val snap = SnapFile.upstream("generators/kotlin/presets/__snapshots__/ConstraintsPreset.spec.ts.snap")
    private val doc = """
        {
          "${'$'}id": "Clazz",
          "type": "object",
          "properties": {
            "min_number_prop": { "type": "number", "minimum": 0 },
            "max_number_prop": { "type": "number", "exclusiveMaximum": 100 },
            "array_prop": { "type": "array", "minItems": 2, "maxItems": 3 },
            "string_prop": { "type": "string", "pattern": "^I_", "minLength": 3 }
          },
          "required": ["min_number_prop", "max_number_prop"]
        }
    """

    private fun assertRendered(name: String, preset: KotlinPreset, dependency: String) {
        val models = KotlinGenerator(KotlinOptions(presets = listOf(preset))).generate(parseJson(doc))
        assertEquals(1, models.size)
        assertMatchesSnapshot(snap, "KOTLIN_CONSTRAINTS_PRESET $name 1", models[0].result)
        assertEquals(listOf(dependency), models[0].dependencies)
    }

    @Test
    fun `should render javax constraints annotations by default`() = assertRendered(
        "should render javax constraints annotations by default",
        kotlinConstraintsPreset(),
        "import javax.validation.constraints.*",
    )

    @Test
    fun `should render javax constraints annotations when configured`() = assertRendered(
        "should render javax constraints annotations when configured",
        kotlinConstraintsPreset(KotlinConstraintsPresetOptions(useJakarta = false)),
        "import javax.validation.constraints.*",
    )

    @Test
    fun `should render jakarta constraints annotations when configured`() = assertRendered(
        "should render jakarta constraints annotations when configured",
        kotlinConstraintsPreset(KotlinConstraintsPresetOptions(useJakarta = true)),
        "import jakarta.validation.constraints.*",
    )

    // QUIRK Q80 (fixed)
    @Test
    fun `boolean exclusive bounds add no annotation`() {
        val schema = """
            { "${'$'}id": "Legacy", "type": "object", "additionalProperties": false,
              "properties": { "n": { "type": "integer", "minimum": 5, "exclusiveMinimum": true, "exclusiveMaximum": false } } }
        """
        val models = KotlinGenerator(KotlinOptions(presets = listOf(kotlinConstraintsPreset()))).generate(parseJson(schema))
        assertEquals("data class Legacy(\n    @get:Min(5)\n    val n: Int? = null,\n)", models[0].result)
    }
}
