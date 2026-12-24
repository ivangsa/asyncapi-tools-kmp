package com.asyncapi.kmp.modelina.generators.java

import com.asyncapi.kmp.modelina.metamodel.JsonSchemaOptions
import com.asyncapi.kmp.modelina.metamodel.ProcessorOptions
import com.asyncapi.kmp.modelina.testing.SnapFile
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

// Port of test/generators/java/presets/DescriptionPreset.spec.ts. Inputs: `testing/oracle/cases/java/spec-description-*.json`
// (the AsyncAPI 2.6.0 document converted to 3.0.0, D3; same output as the 2.x snapshot).
class DescriptionPresetTest {
    private val snap = SnapFile.upstream("generators/java/presets/__snapshots__/DescriptionPreset.spec.ts.snap")

    private fun key(name: String) = "JAVA_DESCRIPTION_PRESET $name 1"

    private val options = JavaOptions(presets = listOf(javaDescriptionPreset()))

    @Test
    fun `should render description and examples for class`() = runTest {
        val models = generateSpecCase("spec-description-should-render-description-and-examples-for-class", options)
        assertEquals(1, models.size)
        assertResultsMatchSnapshot(snap, key("should render description and examples for class"), models)
        assertEquals(listOf("import java.util.Map;"), models[0].dependencies)
    }

    @Test
    fun `should render description and examples for enum`() = runTest {
        val models = generateSpecCase("spec-description-should-render-description-and-examples-for-enum", options)
        assertEquals(1, models.size)
        assertResultsMatchSnapshot(snap, key("should render description and examples for enum"), models)
        assertEquals(emptyList(), models[0].dependencies)
    }

    @Test
    fun `should not render anything when allowInheritance is true and model is discriminator or dictionary`() = runTest {
        val models = generateSpecCase(
            "spec-description-inheritance-discriminator-or-dictionary",
            options.copy(processorOptions = ProcessorOptions(jsonSchema = JsonSchemaOptions(allowInheritance = true))),
        )
        assertResultsMatchSnapshot(
            snap,
            key("should not render anything when allowInheritance is true and model is discriminator or dictionary"),
            models,
        )
    }
}
