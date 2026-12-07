package com.asyncapi.kmp.modelina.generators.dart

import com.asyncapi.kmp.modelina.testing.MockLogger
import com.asyncapi.kmp.modelina.testing.SnapFile
import com.asyncapi.kmp.modelina.testing.assertMatchesSnapshot
import com.asyncapi.kmp.modelina.testing.parseJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// Port of test/generators/dart/DartGenerator.spec.ts.
class DartGeneratorTest {
    private val snap = SnapFile.upstream("generators/dart/__snapshots__/DartGenerator.spec.ts.snap")
    private var generator = DartGenerator()

    private fun assertSingleModel(key: String, doc: String): List<String> {
        val models = generator.generate(parseJson(doc))
        assertEquals(1, models.size)
        assertMatchesSnapshot(snap, "DartGenerator $key 1", models[0].result)
        return models[0].dependencies
    }

    private val address = """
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
    """

    private val addressTail = """
        },
        "patternProperties": { "^S(.?*)test&": { "type": "string" } },
        "required": ["street_name", "city", "state", "house_number", "array_type"]
    """

    @Test
    fun `should render 'class' type`() {
        assertSingleModel("should render `class` type", "{ $address $addressTail }")
    }

    @Test
    fun `should render 'enum' type (string type)`() {
        assertSingleModel(
            "should render `enum` type (string type)",
            """{ "${'$'}id": "States", "type": "string", "enum": ["Texas", "Alabama", "California", "New York"] }""",
        )
    }

    @Test
    fun `should render 'enum' type (integer type)`() {
        assertSingleModel(
            "should render `enum` type (integer type)",
            """{ "${'$'}id": "Numbers", "type": "integer", "enum": [0, 1, 2, 3] }""",
        )
    }

    @Test
    fun `should render custom preset for 'enum' type`() {
        generator = DartGenerator(
            DartOptions(
                presets = listOf(
                    DartPreset(enumPreset = DartEnumPreset(self = { "${it.renderer.renderAnnotation("EnumAnnotation")}\n${it.content}" })),
                ),
            ),
        )
        val dependencies = assertSingleModel(
            "should render custom preset for `enum` type",
            """{ "${'$'}id": "CustomEnum", "type": "string", "enum": ["Texas", "Alabama", "California"] }""",
        )
        assertEquals(emptyList(), dependencies)
    }

    @Test
    fun `should render models and their dependencies`() {
        val doc = """
            { $address,
              "other_model": { "type": "object", "${'$'}id": "OtherModel", "properties": { "street_name": { "type": "string" } } }
            $addressTail }
        """
        val models = generator.generateCompleteModels(parseJson(doc), DartCompleteModelOptions(packageName = "test.package"))
        assertEquals(2, models.size)
        assertMatchesSnapshot(snap, "DartGenerator should render models and their dependencies 1", models[0].result)
        assertMatchesSnapshot(snap, "DartGenerator should render models and their dependencies 2", models[1].result)
    }

    @Test
    fun `complete models reject a reserved keyword as package name`() {
        val error = assertFailsWith<IllegalArgumentException> {
            generator.generateCompleteModels(parseJson("""{ "${'$'}id": "A", "type": "object" }"""), DartCompleteModelOptions(packageName = "return"))
        }
        assertEquals("You cannot use reserved Dart keyword (return) as package name, please use another.", error.message)
    }

    @Test
    fun `does not render other root models`() {
        val logger = MockLogger()
        generator = DartGenerator(DartOptions(logger = logger))
        val models = generator.generate(parseJson("""{ "${'$'}id": "Name", "type": "string" }"""))
        assertEquals(listOf(""), models.map { it.result })
        logger.warnMock.assertCalledTimes(1)
    }
}
