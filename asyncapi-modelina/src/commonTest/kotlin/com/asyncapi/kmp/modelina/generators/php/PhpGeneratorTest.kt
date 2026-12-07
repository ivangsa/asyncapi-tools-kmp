package com.asyncapi.kmp.modelina.generators.php

import com.asyncapi.kmp.modelina.render.PresetHook
import com.asyncapi.kmp.modelina.testing.MockLogger
import com.asyncapi.kmp.modelina.testing.SnapFile
import com.asyncapi.kmp.modelina.testing.assertMatchesSnapshot
import com.asyncapi.kmp.modelina.testing.parseJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// Port of test/generators/php/PhpGenerator.spec.ts.
class PhpGeneratorTest {
    private val snap = SnapFile.upstream("generators/php/__snapshots__/PhpGenerator.spec.ts.snap")
    private var generator = PhpGenerator()

    private fun assertSingleModel(key: String, doc: String) {
        val models = generator.generate(parseJson(doc))
        assertEquals(1, models.size)
        assertMatchesSnapshot(snap, "PhpGenerator $key 1", models[0].result)
        assertEquals(emptyList(), models[0].dependencies)
    }

    @Test
    fun `Enum should render 'enum' with mixed types (union type)`() = assertSingleModel(
        "Enum should render `enum` with mixed types (union type)",
        """{ "${'$'}id": "Things", "enum": ["Texas", 1, "1", false, { "test": "test" }] }""",
    )

    @Test
    fun `Enum should work custom preset for 'enum' type`() {
        generator = PhpGenerator(PhpOptions(presets = listOf(PhpPreset(enumPreset = PhpEnumPreset(self = PresetHook { it.content })))))
        assertSingleModel(
            "Enum should work custom preset for `enum` type",
            """{ "${'$'}id": "CustomEnum", "type": "string", "enum": ["Texas", "Alabama", "California"] }""",
        )
    }

    @Test
    fun `Enum should render enums with translated special characters`() = assertSingleModel(
        "Enum should render enums with translated special characters",
        """{ "${'$'}id": "States", "enum": ["test+", "${'$'}test", "test-", "test?!", "*test"] }""",
    )

    @Test
    fun `Enum should render 'enum' with presets applied`() {
        generator = PhpGenerator(
            PhpOptions(
                presets = listOf(
                    PhpPreset(
                        enumPreset = PhpEnumPreset(
                            self = PresetHook { "${it.content}// self content" },
                            additionalContent = PresetHook { "${it.content}// additional content" },
                        ),
                    ),
                ),
            ),
        )
        assertSingleModel("Enum should render `enum` with presets applied", """{ "${'$'}id": "Things", "enum": ["A", "B", "C"] }""")
    }

    @Test
    fun `Class should not render reserved keyword`() = assertSingleModel(
        "Class should not render reserved keyword",
        """
        { "${'$'}id": "Address", "type": "object", "additionalProperties": false,
          "properties": { "enum": { "type": "string" }, "reservedEnum": { "type": "string" } } }
        """,
    )

    @Test
    fun `Class should render 'class' type`() = assertSingleModel(
        "Class should render `class` type",
        """
        {
          "${'$'}id": "Address",
          "type": "object",
          "properties": {
            "street_name": { "type": "string" },
            "city": { "type": "string", "description": "City description" },
            "state": { "type": "string" },
            "house_number": { "type": "number" },
            "marriage": { "type": "boolean", "description": "Status if marriage live in given house" },
            "members": { "oneOf": [{ "type": "string" }, { "type": "number" }, { "type": "boolean" }] },
            "array_type": { "type": "array", "items": [{ "type": "string" }, { "type": "number" }] }
          },
          "patternProperties": { "^S(.?*)test&": { "type": "string" } },
          "required": ["street_name", "city", "state", "house_number", "array_type"]
        }
        """,
    )

    @Test
    fun `Class should work with custom preset for 'class' type`() {
        generator = PhpGenerator(
            PhpOptions(
                presets = listOf(
                    PhpPreset(
                        classPreset = PhpClassPreset(
                            property = PresetHook { "test1\n${it.content}" },
                            getter = PresetHook { "test2\n${it.content}" },
                            setter = PresetHook { "test3\n${it.content}" },
                        ),
                    ),
                ),
            ),
        )
        assertSingleModel(
            "Class should work with custom preset for `class` type",
            """{ "${'$'}id": "CustomClass", "type": "object", "properties": { "property": { "type": "string" } } }""",
        )
    }

    @Test
    fun `Class should render complete model`() {
        val doc = """{ "${'$'}id": "CustomClass", "type": "object", "properties": { "property": { "type": "string" } } }"""
        val models = generator.generateCompleteModels(parseJson(doc))
        assertEquals(1, models.size)
        assertMatchesSnapshot(snap, "PhpGenerator Class should render complete model 1", models[0].result)
    }

    @Test
    fun `Class should render optional or nullable properties`() = assertSingleModel(
        "Class should render optional/nullable properties",
        """
        {
          "${'$'}id": "Address",
          "type": "object",
          "properties": {
            "street_name": { "type": "string" },
            "city": { "type": "string", "description": "City description" },
            "state": { "type": "string" },
            "house_number": { "type": "number" }
          },
          "additionalProperties": false,
          "required": ["street_name", "city"]
        }
        """,
    )

    @Test
    fun `complete models reject a reserved keyword namespace`() {
        val doc = """{ "${'$'}id": "CustomClass", "type": "object" }"""
        val error = assertFailsWith<IllegalArgumentException> {
            generator.generateCompleteModels(parseJson(doc), PhpCompleteModelOptions(namespace = "namespace"))
        }
        assertEquals("You cannot use reserved PHP keyword (namespace) as package name, please use another.", error.message)
    }

    @Test
    fun `renders other root models as empty output with a warning`() {
        val logger = MockLogger()
        generator = PhpGenerator(PhpOptions(logger = logger))
        val models = generator.generate(parseJson("""{ "${'$'}id": "Str", "type": "string" }"""))
        assertEquals(listOf("" to ""), models.map { it.modelName to it.result })
        logger.warnMock.assertCalledWith("PHP generator, cannot generate this type of model, Str")
    }
}
