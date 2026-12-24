package com.asyncapi.kmp.modelina.generators.java

import com.asyncapi.kmp.modelina.metamodel.JsonSchemaOptions
import com.asyncapi.kmp.modelina.metamodel.ProcessorOptions
import com.asyncapi.kmp.modelina.testing.SnapFile
import com.asyncapi.kmp.modelina.testing.assertMatchesSnapshot
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// Port of test/generators/java/presets/CommonPreset.spec.ts. Inputs: `testing/oracle/cases/java/spec-common-*.json`.
class CommonPresetTest {
    private val snap = SnapFile.upstream("generators/java/presets/__snapshots__/CommonPreset.spec.ts.snap")

    private fun key(name: String) = "JAVA_COMMON_PRESET $name 1"

    private suspend fun generate(case: String, options: JavaCommonPresetOptions = JavaCommonPresetOptions(), processorOptions: ProcessorOptions = ProcessorOptions()) =
        generateSpecCase(case, JavaOptions(presets = listOf(javaCommonPreset(options)), processorOptions = processorOptions))

    private suspend fun assertCase(name: String, case: String, options: JavaCommonPresetOptions = JavaCommonPresetOptions()) =
        generate(case, options).also {
            assertEquals(1, it.size)
            assertResultsMatchSnapshot(snap, key(name), it)
        }

    @Test
    fun `should render common function in class by common preset`() = runTest {
        assertCase("should render common function in class by common preset", "spec-common-should-render-common-function-in-class-by-common-preset")
    }

    @Test
    fun `should render accurately when there is no additional properties`() = runTest {
        assertCase("should render accurately when there is no additional properties", "spec-common-should-render-accurately-when-there-is-no-additional-properties")
    }

    @Test
    fun `with option should render all functions`() = runTest {
        val models = assertCase("with option should render all functions", "spec-common-with-option-should-render-all-functions")
        assertEquals(listOf("import java.util.Map;", "import java.util.Objects;"), models[0].dependencies)
    }

    @Test
    fun `with option should not render any functions when all 4 options are disabled`() = runTest {
        assertCase(
            "with option should not render any functions when all 4 options are disabled",
            "spec-common-should-not-render-any-functions-when-all-4-options-are-disabled",
            JavaCommonPresetOptions(equal = false, hashCode = false, classToString = false, marshalling = false),
        )
    }

    @Test
    fun `with option should render equals`() = runTest {
        val models = assertCase(
            "with option should render equals",
            "spec-common-with-option-should-render-equals",
            JavaCommonPresetOptions(equal = true, hashCode = false, classToString = false),
        )
        assertEquals(listOf("import java.util.Map;", "import java.util.Objects;"), models[0].dependencies)
    }

    @Test
    fun `with option should render hashCode`() = runTest {
        val models = assertCase(
            "with option should render hashCode",
            "spec-common-with-option-should-render-hashcode",
            JavaCommonPresetOptions(equal = false, hashCode = true, classToString = false),
        )
        assertEquals(listOf("import java.util.Map;", "import java.util.Objects;"), models[0].dependencies)
    }

    @Test
    fun `with option should render classToString`() = runTest {
        val models = assertCase(
            "with option should render classToString",
            "spec-common-with-option-should-render-classtostring",
            JavaCommonPresetOptions(equal = false, hashCode = false, classToString = true),
        )
        assertEquals(listOf("import java.util.Map;"), models[0].dependencies)
    }

    @Test
    fun `with option should render un-marshal`() = runTest {
        val models = generate(
            "spec-common-with-option-should-render-un-marshal",
            JavaCommonPresetOptions(equal = false, hashCode = false, classToString = false, marshalling = true),
        )
        val result = models.single().result
        // QUIRK Q70 (fixed): arrays are unmarshalled element by element; upstream snapshot has `jsonObject.getString[](...)`.
        val arrayBlock = Regex("""if\(jsonObject\.has\("arrayProp"\)\) \{\n[\s\S]*?result\.setArrayProp\(arrayProp\);\n\s*\}""")
        assertTrue(arrayBlock.containsMatchIn(result), result)
        val upstream = result.replace(
            arrayBlock,
            "if(jsonObject.has(\"arrayProp\")) {\n            result.setArrayProp(jsonObject.getString[](\"arrayProp\"));\n          }",
        )
        assertMatchesSnapshot(snap, key("with option should render un/marshal"), upstream)
        assertEquals(listOf("import java.util.Map;", "import java.util.stream;", "import org.json.JSONObject;"), models[0].dependencies)
    }

    @Test
    fun `with option should not render anything when isExtended is true`() = runTest {
        val models = generate(
            "spec-common-with-option-should-not-render-anything-when-isextended-is-true",
            JavaCommonPresetOptions(marshalling = true),
            ProcessorOptions(jsonSchema = JsonSchemaOptions(allowInheritance = true)),
        )
        assertResultsMatchSnapshot(snap, key("with option should not render anything when isExtended is true"), models)
    }
}
