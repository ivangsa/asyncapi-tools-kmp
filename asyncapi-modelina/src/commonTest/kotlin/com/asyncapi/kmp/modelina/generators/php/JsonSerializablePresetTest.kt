package com.asyncapi.kmp.modelina.generators.php

import com.asyncapi.kmp.modelina.testing.SnapFile
import com.asyncapi.kmp.modelina.testing.assertMatchesSnapshot
import com.asyncapi.kmp.modelina.testing.parseJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// Port of test/generators/php/presets/JsonSerializablePreset.spec.ts.
class JsonSerializablePresetTest {
    private val snap = SnapFile.upstream("generators/php/presets/__snapshots__/JsonSerializablePreset.spec.ts.snap")
    private val generator = PhpGenerator(PhpOptions(presets = listOf(phpJsonSerializablePreset())))

    private fun assertSingleModel(name: String, doc: String) {
        val models = generator.generate(parseJson(doc))
        assertEquals(1, models.size)
        assertMatchesSnapshot(snap, "PHP_JSON_SERIALIZABLE_PRESET $name 1", models[0].result)
    }

    @Test
    fun `should render jsonSerialize method for class`() = assertSingleModel(
        "should render jsonSerialize method for class",
        """{ "${'$'}id": "Clazz", "type": "object", "properties": { "prop": { "type": "string" }, "prop-with-dash": { "type": "string" } } }""",
    )

    @Test
    fun `should render jsonSerialize method for enum`() = assertSingleModel(
        "should render jsonSerialize method for enum",
        """{ "${'$'}id": "Enumm", "type": "enum", "enum": ["value-A", "value-B"] }""",
    )

    @Test
    fun `should render jsonSerialize method for enum with mixed types`() = assertSingleModel(
        "should render jsonSerialize method for enum with mixed types",
        """{ "${'$'}id": "Enumm", "type": "enum", "enum": [1, "B"] }""",
    )

    @Test
    fun `implements is added to the declaration after a description (Q151)`() {
        val generator = PhpGenerator(PhpOptions(presets = listOf(phpDescriptionPreset(), phpJsonSerializablePreset())))
        val doc = """{ "${'$'}id": "Clazz", "type": "object", "description": "Doc", "properties": { "a": { "type": "string" } } }"""
        val result = generator.generate(parseJson(doc)).single { it.modelName == "Clazz" }.result
        assertTrue(result.startsWith("/**\n * Doc\n */\nfinal class Clazz implements \\JsonSerializable\n"), result)
    }

    @Test
    fun `original property names are escaped in PHP string literals (Q152)`() {
        val result = generator.generate(
            parseJson("""{ "${'$'}id": "Clazz", "type": "object", "additionalProperties": false, "properties": { "it's\\x": { "type": "string" } } }"""),
        )[0].result
        assertTrue(result.contains("'it\\'s\\\\x' => \$this->"), result)
    }
}
