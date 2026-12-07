package com.asyncapi.kmp.modelina.generators.rust

import com.asyncapi.kmp.modelina.testing.MockLogger
import com.asyncapi.kmp.modelina.testing.SnapFile
import com.asyncapi.kmp.modelina.testing.assertMatchesSnapshot
import com.asyncapi.kmp.modelina.testing.parseJson
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// Port of test/generators/rust/presets/CommonPreset.spec.ts.
class CommonPresetTest {
    private val snap = SnapFile.upstream("generators/rust/presets/__snapshots__/CommonPreset.spec.ts.snap")
    private var generator = RustGenerator(RustOptions(presets = listOf(rustCommonPreset())))

    private fun key(name: String, n: Int = 1) = "RUST_COMMON_PRESET $name $n"

    private fun assertModels(name: String, doc: String, count: Int, snapshots: Int = count) {
        val models = generator.generate(parseJson(doc))
        assertEquals(count, models.size)
        for (n in 1..snapshots) assertMatchesSnapshot(snap, key(name, n), models[n - 1].result)
    }

    private val thingsDoc = """{ "${'$'}id": "Things", "enum": ["Texas", 1, "1", false, { "test": "test" }] }"""

    private val membersDoc = """
        {
          "${'$'}id": "_address",
          "type": "object",
          "properties": {
            "members": { "oneOf": [{ "type": "string" }, { "type": "number" }, { "type": "boolean" }] },
            "optional_members": { "oneOf": [{ "type": "string" }, { "type": "number" }, { "type": "boolean" }] }
          },
          "required": ["members"],
          "additionalProperties": { "type": "string" }
        }
    """

    private val addressDoc = """
        {
          "${'$'}id": "_address",
          "type": "object",
          "properties": {
            "street_name": { "type": "string" },
            "city": { "type": "string", "description": "City description" },
            "state": { "type": "string" },
            "house_number": { "type": "number" },
            "marriage": { "type": "boolean", "description": "Status if marriage live in given house" },
            "members": { "oneOf": [{ "type": "string" }, { "type": "number" }, { "type": "boolean" }] },
            "tuple_type": { "type": "array", "items": [{ "type": "string" }, { "type": "number" }], "additionalItems": false },
            "array_type": { "type": "array", "items": { "type": "string" }, "additionalItems": false }
          },
          "required": ["street_name", "city", "state", "house_number", "array_type"],
          "additionalProperties": { "type": "string" }
        }
    """

    @Test
    fun `Enum should render 'enum' without Default implementation`() {
        generator = RustGenerator(RustOptions(presets = listOf(rustCommonPreset(RustCommonPresetOptions(implementDefault = false)))))
        assertModels("Enum should render `enum` without Default implementation", thingsDoc, 1)
    }

    @Test
    fun `Enum should render 'enum' with mixed types (union type) and Default implementation`() =
        assertModels("Enum should render `enum` with mixed types (union type) and Default implementation", thingsDoc, 1)

    @Test
    fun `Enum should render 'enum' of union type with Default implementation of string type`() =
        assertModels("Enum should render `enum` of union type with Default implementation of string type", membersDoc, 3)

    @Test
    fun `Enum should render 'enum' of union type with Default implementation of integer type`() =
        assertModels("Enum should render `enum` of union type with Default implementation of integer type", membersDoc, 3)

    @Test
    fun `Enum should render implement Default for 'enum (default provided)`() {
        val doc = """{ "${'$'}id": "CustomEnum", "type": "string", "default": "Texas", "enum": ["Texas", "Alabama", "California"] }"""
        val models = generator.generateCompleteModels(parseJson(doc), RustCompleteModelOptions())
        assertEquals(1, models.size)
        assertMatchesSnapshot(snap, key("Enum should render implement Default for `enum (default provided)"), models[0].result)
    }

    @Test
    fun `Enum should render enums with translated special characters`() = assertModels(
        "Enum should render enums with translated special characters",
        """{ "${'$'}id": "States", "enum": ["test+", "${'$'}test", "test-", "test?!", "*test"] }""",
        1,
    )

    @Test
    fun `Enum should render reserved union for dict array`() = runTest {
        val doc = """
        {
          "${'$'}id": "_class",
          "type": "object",
          "definitions": {
            "student": {
              "${'$'}id": "_student", "type": "object",
              "properties": { "name": { "type": "string" }, "birth": { "type": "number" } },
              "required": ["name", "birth"]
            }
          },
          "properties": { "students": { "type": "array", "items": { "${'$'}ref": "#/definitions/student" } } },
          "required": ["students"]
        }
        """
        val models = generator.generateResolvingRefs(parseJson(doc))
        assertEquals(2, models.size)
        for (n in 1..2) assertMatchesSnapshot(snap, key("Enum should render reserved union for dict array", n), models[n - 1].result)
    }

    @Test
    fun `Struct & Complete Models should render 'struct' without Default or new() implementation`() {
        generator = RustGenerator(
            RustOptions(presets = listOf(rustCommonPreset(RustCommonPresetOptions(implementDefault = false, implementNew = false)))),
        )
        assertModels("Struct & Complete Models should render `struct` without Default or new() implementation", addressDoc, 3, 1)
    }

    @Test
    fun `Struct & Complete Models should render 'struct' type with all implementations`() =
        assertModels("Struct & Complete Models should render `struct` type with all implementations", addressDoc, 3)

    @Test
    fun `enums without a schema default warn and use the first value`() {
        val logger = MockLogger()
        generator = RustGenerator(RustOptions(logger = logger, presets = listOf(rustCommonPreset())))
        val models = generator.generate(parseJson("""{ "${'$'}id": "Level", "type": "integer", "enum": [2, 0, 1], "default": 0 }"""))
        assertTrue(models[0].result.endsWith("        Level::Number_0\n    }\n}"))
        assertEquals(0, logger.warnMock.calls.size)
        generator.generate(parseJson("""{ "${'$'}id": "Level", "type": "integer", "enum": [2, 0, 1] }"""))
        assertEquals(1, logger.warnMock.calls.size)
    }
}
