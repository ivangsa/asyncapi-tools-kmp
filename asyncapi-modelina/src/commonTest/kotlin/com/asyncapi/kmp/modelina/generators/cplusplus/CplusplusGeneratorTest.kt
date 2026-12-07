package com.asyncapi.kmp.modelina.generators.cplusplus

import com.asyncapi.kmp.modelina.render.PropertyPresetArgs
import com.asyncapi.kmp.modelina.testing.SnapFile
import com.asyncapi.kmp.modelina.testing.assertMatchesSnapshot
import com.asyncapi.kmp.modelina.testing.parseJson
import com.asyncapi.kmp.modelina.testing.prettyFormat
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// Port of test/generators/cplusplus/CplusplusGenerator.spec.ts (+ namespace and complete-model checks).
class CplusplusGeneratorTest {
    private val snap = SnapFile.upstream("generators/cplusplus/__snapshots__/CplusplusGenerator.spec.ts.snap")
    private var generator = CplusplusGenerator()

    private fun key(name: String) = "CplusplusGenerator $name 1"

    private fun assertSingleModel(name: String, doc: String, dependencies: List<String>? = null) {
        val models = generator.generate(parseJson(doc))
        assertEquals(1, models.size)
        assertMatchesSnapshot(snap, key(name), models[0].result)
        if (dependencies != null) assertEquals(dependencies, models[0].dependencies)
    }

    @Test
    fun `Enum should render 'enum' with mixed types (union type)`() = assertSingleModel(
        "Enum should render `enum` with mixed types (union type)",
        """{ "${'$'}id": "Things", "enum": ["Texas", 1, "1", false, { "test": "test" }] }""",
    )

    @Test
    fun `Enum should work custom preset for 'enum' type`() {
        generator = CplusplusGenerator(CplusplusOptions(presets = listOf(CplusplusPreset(enumPreset = CplusplusEnumPreset(self = { it.content })))))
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

    // QUIRK Q161 (fixed): `enum` -> `reserved_enum` (upstream `_enum` -> `enum` -> `reserved_enum`).
    // QUIRK Q180 (fixed): upstream drops `enum`, overwritten by `reservedEnum` (also `reserved_enum`); ours renames
    // `reservedEnum` to `reserved_reserved_enum`.
    @Test
    fun `Class should not render reserved keyword`() {
        val models = generator.generate(
            parseJson("""{ "${'$'}id": "Address", "type": "object", "properties": { "enum": { "type": "string" }, "reservedEnum": { "type": "string" } }, "additionalProperties": false }"""),
        )
        assertEquals(1, models.size)
        val fixed = snap[key("Class should not render reserved keyword")].replace(
            "  std::optional<std::string> reserved_enum;\n",
            "  std::optional<std::string> reserved_enum;\n  std::optional<std::string> reserved_reserved_enum;\n",
        )
        assertEquals(fixed, prettyFormat(models[0].result))
    }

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
        listOf("#include <string>", "#include <optional>", "#include <variant>", "#include <any>", "#include <vector>", "#include <map>"),
    )

    @Test
    fun `Class should work with custom preset for 'class' type`() {
        generator = CplusplusGenerator(
            CplusplusOptions(
                presets = listOf(
                    CplusplusPreset(
                        classPreset = CplusplusClassPreset(
                            property = { args: PropertyPresetArgs<CplusplusClassRenderer> ->
                                val annotation = "test1"
                                "$annotation\n${args.content}"
                            },
                        ),
                    ),
                ),
            ),
        )
        assertSingleModel(
            "Class should work with custom preset for `class` type",
            """{ "${'$'}id": "CustomClass", "type": "object", "properties": { "property": { "type": "string" } } }""",
            listOf("#include <string>", "#include <optional>", "#include <any>", "#include <map>"),
        )
    }

    @Test
    fun `should throw on a reserved namespace`() {
        generator = CplusplusGenerator(CplusplusOptions(namespace = "class"))
        val error = assertFailsWith<IllegalArgumentException> { generator.generate(parseJson("""{ "${'$'}id": "A", "type": "object" }""")) }
        assertEquals("You cannot use reserved C++ keyword (class) as namespace, please use another.", error.message)
    }

    @Test
    fun `complete models include model dependencies and wrap the model in the namespace`() {
        generator = CplusplusGenerator(CplusplusOptions(namespace = "Models"))
        val doc = """
            { "${'$'}id": "Outer", "type": "object", "additionalProperties": false, "required": ["inner"],
              "properties": { "inner": { "${'$'}id": "Inner", "type": "object", "additionalProperties": false, "properties": { "x": { "type": "integer" } } } } }
        """
        val outer = generator.generateCompleteModels(parseJson(doc)).first { it.modelName == "outer" }
        // the referenced model is constrained with the same dependency manager: its `std::optional` include shows up too
        assertEquals("#include <optional>\n#include \"inner.hpp\"\nnamespace Models{\n  struct outer {\n    Models::inner inner;\n  };\n}", outer.result)
    }
}
