package com.asyncapi.kmp.modelina.generators.java

import com.asyncapi.kmp.modelina.metamodel.JsonSchemaOptions
import com.asyncapi.kmp.modelina.metamodel.ProcessorOptions
import com.asyncapi.kmp.modelina.render.PresetHook
import com.asyncapi.kmp.modelina.render.PropertyPresetArgs
import com.asyncapi.kmp.modelina.testing.SnapFile
import com.asyncapi.kmp.modelina.testing.TestPaths
import com.asyncapi.kmp.modelina.testing.assertMatchesSnapshot
import com.asyncapi.kmp.modelina.testing.parseAsyncApi
import com.asyncapi.kmp.modelina.testing.parseJson
import com.asyncapi.kmp.modelina.testing.readTextFileLf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

// Port of test/generators/java/JavaGenerator.spec.ts. Inputs: `oracle/cases/java/spec-generator-*.json` (JavaSpecCases).
// AsyncAPI 2.x documents converted to 3.0.0 (D3); their output equals the upstream 2.x snapshots, except where the spec
// uses `type: String` (JS constructor, not JSON): `allowInheritance with allOf with caching enabled` and
// `when collection type is list and unique items is true` are checked by their goldens only (JavaGoldensTest).
// Dropped: `throw error when allowInheritance enabled with caching disabled` (`disableCache` is internal, D21).
class JavaGeneratorTest {
    private val snap = SnapFile.upstream("generators/java/__snapshots__/JavaGenerator.spec.ts.snap")

    private fun key(name: String) = "JavaGenerator $name 1"

    private suspend fun assertCase(name: String, case: String, options: JavaOptions = JavaOptions()) =
        generateSpecCase(case, options).also { assertResultsMatchSnapshot(snap, key(name), it) }

    /** QUIRK Q30 (fixed): see [withoutAdditionalProperties]. */
    private suspend fun assertQ30Case(name: String, case: String, options: JavaOptions = JavaOptions()) =
        assertResultsMatchSnapshot(snap, key(name), generateSpecCase(case, options).withoutAdditionalProperties())

    private fun inheritance(allowInheritance: Boolean = true) =
        ProcessorOptions(jsonSchema = JsonSchemaOptions(allowInheritance = allowInheritance))

    @Test
    fun `should not render reserved keyword`() = runTest {
        val models = assertCase("should not render reserved keyword", "spec-generator-should-not-render-reserved-keyword")
        assertEquals(1, models.size)
    }

    @Test
    fun `should render 'class' type`() = runTest {
        val models = assertCase("should render `class` type", "spec-generator-should-render-class-type")
        assertEquals(4, models.size)
        assertEquals(listOf("import java.util.Map;"), models[3].dependencies)
    }

    @Test
    fun `should work custom preset for 'class' type`() = runTest {
        val annotate = PresetHook<PropertyPresetArgs<JavaClassRenderer>> {
            "${it.renderer.renderAnnotation("JsonProperty", "\"${it.property.propertyName}\"")}\n${it.content}"
        }
        val generator = JavaGenerator(
            JavaOptions(presets = listOf(JavaPreset(classPreset = JavaClassPreset(property = annotate, getter = annotate, setter = annotate)))),
        )
        val models = generator.generate(
            parseJson("""{ "${'$'}id": "CustomClass", "type": "object", "properties": { "property": { "type": "string" } } }"""),
        )
        assertEquals(1, models.size)
        assertMatchesSnapshot(snap, key("should work custom preset for `class` type"), models[0].result)
        assertEquals(listOf("import java.util.Map;"), models[0].dependencies)
    }

    @Test
    fun `should render 'enum' type (string type)`() = runTest {
        val models = assertCase("should render `enum` type (string type)", "spec-generator-should-render-enum-type-string-type")
        assertEquals(emptyList(), models[0].dependencies)
    }

    @Test
    fun `should render 'enum' type (integer type)`() = runTest {
        val models = assertCase("should render `enum` type (integer type)", "spec-generator-should-render-enum-type-integer-type")
        assertEquals(emptyList(), models[0].dependencies)
    }

    @Test
    fun `should render 'enum' type (union type)`() = runTest {
        val models = assertCase("should render `enum` type (union type)", "spec-generator-should-render-enum-type-union-type")
        assertEquals(emptyList(), models[0].dependencies)
    }

    @Test
    fun `should render custom preset for 'enum' type`() {
        val generator = JavaGenerator(
            JavaOptions(
                presets = listOf(
                    JavaPreset(enumPreset = JavaEnumPreset(self = PresetHook { "${it.renderer.renderAnnotation("EnumAnnotation")}\n${it.content}" })),
                ),
            ),
        )
        val models = generator.generate(
            parseJson("""{ "${'$'}id": "CustomEnum", "type": "string", "enum": ["Texas", "Alabama", "California"] }"""),
        )
        assertEquals(1, models.size)
        assertMatchesSnapshot(snap, key("should render custom preset for `enum` type"), models[0].result)
        assertEquals(emptyList(), models[0].dependencies)
    }

    @Test
    fun `should render enums with translated special characters`() = runTest {
        assertCase("should render enums with translated special characters", "spec-generator-should-render-enums-with-translated-special-characters")
    }

    @Test
    fun `should render List type for collections`() = runTest {
        val models = assertCase(
            "should render List type for collections",
            "spec-generator-should-render-list-type-for-collections",
            JavaOptions(collectionType = JavaCollectionType.LIST),
        )
        assertEquals(listOf("import java.util.List;"), models[0].dependencies)
    }

    @Test
    fun `should render optional for non-required field`() = runTest {
        val models = assertCase(
            "should render optional for non-required field",
            "spec-generator-should-render-optional-for-non-required-field",
            JavaOptions(useOptionalForNullableProperties = true),
        )
        assertEquals(listOf("import java.util.Optional;", "import static java.util.Optional.ofNullable;"), models[0].dependencies)
    }

    @Test
    fun `should not render optional imports when only required field`() = runTest {
        val models = assertCase(
            "should not render optional imports when only required field",
            "spec-generator-should-not-render-optional-imports-when-only-required-field",
            JavaOptions(useOptionalForNullableProperties = true),
        )
        assertNotEquals(listOf("import java.util.Optional;", "import static java.util.Optional.ofNullable;"), models[0].dependencies)
    }

    @Test
    fun `should render import for date, time and duration when used`() = runTest {
        val models = assertCase(
            "should render import for date, time and duration when used",
            "spec-generator-should-render-import-for-date-time-and-duration-when-used",
        )
        assertEquals(listOf("import java.time.LocalDate;", "import java.time.OffsetTime;", "import java.time.Duration;"), models[0].dependencies)
    }

    @Test
    fun `should render models and their dependencies`() = runTest {
        val models = JavaGenerator().generateCompleteModelsResolvingRefs(
            specInput("spec-generator-should-render-models-and-their-dependencies"),
            JavaCompleteModelOptions(packageName = "test.packageName"),
        )
        assertEquals(5, models.size)
        assertMatchesSnapshot(snap, key("should render models and their dependencies"), models.map { it.result })
    }

    @Test
    fun `should throw error when reserved keyword is used in any part of the package name`() = runTest {
        val error = assertFailsWith<IllegalArgumentException> {
            JavaGenerator().generateCompleteModelsResolvingRefs(
                specInput("spec-generator-should-render-models-and-their-dependencies"),
                JavaCompleteModelOptions(packageName = "valid.package.correct.class"),
            )
        }
        assertEquals(
            "You cannot use 'valid.package.correct.class' as a package name, contains reserved keywords: [package, class]",
            error.message,
        )
    }

    @Test
    fun `renders discriminator containing a special character when discriminator has a default`() = runTest {
        assertQ30Case(
            "renders discriminator containing a special character when discriminator has a default",
            "spec-generator-discriminator-special-character-default",
            JavaOptions(useModelNameAsConstForDiscriminatorProperty = true),
        )
    }

    @Test
    fun `when default is used, render field with default should create enum field with default`() = runTest {
        assertQ30Case(
            "when default is used, render field with default should create enum field with default",
            "spec-generator-default-enum-field",
        )
    }

    @Test
    fun `when default is used, render field with default should create enum field without default if invalid`() = runTest {
        assertQ30Case(
            "when default is used, render field with default should create enum field without default if invalid",
            "spec-generator-default-enum-field-invalid",
        )
    }

    @Test
    fun `oneOf discriminator should create an interface`() = runTest {
        assertCase("oneOf/discriminator should create an interface", "spec-generator-oneof-discriminator-should-create-an-interface")
    }
}
