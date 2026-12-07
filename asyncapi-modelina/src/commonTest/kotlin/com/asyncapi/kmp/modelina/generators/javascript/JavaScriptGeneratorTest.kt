package com.asyncapi.kmp.modelina.generators.javascript

import com.asyncapi.kmp.modelina.render.PresetHook
import com.asyncapi.kmp.modelina.testing.MockLogger
import com.asyncapi.kmp.modelina.testing.SnapFile
import com.asyncapi.kmp.modelina.testing.assertMatchesSnapshot
import com.asyncapi.kmp.modelina.testing.parseJson
import kotlin.test.Test
import kotlin.test.assertEquals

// Port of test/generators/javascript/JavaScriptGenerator.spec.ts (+ the D21 logger warning).
class JavaScriptGeneratorTest {
    private val snap = SnapFile.upstream("generators/javascript/__snapshots__/JavaScriptGenerator.spec.ts.snap")
    private var generator = JavaScriptGenerator()

    private fun key(name: String, n: Int = 1) = "JavaScriptGenerator $name $n"

    private val addressProperties = """
        "street_name": { "type": "string" },
        "city": { "type": "string", "description": "City description" },
        "state": { "type": "string" },
        "house_number": { "type": "number" },
        "marriage": { "type": "boolean", "description": "Status if marriage live in given house" },
        "members": { "oneOf": [{ "type": "string" }, { "type": "number" }, { "type": "boolean" }] },
        "array_type": { "type": "array", "items": [{ "type": "string" }, { "type": "number" }] }
    """

    private fun addressDoc(extraProperties: String = "") = """
        {
          "${'$'}id": "Address",
          "type": "object",
          "properties": { $addressProperties $extraProperties },
          "patternProperties": { "^S(.?*)test&": { "type": "string" } },
          "required": ["street_name", "city", "state", "house_number", "array_type"]
        }
    """

    private val otherModel = """,
        "other_model": {
          "type": "object", "${'$'}id": "OtherModel",
          "properties": { "street_name": { "type": "string" } }, "required": ["street_name"]
        }"""

    @Test
    fun `should not render 'class' with reserved keyword`() {
        val doc = """
            {
              "${'$'}id": "Address",
              "type": "object",
              "properties": { "enum": { "type": "string" }, "reservedEnum": { "type": "string" } },
              "additionalProperties": false,
              "required": ["reservedEnum", "enum"]
            }
        """
        val models = generator.generate(parseJson(doc))
        assertEquals(1, models.size)
        assertMatchesSnapshot(snap, key("should not render `class` with reserved keyword"), models[0].result)
        assertEquals(emptyList(), models[0].dependencies)
    }

    @Test
    fun `should not render enums type`() {
        val doc = """
            { "${'$'}id": "Address", "type": "object", "properties": { "enum": { "type": "string", "enum": ["test", "test2"] } } }
        """
        val models = generator.generate(parseJson(doc))
        assertEquals(1, models.size)
        assertMatchesSnapshot(snap, key("should not render enums type"), models[0].result)
        assertEquals(emptyList(), models[0].dependencies)
    }

    @Test
    fun `should render 'class' type`() {
        val models = generator.generate(parseJson(addressDoc()))
        assertEquals(1, models.size)
        assertMatchesSnapshot(snap, key("should render `class` type"), models[0].result)
        assertEquals(emptyList(), models[0].dependencies)
    }

    @Test
    fun `should not render another type than 'object'`() {
        val logger = MockLogger()
        generator = JavaScriptGenerator(JavaScriptOptions(logger = logger))
        val doc = parseJson("""{ "${'$'}id": "AnyType", "type": ["string", "number"] }""")
        val models = generator.generate(doc)
        assertEquals(1, models.size)
        assertEquals("", models[0].result)
        assertEquals(emptyList(), models[0].dependencies)
        logger.warnMock.assertCalledWith("JS generator, cannot generate model for 'AnyType'")
    }

    @Test
    fun `should work custom preset for 'class' type`() {
        val doc = """
            { "${'$'}id": "CustomClass", "type": "object", "properties": { "property": { "type": "string" } }, "additionalProperties": false }
        """
        generator = JavaScriptGenerator(
            JavaScriptOptions(
                presets = listOf(
                    JavaScriptPreset(
                        classPreset = JsClassPreset(
                            self = PresetHook { "export ${it.content}" },
                            property = PresetHook { "#${it.content}" },
                            ctor = PresetHook { "constructor(input) {\n  this.#property = input.property;\n}" },
                            getter = PresetHook { "get property() { return this.#property; }" },
                            setter = PresetHook { "set property(property) { this.#property = property; }" },
                        ),
                    ),
                ),
            ),
        )
        val models = generator.generate(parseJson(doc))
        assertEquals(1, models.size)
        assertMatchesSnapshot(snap, key("should work custom preset for `class` type"), models[0].result)
        assertEquals(emptyList(), models[0].dependencies)
    }

    @Test
    fun `should render models and their dependencies for CJS module system`() {
        generator = JavaScriptGenerator(JavaScriptOptions(moduleSystem = JsModuleSystem.CJS))
        val models = generator.generateCompleteModels(parseJson(addressDoc(otherModel)))
        assertEquals(2, models.size)
        assertMatchesSnapshot(snap, key("should render models and their dependencies for CJS module system", 1), models[0].result)
        assertMatchesSnapshot(snap, key("should render models and their dependencies for CJS module system", 2), models[1].result)
    }

    @Test
    fun `should render models and their dependencies for ESM module system`() {
        generator = JavaScriptGenerator(JavaScriptOptions(moduleSystem = JsModuleSystem.ESM))
        val models = generator.generateCompleteModels(parseJson(addressDoc(otherModel)))
        assertEquals(2, models.size)
        assertMatchesSnapshot(snap, key("should render models and their dependencies for ESM module system", 1), models[0].result)
        assertMatchesSnapshot(snap, key("should render models and their dependencies for ESM module system", 2), models[1].result)
    }
}
