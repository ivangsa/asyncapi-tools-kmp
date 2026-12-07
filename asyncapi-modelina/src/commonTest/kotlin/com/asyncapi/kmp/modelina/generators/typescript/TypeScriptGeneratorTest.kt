package com.asyncapi.kmp.modelina.generators.typescript

import com.asyncapi.kmp.modelina.render.PresetHook
import com.asyncapi.kmp.modelina.testing.SnapFile
import com.asyncapi.kmp.modelina.testing.assertMatchesSnapshot
import com.asyncapi.kmp.modelina.testing.parseJson
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

// Port of test/generators/typescript/TypeScriptGenerator.spec.ts.
// Dropped (AsyncAPI 2.x input, D3): describe blocks `AsyncAPI with polymorphism` (2 tests), `Combine oneOf and allOf`,
// `Combine properties and oneOf`, `CloudEvent`, and `if/then/else` `handle if/then/else required properties`.
class TypeScriptGeneratorTest {
    private val snap = SnapFile.upstream("generators/typescript/__snapshots__/TypeScriptGenerator.spec.ts.snap")
    private var generator = TypeScriptGenerator()

    private fun key(name: String) = "TypeScriptGenerator $name 1"

    /** Upstream's common single-model assertions. */
    private fun assertSingleModel(name: String, doc: String) {
        val models = generator.generate(parseJson(doc))
        assertEquals(1, models.size)
        assertMatchesSnapshot(snap, key(name), models[0].result)
        assertEquals(emptyList(), models[0].dependencies)
    }

    private fun addressDoc(id: String) = """
        {
          "${'$'}id": "$id",
          "type": "object",
          "properties": {
            "street_name": { "type": "string" },
            "city": { "type": "string", "description": "City description" },
            "state": { "type": "string" },
            "house_number": { "type": "number" },
            "marriage": { "type": "boolean", "description": "Status if marriage live in given house" },
            "members": { "oneOf": [{ "type": "string" }, { "type": "number" }, { "type": "boolean" }] },
            "tuple_type": { "type": "array", "items": [{ "type": "string" }, { "type": "number" }], "additionalItems": false },
            "tuple_type_with_additional_items": { "type": "array", "items": [{ "type": "string" }, { "type": "number" }], "additionalItems": true },
            "array_type": { "type": "array", "items": { "type": "string" } }
          },
          "patternProperties": { "^S(.?*)test&": { "type": "string" } },
          "required": ["street_name", "city", "state", "house_number", "array_type"]
        }
    """

    @Test
    fun `should not render 'class' with reserved keyword`() = assertSingleModel(
        "should not render `class` with reserved keyword",
        """{ "${'$'}id": "Address", "type": "object", "properties": { "enum": { "type": "string" }, "reservedEnum": { "type": "string" } }, "additionalProperties": false }""",
    )

    @Test
    fun `should render 'class' type`() =
        assertSingleModel("should render `class` type", addressDoc("_address"))

    @Test
    fun `should work custom preset for 'class' type`() {
        generator = TypeScriptGenerator(
            TypeScriptOptions(
                presets = listOf(
                    TypeScriptPreset(
                        classPreset = TsClassPreset(
                            property = PresetHook { "@JsonProperty(\"${it.property.propertyName}\")\n${it.content}" },
                        ),
                    ),
                ),
            ),
        )
        assertSingleModel(
            "should work custom preset for `class` type",
            """{ "${'$'}id": "CustomClass", "type": "object", "properties": { "property": { "type": "string" } } }""",
        )
    }

    @Test
    fun `should render 'interface' type`() {
        generator = TypeScriptGenerator(TypeScriptOptions(modelType = TsModelType.INTERFACE))
        assertSingleModel("should render `interface` type", addressDoc("Address"))
    }

    @Test
    fun `should work custom preset for 'interface' type`() {
        generator = TypeScriptGenerator(
            TypeScriptOptions(presets = listOf(TypeScriptPreset(interfacePreset = TsInterfacePreset(self = PresetHook { it.content })))),
        )
        assertSingleModel(
            "should work custom preset for `interface` type",
            """{ "${'$'}id": "CustomInterface", "type": "object", "properties": { "property": { "type": "string" } } }""",
        )
    }

    @Test
    fun `should render 'enum' type`() = assertSingleModel(
        "should render `enum` type",
        """{ "${'$'}id": "States", "type": "string", "enum": ["Texas", "Alabama", "California"] }""",
    )

    @Test
    fun `should render 'enum' type as 'union' if option enumType = 'union'`() {
        generator = TypeScriptGenerator(TypeScriptOptions(enumType = TsEnumType.UNION))
        assertSingleModel(
            "should render `enum` type as `union` if option enumType = `union`",
            """{ "${'$'}id": "States", "type": "string", "enum": ["Texas", "Alabama", "California"] }""",
        )
    }

    @Test
    fun `should render union 'enum' values`() = assertSingleModel(
        "should render union `enum` values",
        """{ "${'$'}id": "States", "enum": [2, "2", "test", true, { "test": "test" }] }""",
    )

    @Test
    fun `should render enums with translated special characters`() = assertSingleModel(
        "should render enums with translated special characters",
        """{ "${'$'}id": "States", "enum": ["test+", "test", "test-", "test?!", "*test"] }""",
    )

    @Test
    fun `should work custom preset for 'enum' type`() {
        generator = TypeScriptGenerator(
            TypeScriptOptions(presets = listOf(TypeScriptPreset(enumPreset = TsEnumPreset(self = PresetHook { it.content })))),
        )
        assertSingleModel(
            "should work custom preset for `enum` type",
            """{ "${'$'}id": "CustomEnum", "type": "string", "enum": ["Texas", "Alabama", "California"] }""",
        )
    }

    @Test
    fun `should render 'type' type - primitive`() = assertSingleModel(
        "should render `type` type - primitive",
        """{ "${'$'}id": "TypePrimitive", "type": "string" }""",
    )

    @Test
    fun `should render 'type' type - enum`() = assertSingleModel(
        "should render `type` type - enum",
        """{ "${'$'}id": "TypeEnum", "enum": ["Texas", "Alabama", "California", 0, 1, false, true] }""",
    )

    @Test
    fun `should render 'type' type - union`() = assertSingleModel(
        "should render `type` type - union",
        """{ "${'$'}id": "TypeUnion", "type": ["string", "number", "boolean"] }""",
    )

    @Test
    fun `should render 'type' type - array of primitive type`() = assertSingleModel(
        "should render `type` type - array of primitive type",
        """{ "${'$'}id": "TypeArray", "type": "array", "items": { "${'$'}id": "StringArray", "type": "string" } }""",
    )

    @Test
    fun `should render 'type' type - array of union type`() = assertSingleModel(
        "should render `type` type - array of union type",
        """{ "${'$'}id": "TypeArray", "type": "array", "items": { "${'$'}id": "StringArray", "type": ["string", "number", "boolean"] } }""",
    )

    private val completeDoc = """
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
            "array_type": { "type": "array", "items": [{ "type": "string" }, { "type": "number" }] },
            "other_model": { "type": "object", "${'$'}id": "OtherModel", "properties": { "street_name": { "type": "string" } } }
          },
          "patternProperties": { "^S(.?*)test&": { "type": "string" } },
          "required": ["street_name", "city", "state", "house_number", "array_type"]
        }
    """

    private fun assertCompleteModels(name: String, moduleSystem: TsModuleSystem, exportType: TsExportType) {
        generator = TypeScriptGenerator(TypeScriptOptions(moduleSystem = moduleSystem))
        val models = generator.generateCompleteModels(parseJson(completeDoc), TypeScriptCompleteModelOptions(exportType))
        assertEquals(2, models.size)
        assertMatchesSnapshot(snap, "TypeScriptGenerator $name 1", models[0].result)
        assertMatchesSnapshot(snap, "TypeScriptGenerator $name 2", models[1].result)
    }

    @Test
    fun `should render models and their dependencies for CJS module system`() = assertCompleteModels(
        "should render models and their dependencies for CJS module system", TsModuleSystem.CJS, TsExportType.DEFAULT,
    )

    @Test
    fun `should render models and their dependencies for CJS module system with named exports`() = assertCompleteModels(
        "should render models and their dependencies for CJS module system with named exports", TsModuleSystem.CJS, TsExportType.NAMED,
    )

    @Test
    fun `should render models and their dependencies for ESM module system`() = assertCompleteModels(
        "should render models and their dependencies for ESM module system", TsModuleSystem.ESM, TsExportType.DEFAULT,
    )

    @Test
    fun `should render models and their dependencies for ESM module system with named exports`() = assertCompleteModels(
        "should render models and their dependencies for ESM module system with named exports", TsModuleSystem.ESM, TsExportType.NAMED,
    )

    @Test
    fun `generateCompleteModels without options uses default exports`() {
        val models = generator.generateCompleteModels(parseJson(completeDoc))
        assertMatchesSnapshot(snap, "TypeScriptGenerator should render models and their dependencies for ESM module system 1", models[0].result)
    }

    private fun assertAllModels(name: String, doc: String) = runTest {
        val models = generator.generateResolvingRefs(parseJson(doc))
        assertMatchesSnapshot(snap, key(name), models.map { it.result })
    }

    @Test
    fun `if-then-else handle recursive schemas`() = assertAllModels(
        "if/then/else handle recursive schemas",
        """
        {
          "${'$'}schema": "http://json-schema.org/draft-07/schema#",
          "properties": {
            "condition": { "type": "string" },
            "test": { "properties": { "test2": { "type": "string" } } }
          },
          "if": { "properties": { "condition": { "const": "something" } } },
          "then": { "properties": { "test": { "required": ["test2"] } } }
        }
        """,
    )

    @Test
    fun `const should generate a const string`() = assertAllModels(
        "const should generate a const string",
        """
        {
          "${'$'}schema": "http://json-schema.org/draft-07/schema#",
          "type": "object", "title": "LightMeasured", "additionalProperties": false,
          "properties": { "type": { "type": "string", "const": "test" } }
        }
        """,
    )

    @Test
    fun `const should generate a single enum with two values and a string enum`() = assertAllModels(
        "const should generate a single enum with two values and a string enum",
        """
        {
          "${'$'}schema": "http://json-schema.org/draft-07/schema#",
          "type": "object", "title": "LightMeasured", "additionalProperties": false,
          "properties": { "type": { "oneOf": [{ "${'$'}ref": "#/definitions/MyCommonEnums" }, { "const": "MyMessage2" }] } },
          "definitions": { "MyCommonEnums": { "title": "MyCommonEnums", "enum": ["MyMessage", "MyMessage2"] } }
        }
        """,
    )

    @Test
    fun `const should generate a single enum with two values`() = assertAllModels(
        "const should generate a single enum with two values",
        """
        {
          "${'$'}schema": "http://json-schema.org/draft-07/schema#",
          "type": "object", "title": "LightMeasured", "additionalProperties": false,
          "properties": {
            "type": { "const": "MyMessage", "allOf": [{ "${'$'}ref": "#/definitions/MyCommonEnums" }] },
            "type2": { "allOf": [{ "${'$'}ref": "#/definitions/MyCommonEnums" }, { "const": "MyMessage2" }] }
          },
          "definitions": { "MyCommonEnums": { "enum": ["MyMessage", "MyMessage2"] } }
        }
        """,
    )

    // QUIRK Q182 (fixed): not upstream; upstream treats a falsy rendered const (`0`) as no const.
    @Test
    fun `should render a falsy const value returned by a custom constant constraint`() {
        val gen = TypeScriptGenerator(
            TypeScriptOptions(modelType = TsModelType.INTERFACE, constraints = TypeScriptDefaultConstraints.copy(constant = { 0 })),
        )
        val models = gen.generate(
            parseJson("""{ "${'$'}id": "Test", "type": "object", "properties": { "zero": { "type": "integer", "const": 0 } }, "additionalProperties": false }"""),
        )
        assertEquals("interface Test {\n  zero?: 0;\n}", models[0].result)
    }
}
