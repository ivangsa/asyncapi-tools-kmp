package com.asyncapi.kmp.modelina.generators.typescript

import com.asyncapi.kmp.modelina.testing.SnapFile
import com.asyncapi.kmp.modelina.testing.assertMatchesSnapshot
import com.asyncapi.kmp.modelina.testing.parseJson
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

// Port of test/generators/typescript/preset/ExamplePreset.spec.ts and MarshallingPreset.spec.ts (TS_COMMON_PRESET).
class CommonPresetTest {
    @Test
    fun `Example function generation should render example function for model`() {
        val snap = SnapFile.upstream("generators/typescript/preset/__snapshots__/ExamplePreset.spec.ts.snap")
        val generator = TypeScriptGenerator(TypeScriptOptions(presets = listOf(typeScriptCommonPreset(TsCommonPresetOptions(example = true)))))
        val models = generator.generate(
            parseJson(
                """
                {
                  "${'$'}id": "Test",
                  "type": "object",
                  "additionalProperties": true,
                  "required": ["string prop"],
                  "properties": {
                    "string prop": { "type": "string" },
                    "numberProp": { "type": "number" },
                    "objectProp": { "type": "object", "${'$'}id": "NestedTest", "properties": { "stringProp": { "type": "string" } } }
                  },
                  "patternProperties": { "^S(.?)test": { "type": "string" } }
                }
                """,
            ),
        )
        assertEquals(2, models.size)
        assertMatchesSnapshot(snap, "Example function generation should render example function for model 1", models[0].result)
        assertMatchesSnapshot(snap, "Example function generation should render example function for model 2", models[1].result)
    }

    @Test
    fun `Marshalling preset should render un-marshal code`() = runTest {
        val snap = SnapFile.upstream("generators/typescript/preset/__snapshots__/MarshallingPreset.spec.ts.snap")
        val generator = TypeScriptGenerator(TypeScriptOptions(presets = listOf(typeScriptCommonPreset(TsCommonPresetOptions(marshalling = true)))))
        val models = generator.generateResolvingRefs(
            parseJson(
                """
                {
                  "definitions": {
                    "NestedTest": { "type": "object", "${'$'}id": "NestedTest", "properties": { "stringProp": { "type": "string" } } }
                  },
                  "${'$'}id": "Test",
                  "type": "object",
                  "additionalProperties": { "oneOf": [{ "${'$'}ref": "#/definitions/NestedTest" }, { "type": "string" }] },
                  "required": ["string prop"],
                  "properties": {
                    "string prop": { "type": "string" },
                    "enumProp": { "${'$'}id": "EnumTest", "enum": ["Some enum String", true, { "test": "test" }, 2] },
                    "numberProp": { "type": "number" },
                    "nestedObject": { "${'$'}ref": "#/definitions/NestedTest" },
                    "unionTest": { "oneOf": [{ "${'$'}ref": "#/definitions/NestedTest" }, { "type": "string" }] },
                    "unionArrayTest": {
                      "type": "array", "additionalItems": false,
                      "items": { "oneOf": [{ "${'$'}ref": "#/definitions/NestedTest" }, { "type": "string" }] }
                    },
                    "arrayTest": { "type": "array", "additionalItems": false, "items": { "${'$'}ref": "#/definitions/NestedTest" } },
                    "primitiveArrayTest": { "type": "array", "additionalItems": false, "items": { "type": "string" } },
                    "tupleTest": {
                      "type": "array", "additionalItems": false,
                      "items": [{ "${'$'}ref": "#/definitions/NestedTest" }, { "type": "string" }]
                    },
                    "constTest": { "type": "string", "const": "TEST" }
                  }
                }
                """,
            ),
        )
        assertEquals(3, models.size)
        for (i in 0..2) assertMatchesSnapshot(snap, "Marshalling preset should render un/marshal code ${i + 1}", models[i].result)
    }

    @Test
    fun `default options add nothing`() {
        val doc = parseJson("""{ "${'$'}id": "Test", "type": "object", "properties": { "a": { "type": "string" } } }""")
        val plain = TypeScriptGenerator().generate(doc)[0].result
        val withPreset = TypeScriptGenerator(TypeScriptOptions(presets = listOf(typeScriptCommonPreset()))).generate(doc)[0].result
        assertEquals(plain, withPreset)
    }
}
