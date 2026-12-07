package com.asyncapi.kmp.modelina.generators.javascript

import com.asyncapi.kmp.modelina.testing.SnapFile
import com.asyncapi.kmp.modelina.testing.parseJson
import com.asyncapi.kmp.modelina.testing.prettyFormat
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

// Port of test/generators/javascript/preset/ExamplePreset.spec.ts and MarshallingPreset.spec.ts (JS_COMMON_PRESET).
class CommonPresetTest {
    private val exampleSnap = SnapFile.upstream("generators/javascript/preset/__snapshots__/ExamplePreset.spec.ts.snap")
    private val marshallingSnap = SnapFile.upstream("generators/javascript/preset/__snapshots__/MarshallingPreset.spec.ts.snap")

    @Test
    fun `Example function generation should render example function for model`() {
        val doc = """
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
        """
        val generator = JavaScriptGenerator(JavaScriptOptions(presets = listOf(javaScriptCommonPreset(JsCommonPresetOptions(example = true)))))
        val models = generator.generate(parseJson(doc))
        assertEquals(2, models.size)
        val key = "Example function generation should render example function for model"
        // QUIRK Q140 (fixed): static `example()`, nested value `NestedTest.example()` (upstream `.example()`).
        val fixed = { n: Int ->
            exampleSnap["$key $n"].replace("  example(){", "  static example(){")
                .replace("instance.objectProp = .example();", "instance.objectProp = NestedTest.example();")
        }
        assertEquals(fixed(1), prettyFormat(models[0].result))
        assertEquals(fixed(2), prettyFormat(models[1].result))
    }

    @Test
    fun `Marshalling preset should render un-marshal code`() = runTest {
        val doc = """
            {
              "definitions": {
                "NestedTest": { "type": "object", "${'$'}id": "NestedTest", "properties": { "stringProp": { "type": "string" } } }
              },
              "${'$'}id": "Test",
              "type": "object",
              "additionalProperties": { "${'$'}ref": "#/definitions/NestedTest" },
              "required": ["string prop"],
              "properties": { "string prop": { "type": "string" }, "numberProp": { "type": "number" } }
            }
        """
        val generator = JavaScriptGenerator(
            JavaScriptOptions(presets = listOf(javaScriptCommonPreset(JsCommonPresetOptions(marshalling = true)))),
        )
        val models = generator.generateResolvingRefs(parseJson(doc))
        assertEquals(2, models.size)
        val key = "Marshalling preset should render un/marshal code"
        // QUIRK Q3 (fixed): `indent("\n...")` keeps the leading blank line of both unmarshal sections.
        val fixed = { n: Int ->
            marshallingSnap["$key $n"]
                .replace("({});\n\n    if (obj", "({});\n\n\n    if (obj")
                .replace("\n\n\n\n    //Not part", "\n\n\n\n\n    //Not part")
        }
        assertEquals(fixed(1), prettyFormat(models[0].result))
        assertEquals(fixed(2), prettyFormat(models[1].result))
    }
}
