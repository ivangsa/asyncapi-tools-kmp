package com.asyncapi.kmp.modelina.generators.scala

import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import com.asyncapi.kmp.modelina.metamodel.MetaModelOptions
import com.asyncapi.kmp.modelina.metamodel.ObjectModel
import com.asyncapi.kmp.modelina.testing.SnapFile
import com.asyncapi.kmp.modelina.testing.assertMatchesSnapshot
import com.asyncapi.kmp.modelina.testing.parseJson
import kotlin.test.Test
import kotlin.test.assertEquals

// Port of test/generators/scala/presets/DescriptionPreset.spec.ts.
class DescriptionPresetTest {
    private val snap = SnapFile.upstream("generators/scala/presets/__snapshots__/DescriptionPreset.spec.ts.snap")
    private val generator = ScalaGenerator(ScalaOptions(presets = listOf(scalaDescriptionPreset())))

    private fun assertSingleModel(name: String, doc: String) {
        val models = generator.generate(parseJson(doc))
        assertEquals(1, models.size)
        assertMatchesSnapshot(snap, "SCALA_DESCRIPTION_PRESET $name 1", models[0].result)
    }

    @Test
    fun `should render description and examples for class`() = assertSingleModel(
        "should render description and examples for class",
        """
        {
          "${'$'}id": "Clazz",
          "type": "object",
          "description": "Description for class",
          "examples": [{ "prop": "value" }],
          "properties": {
            "prop": { "type": "string", "description": "Description for prop", "examples": ["exampleValue"] },
            "anyProp": { "type": "object", "${'$'}id": "AnyTest", "properties": {}, "description": "AnyTest description" }
          }
        }
        """,
    )

    @Test
    fun `should render description and examples for enum`() = assertSingleModel(
        "should render description and examples for enum",
        """{ "${'$'}id": "Enum", "type": "string", "description": "Description for enum", "examples": ["value"], "enum": ["on", "off"] }""",
    )

    @Test
    fun `renders nothing without a description`() {
        val models = generator.generate(parseJson("""{ "${'$'}id": "Plain", "type": "object", "examples": [1], "additionalProperties": false, "properties": { "a": { "type": "string" } } }"""))
        assertEquals("case class Plain(\n  a: Option[String],\n)", models[0].result)
    }

    @Test
    fun `renders nothing for models without a JSON schema input (Q120)`() {
        val model = ObjectModel("Avro", null, MetaModelOptions(), linkedMapOf())
        val input = InputMetaModel().also { it.models["Avro"] = model }
        assertEquals("class Avro {}", generator.generate(input)[0].result)
    }
}
