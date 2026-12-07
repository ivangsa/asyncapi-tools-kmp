package com.asyncapi.kmp.modelina.generators.python

import com.asyncapi.kmp.modelina.testing.SnapFile
import com.asyncapi.kmp.modelina.testing.assertMatchesSnapshot
import com.asyncapi.kmp.modelina.testing.parseAsyncApi
import com.asyncapi.kmp.modelina.testing.parseJson
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

// Port of test/generators/python/presets/Pydantic.spec.ts (AsyncAPI input via the KMP parser).
class PydanticPresetTest {
    private val snap = SnapFile.upstream("generators/python/presets/__snapshots__/Pydantic.spec.ts.snap")
    private val generator = PythonGenerator(PythonOptions(presets = listOf(pythonPydanticPreset())))

    private fun key(name: String) = "PYTHON_PYDANTIC_PRESET $name 1"

    private fun assertResults(name: String, doc: String) {
        val models = generator.generate(parseJson(doc))
        assertMatchesSnapshot(snap, key(name), models.map { it.result })
    }

    @Test
    fun `should render pydantic for class`() {
        val models = generator.generate(
            mapOf(
                "title" to "Test",
                "type" to "object",
                "properties" to mapOf("prop" to mapOf("description" to "test\n  multi\n  line\n  description", "type" to "string")),
            ),
        )
        assertEquals(1, models.size)
        assertMatchesSnapshot(snap, key("should render pydantic for class"), models[0].result)
    }

    @Test
    fun `should render union to support Python lower than 3_10`() = assertResults(
        "should render union to support Python < 3.10",
        """
        {
          "title": "UnionTest",
          "type": "object",
          "properties": {
            "unionTest": {
              "oneOf": [
                { "title": "Union1", "type": "object", "properties": { "testProp1": { "type": "string" } } },
                { "title": "Union2", "type": "object", "properties": { "testProp2": { "type": "string" } } }
              ]
            }
          }
        }
        """,
    )

    @Test
    fun `should render nullable union`() = assertResults(
        "should render nullable union",
        """
        {
          "title": "NullableUnionTest",
          "type": "object",
          "required": ["nullableUnionTest"],
          "properties": {
            "nullableUnionTest": {
              "anyOf": [
                { "title": "Union1", "type": "object", "properties": { "testProp1": { "type": "string" } } },
                { "type": "null" }
              ]
            }
          }
        }
        """,
    )

    @Test
    fun `should render default value for discriminator when using polymorphism`() = runTest {
        val doc = """
        {
          "asyncapi": "3.0.0",
          "info": { "title": "Vehicle Models", "version": "1.0.0" },
          "components": {
            "messages": {
              "Garage": { "payload": { "${'$'}ref": "#/components/schemas/Garage" } },
              "Vehicle": { "payload": { "${'$'}ref": "#/components/schemas/Vehicle" } }
            },
            "schemas": {
              "Garage": {
                "title": "Garage",
                "type": "object",
                "properties": {
                  "favorite": { "${'$'}ref": "#/components/schemas/Vehicle" },
                  "vehicles": { "type": "array", "items": { "${'$'}ref": "#/components/schemas/Vehicle" } }
                }
              },
              "Vehicle": {
                "title": "Vehicle",
                "type": "object",
                "oneOf": [{ "${'$'}ref": "#/components/schemas/Car" }, { "${'$'}ref": "#/components/schemas/Truck" }]
              },
              "VehicleBase": {
                "title": "VehicleBase",
                "type": "object",
                "discriminator": "vehicleType",
                "properties": {
                  "vehicleType": { "title": "VehicleType", "type": "string" },
                  "length": { "type": "number", "format": "float" }
                },
                "required": ["vehicleType"]
              },
              "Car": {
                "allOf": [
                  { "${'$'}ref": "#/components/schemas/VehicleBase" },
                  { "type": "object", "properties": { "vehicleType": { "const": "Car" } } }
                ]
              },
              "Truck": {
                "allOf": [
                  { "${'$'}ref": "#/components/schemas/VehicleBase" },
                  { "type": "object", "properties": { "vehicleType": { "const": "Truck" } } }
                ]
              }
            }
          }
        }
        """
        val models = generator.generate(parseAsyncApi(doc))
        assertMatchesSnapshot(snap, key("should render default value for discriminator when using polymorphism"), models.map { it.result })
    }

    @Test
    fun `should always set alias`() = assertResults(
        "should always set alias",
        """{ "title": "AliasTest", "type": "object", "required": ["testAlias"], "properties": { "testAlias": { "type": "string" } } }""",
    )

    @Test
    fun `should render Literal type for const properties`() = assertResults(
        "should render Literal type for const properties",
        """
        {
          "title": "ConstTest",
          "type": "object",
          "properties": {
            "country": { "const": "United States of America" },
            "version": { "const": 42 },
            "isActive": { "const": true }
          }
        }
        """,
    )

    @Test
    fun `discriminated unions need the Pydantic preset`() {
        val doc = parseJson(
            """{ "title": "U", "type": "object", "properties": { "u": { "oneOf": [ { "title": "A", "type": "object", "properties": { "kind": { "type": "string" } } } ], "discriminator": "kind" } } }""",
        )
        val plain = PythonGenerator().generate(doc).first().result
        assertEquals(false, "Annotated[" in plain)
    }
}
