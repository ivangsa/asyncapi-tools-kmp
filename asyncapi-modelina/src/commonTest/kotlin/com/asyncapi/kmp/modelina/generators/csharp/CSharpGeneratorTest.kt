package com.asyncapi.kmp.modelina.generators.csharp

import com.asyncapi.kmp.modelina.render.PresetHook
import com.asyncapi.kmp.modelina.testing.MockLogger
import com.asyncapi.kmp.modelina.testing.SnapFile
import com.asyncapi.kmp.modelina.testing.assertMatchesSnapshot
import com.asyncapi.kmp.modelina.testing.parseJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// Port of test/generators/csharp/CSharpGenerator.spec.ts.
class CSharpGeneratorTest {
    private val snap = SnapFile.upstream("generators/csharp/__snapshots__/CSharpGenerator.spec.ts.snap")
    private val collections = listOf("using System.Collections.Generic;")

    private fun key(name: String, n: Int = 1) = "CSharpGenerator $name $n"

    private fun assertSingleModel(generator: CSharpGenerator, name: String, doc: String, dependencies: List<String> = collections) {
        val models = generator.generate(parseJson(doc))
        assertEquals(1, models.size)
        assertMatchesSnapshot(snap, key(name), models[0].result)
        assertEquals(dependencies, models[0].dependencies)
    }

    private fun addressProperties(extra: String = "") = """
        "street_name": { "type": "string" },
        "city": { "type": "string", "description": "City description" },
        "state": { "type": "string" },
        "house_number": { "type": "number" },
        "marriage": { "type": "boolean", "description": "Status if marriage live in given house" },$extra
        "members": { "oneOf": [{ "type": "string" }, { "type": "number" }, { "type": "boolean" }] },
        "tuple_type": { "type": "array", "items": [{ "type": "string" }, { "type": "number" }] },
        "array_type": { "type": "array", "items": { "type": "string" } }
    """

    private val addressDoc = """
        {
          "${'$'}id": "_address",
          "type": "object",
          "properties": { ${addressProperties()} },
          "required": ["street_name", "city", "state", "house_number", "array_type"],
          "additionalProperties": { "type": "string" },
          "patternProperties": { "^S(.?*)test&": { "type": "string" } }
        }
    """

    @Test
    fun `should render 'class' type`() =
        assertSingleModel(CSharpGenerator(), "should render `class` type", addressDoc)

    @Test
    fun `should render null-forgiving operator if handleNullable is chosen`() {
        val doc = """
            {
              "${'$'}id": "_address",
              "type": "object",
              "properties": {
                ${addressProperties(
            """
                "house_type": { "type": "string", "enum": ["apartment", "house", "condo"], "description": "Type of house" },
                "terrace_type": { "type": "string", "enum": ["wood", "concrete", "brick"], "description": "Type of terrace" },""",
        )}
              },
              "required": ["street_name", "city", "state", "house_number", "array_type", "house_type"],
              "additionalProperties": { "type": "string" },
              "patternProperties": { "^S(.?*)test&": { "type": "string" } }
            }
        """
        val models = CSharpGenerator(CSharpOptions(handleNullable = true)).generate(parseJson(doc))
        assertEquals(3, models.size)
        assertMatchesSnapshot(snap, key("should render null-forgiving operator if handleNullable is chosen"), models[0].result)
        assertEquals(collections, models[0].dependencies)
    }

    @Test
    fun `should render 'record' type if chosen`() = assertSingleModel(
        CSharpGenerator(CSharpOptions(modelType = CSharpModelType.RECORD)),
        "should render `record` type if chosen",
        addressDoc,
    )

    @Test
    fun `should generate a const string in record`() = assertSingleModel(
        CSharpGenerator(CSharpOptions(modelType = CSharpModelType.RECORD)),
        "should generate a const string in record",
        """
            {
              "${'$'}id": "_address",
              "type": "object",
              "properties": { "property": { "type": "string", "const": "test" } },
              "required": ["property"],
              "additionalProperties": { "type": "string" }
            }
        """,
    )

    @Test
    fun `should render 'enum' type`() = assertSingleModel(
        CSharpGenerator(),
        "should render `enum` type",
        """{ "${'$'}id": "Things", "enum": ["Texas", "1", 1, false, { "test": "test" }] }""",
        emptyList(),
    )

    @Test
    fun `should render enums with translated special characters`() = assertSingleModel(
        CSharpGenerator(CSharpOptions(modelType = CSharpModelType.RECORD)),
        "should render enums with translated special characters",
        """{ "${'$'}id": "States", "type": "string", "enum": ["test+", "test", "test-", "test?!", "*test"] }""",
        emptyList(),
    )

    private fun completeDoc(extraProperties: String) = """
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
    fun `should render models and their dependencies`() {
        val doc = completeDoc(""", "other_model": { "type": "object", "${'$'}id": "OtherModel", "properties": { "street_name": { "type": "string" } } }""")
        val models = CSharpGenerator().generateCompleteModels(parseJson(doc), CSharpCompleteModelOptions(namespace = "Test.Namespace"))
        assertEquals(2, models.size)
        assertMatchesSnapshot(snap, key("should render models and their dependencies"), models[0].result)
        assertMatchesSnapshot(snap, key("should render models and their dependencies", 2), models[1].result)
    }

    @Test
    fun `should throw error when reserved keyword is used for package name`() {
        val error = assertFailsWith<IllegalArgumentException> {
            CSharpGenerator().generateCompleteModels(parseJson(completeDoc("")), CSharpCompleteModelOptions(namespace = "true"))
        }
        assertEquals("You cannot use reserved CSharp keyword (true) as namespace, please use another.", error.message)
    }

    private val customClassDoc = """
        {
          "${'$'}id": "CustomClass",
          "type": "object",
          "properties": { "property": { "type": "string" } },
          "additionalProperties": { "type": "string" }
        }
    """

    @Test
    fun `class renderer should be able to overwrite accessor preset hook`() = assertSingleModel(
        CSharpGenerator(CSharpOptions(presets = listOf(CSharpPreset(classPreset = CSharpClassPreset(accessor = PresetHook { "my own custom factory" }))))),
        "class renderer should be able to overwrite accessor preset hook",
        customClassDoc,
    )

    @Test
    fun `class renderer should be able to overwrite property preset hook`() = assertSingleModel(
        CSharpGenerator(CSharpOptions(presets = listOf(CSharpPreset(classPreset = CSharpClassPreset(property = PresetHook { "my own property" }))))),
        "class renderer should be able to overwrite property preset hook",
        customClassDoc,
    )

    @Test
    fun `class renderer should generate a const string`() = assertSingleModel(
        CSharpGenerator(),
        "class renderer should generate a const string",
        """
            {
              "${'$'}id": "CustomClass",
              "type": "object",
              "properties": { "property": { "type": "string", "const": "test" } },
              "additionalProperties": { "type": "string" },
              "required": ["property"]
            }
        """,
    )

    @Test
    fun `should render a non-string const as a regular property`() {
        // QUIRK Q60 (fixed): upstream renders `private const double? number = undefined;`
        val models = CSharpGenerator().generate(
            parseJson("""{ "${'$'}id": "Consts", "type": "object", "properties": { "number": { "type": "number", "const": 1 } }, "additionalProperties": false }"""),
        )
        assertEquals(
            "public partial class Consts\n{\n  private double? number;\n\n  public double? Number \n  {\n" +
                "    get { return number; }\n    set { this.number = value; }\n  }\n}",
            models[0].result,
        )
    }

    @Test
    fun `should warn and render nothing for models it cannot render`() {
        val logger = MockLogger()
        val models = CSharpGenerator(CSharpOptions(logger = logger)).generate(parseJson("""{ "${'$'}id": "Str", "type": "string" }"""))
        assertEquals(listOf("" to ""), models.map { it.modelName to it.result })
        logger.warnMock.assertCalledWith("C# generator, cannot generate this type of model, Str")
    }
}
