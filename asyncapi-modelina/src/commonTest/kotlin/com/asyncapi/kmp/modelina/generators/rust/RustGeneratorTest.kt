package com.asyncapi.kmp.modelina.generators.rust

import com.asyncapi.kmp.modelina.render.PresetHook
import com.asyncapi.kmp.modelina.testing.MockLogger
import com.asyncapi.kmp.modelina.testing.SnapFile
import com.asyncapi.kmp.modelina.testing.assertMatchesSnapshot
import com.asyncapi.kmp.modelina.testing.parseJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// Port of test/generators/rust/RustGenerator.spec.ts.
// Dropped (AsyncAPI 2.x input, D3): `AsyncAPI with polymorphism should render` (covered by the 3.0 oracle case
// `rust/asyncapi-polymorphism`). Upstream's `implementDefault`/`implementNew`/`packageName` complete-model options
// are not options of the generator (ignored upstream): dropped.
class RustGeneratorTest {
    private val snap = SnapFile.upstream("generators/rust/__snapshots__/RustGenerator.spec.ts.snap")
    private var generator = RustGenerator()

    private fun key(name: String, n: Int = 1) = "RustGenerator $name $n"

    private fun assertSingleModel(name: String, doc: String) {
        val models = generator.generate(parseJson(doc))
        assertEquals(1, models.size)
        assertMatchesSnapshot(snap, key(name), models[0].result)
    }

    private val addressDoc = """
        {
          "${'$'}id": "_address",
          "type": "object",
          "properties": {
            "street_name": { "type": "string" },
            "city": { "type": "string", "description": "City description" },
            "state": { "type": "string" },
            "house_number": { "type": "number" },
            "marriage": { "type": "boolean", "description": "Status if marriage live in given house" },
            "members": { "oneOf": [{ "type": "string" }, { "type": "number" }, { "type": "boolean" }] },
            "tuple_type": { "type": "array", "items": [{ "type": "string" }, { "type": "number" }], "additionalItems": false },
            "array_type": { "type": "array", "items": { "type": "string" }, "additionalItems": false }
          },
          "required": ["street_name", "city", "state", "house_number", "array_type"],
          "additionalProperties": { "type": "string" }
        }
    """

    private val numbersDoc = """{ "${'$'}id": "Numbers", "type": "integer", "enum": [0, 1, 2, 3] }"""

    @Test
    fun `Enum should not render reserved keyword`() = assertSingleModel(
        "Enum should not render reserved keyword",
        """
        { "${'$'}id": "Address", "type": "object",
          "properties": { "enum": { "type": "string" }, "reservedEnum": { "type": "string" } }, "additionalProperties": false }
        """,
    )

    @Test
    fun `Enum should render 'enum' type (integer type)`() = assertSingleModel("Enum should render `enum` type (integer type)", numbersDoc)

    @Test
    fun `Enum should render 'enum' with mixed types (union type)`() = assertSingleModel(
        "Enum should render `enum` with mixed types (union type)",
        """{ "${'$'}id": "Things_123", "enum": ["Texas", 1, "1", false, { "test": "test" }] }""",
    )

    @Test
    fun `Enum should work custom preset for 'enum' type`() {
        generator = RustGenerator(RustOptions(presets = listOf(RustPreset(enumPreset = RustEnumPreset(self = PresetHook { it.content })))))
        assertSingleModel(
            "Enum should work custom preset for `enum` type",
            """{ "${'$'}id": "CustomEnum", "type": "string", "enum": ["Texas", "Alabama", "California"] }""",
        )
    }

    @Test
    fun `Enum should render implement Default for 'enum (default provided)`() {
        val doc = """{ "${'$'}id": "CustomEnum", "type": "string", "default": "Texas", "enum": ["Texas", "Alabama", "California"] }"""
        val models = generator.generateCompleteModels(parseJson(doc), RustCompleteModelOptions())
        assertEquals(1, models.size)
        assertMatchesSnapshot(snap, key("Enum should render implement Default for `enum (default provided)"), models[0].result)
    }

    @Test
    fun `Enum should render enums with translated special characters`() = assertSingleModel(
        "Enum should render enums with translated special characters",
        """{ "${'$'}id": "States", "enum": ["test+", "${'$'}test", "test-", "test?!", "*test"] }""",
    )

    @Test
    fun `Struct & Complete Models should render 'struct' type`() {
        val models = generator.generate(parseJson(addressDoc))
        assertEquals(3, models.size)
        for (n in 1..3) assertMatchesSnapshot(snap, key("Struct & Complete Models should render `struct` type", n), models[n - 1].result)
    }

    @Test
    fun `Struct & Complete Models Should render complete models`() {
        val models = generator.generateCompleteModels(parseJson(addressDoc))
        assertEquals(3, models.size)
        for (n in 1..3) assertMatchesSnapshot(snap, key("Struct & Complete Models Should render complete models", n), models[n - 1].result)
    }

    @Test
    fun `Packaging Should render supporting files`() {
        val output = generator.generateCompleteSupport(parseJson(numbersDoc))
        assertEquals(2, output.size)
        assertMatchesSnapshot(snap, key("Packaging Should render supporting files"), output[0].result)
        assertMatchesSnapshot(snap, key("Packaging Should render supporting files", 2), output[1].result)
        assertEquals(listOf("CargoToml" to "Cargo.toml", "lib" to "src/lib.rs"), output.map { it.modelName to it.model.name })
    }

    @Test
    fun `Packaging renders custom package options and a module per split model`() {
        val options = RustCompleteModelOptions(
            packageOptions = RustPackageOptions(packageName = "pets", packageVersion = "1.2.3", authors = listOf("A", "B"), edition = "2021"),
        )
        val (manifest, lib) = generator.generateCompleteSupport(parseJson(addressDoc), options)
        assertTrue(manifest.result.startsWith("[package]\nname = \"pets\"\nversion = \"1.2.3\"\nauthors = [\"A\",\"B\"]\n"))
        assertTrue(manifest.result.contains("\nedition = \"2021\"\n"))
        assertEquals(
            "#[macro_use]\nextern crate serde;\nextern crate serde_json;\n\npub mod address;\npub use self::address::*;\n" +
                "\npub mod members;\npub use self::members::*;\n\npub mod tuple_type;\npub use self::tuple_type::*;",
            lib.result,
        )
    }

    @Test
    fun `renders other root models as empty output with a warning`() {
        val logger = MockLogger()
        generator = RustGenerator(RustOptions(logger = logger))
        val models = generator.generate(parseJson("""{ "${'$'}id": "Str", "type": "string" }"""))
        assertEquals(listOf("" to ""), models.map { it.modelName to it.result })
        logger.warnMock.assertCalledWith("Rust generator, cannot generate this type of model, Str")
    }

    @Test
    fun `unions without discriminator are untagged with a warning`() {
        val logger = MockLogger()
        generator = RustGenerator(RustOptions(logger = logger))
        generator.generate(parseJson(addressDoc))
        assertTrue(logger.warnMock.calls.any { (it.firstOrNull() as? String)?.startsWith("Members is a polymorphic schema") == true })
    }
}
