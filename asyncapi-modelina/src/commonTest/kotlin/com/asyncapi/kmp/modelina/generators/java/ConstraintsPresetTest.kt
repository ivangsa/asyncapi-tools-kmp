package com.asyncapi.kmp.modelina.generators.java

import com.asyncapi.kmp.modelina.metamodel.JsonSchemaOptions
import com.asyncapi.kmp.modelina.metamodel.ProcessorOptions
import com.asyncapi.kmp.modelina.testing.SnapFile
import com.asyncapi.kmp.modelina.testing.parseJson
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

// Port of test/generators/java/presets/ConstraintsPreset.spec.ts. Inputs: `testing/oracle/cases/java/spec-constraints-*.json`.
class ConstraintsPresetTest {
    private val snap = SnapFile.upstream("generators/java/presets/__snapshots__/ConstraintsPreset.spec.ts.snap")

    private fun key(name: String) = "JAVA_CONSTRAINTS_PRESET $name 1"

    private suspend fun assertCase(name: String, case: String, preset: JavaPreset, dependencies: List<String>) {
        val models = generateSpecCase(case, JavaOptions(presets = listOf(preset)))
        assertEquals(1, models.size)
        assertResultsMatchSnapshot(snap, key(name), models)
        assertEquals(dependencies, models[0].dependencies)
    }

    private fun dependencies(from: String) =
        listOf("import java.util.Map;", "import $from.validation.constraints.*;", "import $from.validation.Valid;")

    @Test
    fun `should render javax constraints annotations by default`() = runTest {
        assertCase(
            "should render javax constraints annotations by default",
            "spec-constraints-should-render-javax-constraints-annotations-by-default",
            javaConstraintsPreset(),
            dependencies("javax"),
        )
    }

    @Test
    fun `should render javax constraints annotations when configured`() = runTest {
        assertCase(
            "should render javax constraints annotations when configured",
            "spec-constraints-should-render-javax-constraints-annotations-when-configured",
            javaConstraintsPreset(JavaConstraintsPresetOptions(useJakarta = false)),
            dependencies("javax"),
        )
    }

    @Test
    fun `should render jakarta constraints annotations from when configured`() = runTest {
        assertCase(
            "should render jakarta constraints annotations from when configured",
            "spec-constraints-jakarta-when-configured",
            javaConstraintsPreset(JavaConstraintsPresetOptions(useJakarta = true)),
            dependencies("jakarta"),
        )
    }

    @Test
    fun `should not render anything when isExtended is true`() = runTest {
        val models = generateSpecCase(
            "spec-constraints-should-not-render-anything-when-isextended-is-true",
            JavaOptions(
                presets = listOf(javaConstraintsPreset()),
                processorOptions = ProcessorOptions(jsonSchema = JsonSchemaOptions(allowInheritance = true)),
            ),
        )
        assertResultsMatchSnapshot(snap, key("should not render anything when isExtended is true"), models)
    }

    @Test
    fun `draft-04 Boolean exclusive bounds add no annotation`() {
        // QUIRK Q72 (fixed): upstream renders `true + 1` = `@Min(2)`.
        val models = JavaGenerator(JavaOptions(presets = listOf(javaConstraintsPreset()))).generate(
            parseJson(
                """{ "${'$'}schema": "http://json-schema.org/draft-04/schema#", "id": "Range", "type": "object",
                "properties": { "low": { "type": "integer", "minimum": 5, "exclusiveMinimum": true } } }""",
            ),
        )
        val result = models.single().result
        assertEquals(true, "@Min(5)" in result, result)
        assertEquals(false, "@Min(2)" in result, result)
    }
}
