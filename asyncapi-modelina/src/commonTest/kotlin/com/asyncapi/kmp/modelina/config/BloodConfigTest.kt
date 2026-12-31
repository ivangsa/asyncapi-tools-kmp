package com.asyncapi.kmp.modelina.config

import com.asyncapi.kmp.modelina.generators.blood.BloodAdditionalProperties
import com.asyncapi.kmp.modelina.generators.blood.BloodGenerator
import com.asyncapi.kmp.modelina.generators.blood.BloodOptions
import com.asyncapi.kmp.modelina.generators.blood.BloodPreset
import com.asyncapi.kmp.modelina.generators.blood.bloodConstraintsPreset
import com.asyncapi.kmp.modelina.generators.blood.bloodDescriptionPreset
import com.asyncapi.kmp.modelina.generators.blood.bloodTransfusionPreset
import com.asyncapi.kmp.modelina.testing.listFiles
import com.asyncapi.kmp.modelina.testing.parseJson
import com.asyncapi.kmp.modelina.testing.withTempDirectory
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** Blood in the Modelina config (`LanguageBindings`). */
class BloodConfigTest {
    private val input: Any? = parseJson(
        """{"${'$'}id": "Pet", "description": "A pet", "type": "object", "required": ["name"], "properties": {"name": {"type": "string", "minLength": 1}}}""",
    )

    private fun config(vararg entries: Pair<String, Any?>) = ModelinaConfig.fromMap(mapOf("language" to "blood") + entries)
    private fun code(vararg entries: Pair<String, Any?>): String = ModelinaRunner.generate(config(*entries), input).single().result

    @Test
    fun presets() {
        val factories = mapOf<String, () -> BloodPreset>(
            "constraints" to ::bloodConstraintsPreset, "description" to ::bloodDescriptionPreset, "transfusion" to ::bloodTransfusionPreset,
        )
        assertEquals(factories.keys.toList(), ModelinaPresets.names(ModelinaLanguage.BLOOD))
        for ((name, factory) in factories) {
            assertEquals(BloodGenerator(BloodOptions(presets = listOf(factory()))).generate(input).single().result, code("presets" to listOf(name)), name)
        }
    }

    @Test
    fun options() {
        val options = mapOf("description" to false, "additionalProperties" to "all", "denyUnknownFields" to true)
        val plan = LanguageBindings.of(ModelinaLanguage.BLOOD).plan(config("options" to options), ConfigErrors())!!
        assertEquals(BloodOptions(description = false, additionalProperties = BloodAdditionalProperties.ALL, denyUnknownFields = true), plan.options)
        val error = assertFailsWith<ModelinaConfigException> { config("options" to mapOf("additionalProperties" to "some")).let { ModelinaRunner.generate(it, input) } }
        assertEquals("options.additionalProperties: expected one of: declared, all, none", error.errors.single().toString())
    }

    @Test
    fun `descriptions are on unless the config turns them off`() {
        assertTrue(code().startsWith("/// A pet\n@derive("))
        assertTrue(code("options" to mapOf("description" to false)).startsWith("@derive("))
    }

    @Test
    fun files() = runTest {
        withTempDirectory { dir ->
            ModelinaRunner.generateToFiles(config("completeOptions" to mapOf("namespace" to "zoo")), input, dir)
            assertEquals(listOf("pet.blood"), listFiles(dir))
        }
        val packaged = config("fileOptions" to mapOf("asPackage" to true), "completeOptions" to mapOf("namespace" to "zoo"))
        val files = ModelinaRunner.generateFileContents(packaged, input)
        assertEquals(listOf("pet.blood", "package.blood"), files.map { it.path })
        assertTrue(files[0].content.startsWith("namespace zoo\n") && "name: \"zoo\"" in files[1].content)
    }
}
