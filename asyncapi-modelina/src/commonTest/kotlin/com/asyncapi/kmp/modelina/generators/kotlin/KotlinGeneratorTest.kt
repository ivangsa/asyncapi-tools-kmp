package com.asyncapi.kmp.modelina.generators.kotlin

import com.asyncapi.kmp.modelina.testing.MockLogger
import com.asyncapi.kmp.modelina.testing.SnapFile
import com.asyncapi.kmp.modelina.testing.assertMatchesSnapshot
import com.asyncapi.kmp.modelina.testing.parseJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// Port of test/generators/kotlin/KotlinGenerator.spec.ts.
class KotlinGeneratorTest {
    private val snap = SnapFile.upstream("generators/kotlin/__snapshots__/KotlinGenerator.spec.ts.snap")
    private var generator = KotlinGenerator()

    private fun key(name: String, n: Int = 1) = "KotlinGenerator $name $n"

    /** Upstream's common single-model assertions. */
    private fun assertSingleModel(name: String, doc: String) {
        val models = generator.generate(parseJson(doc))
        assertEquals(1, models.size)
        assertMatchesSnapshot(snap, key(name), models[0].result)
        assertEquals(emptyList(), models[0].dependencies)
    }

    private fun addressDoc(extraProperties: String) = """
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
            $extraProperties
          },
          "patternProperties": { "^S(.?*)test&": { "type": "string" } },
          "required": ["street_name", "city", "state", "house_number", "array_type"]
        }
    """

    @Test
    fun `should not render reserved keyword`() = assertSingleModel(
        "should not render reserved keyword",
        """{ "${'$'}id": "Address", "type": "object", "properties": { "class": { "type": "string" } }, "additionalProperties": false }""",
    )

    @Test
    fun `should render 'data class' type`() = assertSingleModel(
        "should render `data class` type",
        addressDoc(
            """,
            "date": { "type": "string", "format": "date" },
            "time": { "type": "string", "format": "time" },
            "dateTime": { "type": "string", "format": "date-time" },
            "binary": { "type": "string", "format": "binary" }""",
        ),
    )

    @Test
    fun `should render 'enum class' type (string type)`() = assertSingleModel(
        "should render `enum class` type (string type)",
        """{ "${'$'}id": "States", "type": "string", "enum": ["Texas", "Alabama", "California", "New York"] }""",
    )

    @Test
    fun `should render 'enum' type (integer type)`() = assertSingleModel(
        "should render `enum` type (integer type)",
        """{ "${'$'}id": "Numbers", "type": "integer", "enum": [0, 1, 2, 3] }""",
    )

    @Test
    fun `should render 'enum' type (union type)`() = assertSingleModel(
        "should render `enum` type (union type)",
        """{ "${'$'}id": "Union", "type": ["string", "integer", "boolean"], "enum": ["Texas", "Alabama", 0, 1, "1", true, { "test": "test" }] }""",
    )

    @Test
    fun `should render enums with translated special characters`() = assertSingleModel(
        "should render enums with translated special characters",
        """{ "${'$'}id": "States", "enum": ["test+", "test", "test-", "test?!", "*test"] }""",
    )

    @Test
    fun `should render List type for collections`() {
        generator = KotlinGenerator(KotlinOptions(collectionType = KotlinCollectionType.LIST))
        assertSingleModel(
            "should render List type for collections",
            """
            { "${'$'}id": "CustomClass", "type": "object", "additionalProperties": false,
              "properties": { "arrayType": { "type": "array", "items": { "type": "integer" }, "additionalItems": false } } }
            """,
        )
    }

    @Test
    fun `should render models and their dependencies`() {
        val doc = addressDoc(
            """,
            "other_model": { "type": "object", "${'$'}id": "OtherModel", "properties": { "street_name": { "type": "string" } } }""",
        )
        val models = generator.generateCompleteModels(parseJson(doc), KotlinCompleteModelOptions(packageName = "test.package"))
        assertEquals(2, models.size)
        assertMatchesSnapshot(snap, key("should render models and their dependencies"), models[0].result)
        assertMatchesSnapshot(snap, key("should render models and their dependencies", 2), models[1].result)
    }

    @Test
    fun `should escape reserved keywords in package name`() {
        val models = generator.generateCompleteModels(parseJson(addressDoc("")), KotlinCompleteModelOptions(packageName = "test.class.package"))
        assertTrue(models[0].result.contains("package test.`class`.`package"))
    }

    @Test
    fun `renders other root models as empty output with a warning`() {
        val logger = MockLogger()
        generator = KotlinGenerator(KotlinOptions(logger = logger))
        val models = generator.generate(parseJson("""{ "${'$'}id": "Str", "type": "string" }"""))
        assertEquals(listOf("" to ""), models.map { it.modelName to it.result })
        logger.warnMock.assertCalledWith("Kotlin generator, cannot generate this type of model, Str")
    }
}
