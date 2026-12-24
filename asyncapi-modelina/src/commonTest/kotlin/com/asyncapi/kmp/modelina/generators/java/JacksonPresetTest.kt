package com.asyncapi.kmp.modelina.generators.java

import com.asyncapi.kmp.modelina.metamodel.JsonSchemaOptions
import com.asyncapi.kmp.modelina.metamodel.ProcessorOptions
import com.asyncapi.kmp.modelina.testing.SnapFile
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

// Port of test/generators/java/presets/JacksonPreset.spec.ts. Inputs: `testing/oracle/cases/java/spec-jackson-*.json`
// (AsyncAPI 2.6.0 documents converted to 3.0.0, D3). `union handle oneOf with default with AsyncAPI with discriminator`
// uses `type: String` (JS constructor, not JSON): checked by its golden only (JavaGoldensTest).
class JacksonPresetTest {
    private val snap = SnapFile.upstream("generators/java/presets/__snapshots__/JacksonPreset.spec.ts.snap")

    private fun key(name: String) = "JAVA_JACKSON_PRESET $name 1"

    private val options = JavaOptions(presets = listOf(javaJacksonPreset()))

    private suspend fun assertCase(name: String, case: String, dependencies: List<String>? = null) {
        val models = generateSpecCase(case, options)
        assertResultsMatchSnapshot(snap, key(name), models)
        if (dependencies != null) assertEquals(dependencies, models.single().dependencies)
    }

    /** QUIRK Q30 (fixed): see [withoutAdditionalProperties]. */
    private suspend fun assertQ30Case(name: String, case: String) =
        assertResultsMatchSnapshot(snap, key(name), generateSpecCase(case, options).withoutAdditionalProperties())

    @Test
    fun `should render Jackson annotations for class`() = runTest {
        assertCase(
            "should render Jackson annotations for class",
            "spec-jackson-should-render-jackson-annotations-for-class",
            listOf("import java.util.Map;", "import com.fasterxml.jackson.annotation.*;"),
        )
    }

    @Test
    fun `should render Jackson annotations for enum`() = runTest {
        assertCase(
            "should render Jackson annotations for enum",
            "spec-jackson-should-render-jackson-annotations-for-enum",
            listOf("import com.fasterxml.jackson.annotation.*;"),
        )
    }

    @Test
    fun `should render Jackson annotations with default for enum`() = runTest {
        assertCase(
            "should render Jackson annotations with default for enum",
            "spec-jackson-should-render-jackson-annotations-with-default-for-enum",
            listOf("import com.fasterxml.jackson.annotation.*;"),
        )
    }

    @Test
    fun `should not render anything when isExtended is true`() = runTest {
        val models = generateSpecCase(
            "spec-jackson-should-not-render-anything-when-isextended-is-true",
            options.copy(processorOptions = ProcessorOptions(jsonSchema = JsonSchemaOptions(allowInheritance = true))),
        )
        assertResultsMatchSnapshot(snap, key("should not render anything when isExtended is true"), models)
    }

    @Test
    fun `union handle oneOf with AsyncAPI discriminator with Jackson`() = runTest {
        assertCase("union handle oneOf with AsyncAPI discriminator with Jackson", "spec-jackson-union-handle-oneof-with-asyncapi-discriminator-with-jackson")
    }

    @Test
    fun `union handle oneOf with default with AsyncAPI 3_0 with custom discriminator with Jackson`() = runTest {
        assertQ30Case(
            "union handle oneOf with default with AsyncAPI 3.0 with custom discriminator with Jackson",
            "spec-jackson-union-default-asyncapi-3-custom-discriminator",
        )
    }

    @Test
    fun `union handle oneOf with Swagger v2 discriminator with Jackson`() = runTest {
        assertCase("union handle oneOf with Swagger v2 discriminator with Jackson", "spec-jackson-union-handle-oneof-with-swagger-v2-discriminator-with-jackson")
    }

    @Test
    fun `union handle oneOf with OpenAPI v3 discriminator with Jackson`() = runTest {
        assertCase("union handle oneOf with OpenAPI v3 discriminator with Jackson", "spec-jackson-union-handle-oneof-with-openapi-v3-discriminator-with-jackson")
    }

    @Test
    fun `union handle oneOf without discriminator with Jackson deduction`() = runTest {
        assertCase(
            "union handle oneOf without discriminator with Jackson deduction",
            "spec-jackson-union-handle-oneof-without-discriminator-with-jackson-deduction",
        )
    }
}
