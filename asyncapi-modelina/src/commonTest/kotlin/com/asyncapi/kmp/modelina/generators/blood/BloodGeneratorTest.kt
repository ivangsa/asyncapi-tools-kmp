package com.asyncapi.kmp.modelina.generators.blood

import com.asyncapi.kmp.modelina.metamodel.EnumModel
import com.asyncapi.kmp.modelina.metamodel.EnumValueModel
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import com.asyncapi.kmp.modelina.metamodel.MetaModelOptions
import com.asyncapi.kmp.modelina.render.PresetHook
import com.asyncapi.kmp.modelina.testing.MockLogger
import com.asyncapi.kmp.modelina.testing.fileExists
import com.asyncapi.kmp.modelina.testing.parseAsyncApi
import com.asyncapi.kmp.modelina.testing.parseJson
import com.asyncapi.kmp.modelina.testing.readTextFileLf
import com.asyncapi.kmp.modelina.testing.withTempDirectory
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BloodGeneratorTest {
    private val logger = MockLogger()

    private fun warnings(): List<String> = logger.warnMock.calls.map { it.first() as String }.filter { it.startsWith("Blood:") }

    /** The code of each model of a JSON Schema. */
    private fun generate(schema: String, options: BloodOptions = BloodOptions()): Map<String, String> =
        BloodGenerator(options.copy(logger = logger)).generate(parseJson(schema)).associate { it.modelName to it.result }

    private fun property(schema: String, options: BloodOptions = BloodOptions()): Map<String, String> =
        generate("""{"${'$'}id": "Root", "type": "object", "properties": {"x": $schema}}""", options)

    @Test
    fun `an enum or a union without values is any value`() {
        assertContains(property("""{"title": "E", "enum": [null]}""").getValue("Root"), "pub x: std.FieldPatch<std.json.Value>")
        assertContains(property("""{"title": "E", "enum": []}""").getValue("Root"), "pub x: std.FieldPatch<std.json.Value>")
        assertTrue(warnings().any { "it is any JSON value" in it }, warnings().toString())
    }

    @Test
    fun `an empty object is an empty struct`() {
        val code = property("""{"title": "Empty", "type": "object", "additionalProperties": false}""")
        assertEquals("@derive(std.Json, Eq, Show)\npub struct Empty {}", code["Empty"])
    }

    @Test
    fun `an empty key has no Blood name`() {
        val error = assertFailsWith<IllegalArgumentException> { generate("""{"${'$'}id": "Root", "type": "object", "properties": {"": {"type": "string"}}}""") }
        assertContains(error.message!!, "a property with an empty key")
    }

    @Test
    fun `a root that has no type of its own is not generated`() {
        assertEquals(setOf(""), generate("""{"${'$'}id": "Root", "type": "array", "items": {"type": "string"}}""").keys)
        assertContains(warnings().single(), "Root is Vec<str>")
    }

    @Test
    fun additionalProperties() {
        fun hasMap(keyword: String, mode: BloodAdditionalProperties): Boolean {
            val schema = """{"${'$'}id": "Root", "type": "object", "properties": {"x": {"type": "string"}}$keyword}"""
            return "additional_properties: Map" in generate(schema, BloodOptions(additionalProperties = mode)).getValue("Root")
        }
        val silent = ""
        val yes = """, "additionalProperties": true"""
        val typed = """, "additionalProperties": {"type": "integer"}"""
        val pattern = """, "patternProperties": {"^x-": {"type": "string"}}"""
        val inherited = """, "allOf": [{"type": "object", "additionalProperties": true}]"""
        val no = """, "additionalProperties": false"""
        val declared = BloodAdditionalProperties.DECLARED
        assertEquals(listOf(false, true, true, true, true, false), listOf(silent, yes, typed, pattern, inherited, no).map { hasMap(it, declared) })
        assertEquals(listOf(true, true, false), listOf(silent, yes, no).map { hasMap(it, BloodAdditionalProperties.ALL) })
        assertEquals(listOf(false, false, false), listOf(silent, yes, no).map { hasMap(it, BloodAdditionalProperties.NONE) })
    }

    // Unions

    private val untagged = """{"title": "U", "oneOf": [
        {"title": "A", "type": "object", "properties": {"a": {"type": "string"}}},
        {"title": "B", "type": "object", "properties": {"b": {"type": "string"}}},
        {"title": "C", "type": "object", "required": ["c"], "properties": {"c": {"type": "string"}}}
    ]}"""

    @Test
    fun `warns about each pair of types that a value can fit`() {
        property(untagged)
        assertEquals(listOf("Blood: the union U cannot always tell A from B: a value that fits two types is refused"), warnings())
    }

    @Test
    fun `two members with the same type are one variant`() {
        val code = property("""{"title": "U", "oneOf": [{"type": "string"}, {"type": "string", "format": "date"}, {"type": "integer"}]}""")
        assertContains(code.getValue("U"), "pub enum U { String { value: str }, Integer { value: i64 } }")
        assertContains(warnings().single(), "are the same Blood type str")
    }

    /** An OpenAPI document whose union `Shape` has `Circle`, with [circle], and `Square`. */
    private fun shapes(circle: String, mapping: String, options: BloodOptions = BloodOptions()): Map<String, String> = generate(
        """{"openapi": "3.0.3", "paths": {"/": {"get": {"responses": {"200": {"content": {"application/json": {"schema": {
            "title": "Shape", "discriminator": {"propertyName": "kind", "mapping": {$mapping "square": "#/components/schemas/Square"}},
            "oneOf": [{"title": "Circle", "type": "object", $circle}, {"title": "Square", "type": "object", "required": ["kind"], "properties": {"kind": {"type": "string"}}}]
        }}}}}}}}}""",
        options,
    )

    @Test
    fun `a discriminator that would lose its value is refused`() {
        val error = assertFailsWith<IllegalArgumentException> {
            shapes(""""properties": {"radius": {"type": "number"}}""", """"circle": "Circle", "round": "Circle",""")
        }
        assertEquals(
            "Blood: cannot generate the union Shape: 'circle', 'round' all mean Circle, which does not declare the discriminator 'kind', " +
                "so the value would be lost. Add 'kind' to the schema of Circle.",
            error.message,
        )
    }

    @Test
    fun `a closed payload without the discriminator is refused only with denyUnknownFields`() {
        val circle = """"properties": {"radius": {"type": "number"}}, "additionalProperties": false"""
        assertContains(shapes(circle, "").getValue("Shape"), "Shape.put_tagged(mut out, mut at, \"\\\"kind\\\":\\\"Circle\\\"\", v)")
        val error = assertFailsWith<IllegalArgumentException> { shapes(circle, "", BloodOptions(denyUnknownFields = true)) }
        assertContains(error.message!!, "it refuses every payload")
    }

    @Test
    fun `a payload with more than one value declares them all`() {
        val code = shapes(""""required": ["kind"], "properties": {"kind": {"title": "CircleKind", "enum": ["circle", "round"]}}""", "")
        assertContains(code.getValue("Shape"), "\"circle\" | \"round\" => .Circle(")
        assertContains(code.getValue("CircleKind"), "{ Circle, Round }")
        assertFalse("put_tagged" in code.getValue("Shape"))
    }

    @Test
    fun `members of oneOf beside properties keep their own schema`() = runTest {
        val document = parseAsyncApi(
            """
            asyncapi: 3.0.0
            info: { title: t, version: '1' }
            channels: { c: { address: c, messages: { m: { payload: { ${'$'}ref: '#/components/schemas/Pet' } } } } }
            operations: { o: { action: send, channel: { ${'$'}ref: '#/channels/c' } } }
            components:
              schemas:
                Pet:
                  title: Pet
                  description: Any pet
                  type: object
                  discriminator: petType
                  required: [petType]
                  properties: { petType: { type: string } }
                  oneOf: [ { ${'$'}ref: '#/components/schemas/Fish' }, { ${'$'}ref: '#/components/schemas/Bird' } ]
                Fish: { title: Fish, description: It swims, type: object, properties: { fins: { type: integer } } }
                Bird: { title: Bird, type: object, properties: { wings: { type: integer } } }
            """.trimIndent(),
        )
        val code = BloodGenerator().generate(document).associate { it.modelName to it.result }
        assertContains(code.getValue("Pet"), "\"Fish\" => .Fish(")
        assertContains(code.getValue("Fish"), "/// It swims\n")
        assertFalse("///" in code.getValue("Bird"))
    }

    // Presets

    @Test
    fun `description also as a preset, once`() {
        val schema = """{"${'$'}id": "Root", "description": "Hello", "type": "object", "properties": {}, "additionalProperties": false}"""
        val expected = "/// Hello\n@derive(std.Json, Eq, Show)\npub struct Root {}"
        assertEquals(expected, generate(schema)["Root"])
        assertEquals(expected, generate(schema, BloodOptions(presets = listOf(bloodDescriptionPreset())))["Root"])
        assertEquals(expected, generate(schema, BloodOptions(description = false, presets = listOf(bloodDescriptionPreset())))["Root"])
        assertEquals(expected.substringAfter('\n'), generate(schema, BloodOptions(description = false))["Root"])
    }

    @Test
    fun `text of the schema cannot leave a comment or a string`() {
        val code = property("""{"type": "string", "description": "a\nb\r\nc \u0000 d\u2028pub struct Evil {}", "examples": ["x\ny"]}""").getValue("Root")
        assertTrue(code.lines().none { it.trim().startsWith("pub struct Evil") || it.trim() == "b" }, code)
        assertContains(code, "Examples: `\"x\\ny\"`")
        assertEquals("\"\\\"\\\\$$\\n\\r\\t\\u{1}é\"", bloodString("\"\\$\n\r\t\u0001é"))
    }

    @Test
    fun `constraints that Blood cannot check are warnings`() {
        val options = BloodOptions(presets = listOf(bloodConstraintsPreset()))
        val code = generate(
            """{"${'$'}id": "Root", "type": "object", "properties": {
                "text": {"type": "string", "pattern": "^a$"},
                "money": {"type": "number", "format": "decimal", "minimum": 1},
                "cents": {"type": "number", "multipleOf": 0.01}, "half": {"type": "number", "multipleOf": 0.5},
                "even": {"type": "integer", "multipleOf": 2}, "small": {"type": "integer", "format": "int8", "maximum": 200, "minimum": 1.5},
                "never": {"type": "integer", "format": "int8", "minimum": 200}, "five": {"type": "integer", "const": 5}
            }}""",
            options,
        ).getValue("Root")
        val expected = listOf("the pattern of 'text'", "minimum of 'money'", "multipleOf 0.01 of 'cents'", "'never' cannot be at least 200 in i8")
        assertEquals(expected.size, warnings().size, warnings().toString())
        for ((part, warning) in expected.zip(warnings())) assertContains(warning, part)
        assertContains(code, "if v % 0.5 != 0.0 {")
        assertContains(code, "if v % 2 != 0 {")
        assertContains(code, "if v < 2 { fail std.json.Bad { at: 0, field: .Some(\"small\"), expected: \"at least 1.5\"")
        assertContains(code, "if v != 5 {")
        assertFalse("200" in code)
    }

    @Test
    fun `transfusion derives Event for the payloads only`() = runTest {
        val document = parseAsyncApi(
            """
            asyncapi: 3.0.0
            info: { title: t, version: '1' }
            channels: { c: { address: c, messages: { m: { payload: { title: Placed, type: object, properties: { line: { title: Line, type: object, properties: { sku: { type: string } } } } } } } } }
            operations: { o: { action: send, channel: { ${'$'}ref: '#/channels/c' } } }
            """.trimIndent(),
        )
        val options = BloodOptions(presets = listOf(bloodTransfusionPreset()))
        val code = BloodGenerator(options).generate(document).associate { it.modelName to it.result }
        assertContains(code.getValue("Placed"), "@derive(std.Json, Eq, Show, events.Event)")
        assertContains(code.getValue("Line"), "@derive(std.Json, Eq, Show)\n")
        assertContains(property("""{"title": "Line", "type": "object", "properties": {}, "additionalProperties": false}""", options).getValue("Line"), "events.Event")
    }

    @Test
    fun `own presets`() {
        val preset = BloodPreset(
            structPreset = BloodStructPreset(field = PresetHook { "// ${it.field.unconstrainedPropertyName}\n${it.content}" }, additionalContent = PresetHook { "// end" }),
            enumPreset = BloodEnumPreset(derive = PresetHook { "${it.content}, Hash" }, item = PresetHook { "${it.content} /* ${it.item.key} */" }),
        )
        val code = property("""{"title": "E", "enum": ["a"]}""", BloodOptions(presets = listOf(preset)))
        assertContains(code.getValue("Root"), "    // x\n")
        assertTrue(code.getValue("Root").endsWith("}\n\n// end"))
        assertEquals("@derive(std.Json, Copy, Eq, Show, Hash)\npub enum E { @std.Json(rename: \"a\") A /* A */ }", code["E"])
    }

    // Files

    private val twoModels = parseJson("""{"${'$'}id": "Order", "type": "object", "properties": {"line": {"title": "Package", "type": "object", "properties": {"a": {"type": "string"}}}}}""")

    @Test
    fun `a package has the models and a manifest`() = withTempDirectory { dir ->
        val written = BloodGenerator().generateToPackage(twoModels, dir, BloodCompleteModelOptions("shop.orders"))
        assertEquals(listOf("Order", "Package", "package"), written.map { it.modelName })
        assertEquals("Package {\n    name: \"shop_orders\"\n    version: \"0.1.0\"\n    toolchain: \"0.0.28\"\n}\n", readTextFileLf("$dir/package.blood"))
        assertTrue(readTextFileLf("$dir/order.blood").startsWith("namespace shop.orders\n\n@derive("))
        assertTrue(fileExists("$dir/package_model.blood"))
    }

    @Test
    fun `a namespace must be a Blood name`() {
        for (namespace in listOf("", "Orders", "a..b", "a-b", "a.match", "1a")) {
            assertFailsWith<IllegalArgumentException>(namespace) { BloodGenerator().generateCompleteModels(twoModels, BloodCompleteModelOptions(namespace)) }
        }
    }

    @Test
    fun `models made by hand never share a file`() {
        fun enumOf(name: String) = EnumModel(name, null, MetaModelOptions(), mutableListOf(EnumValueModel("a", "a")))
        val input = InputMetaModel()
        for (name in listOf("UserEvent", "user_event")) input.models[name] = enumOf(name)
        val error = assertFailsWith<IllegalArgumentException> { BloodGenerator().generateCompleteModels(input) }
        assertContains(error.message!!, "UserEvent, user_event need the same file, user_event.blood")
    }

    @Test
    fun `generating twice gives the same code`() {
        val generator = BloodGenerator()
        val model = generator.process(parseJson("""{"${'$'}id": "Root", "type": "object", "properties": {"u": $untagged, "k": {"const": "k"}}}"""))
        val first = generator.generateCompleteModels(model).map { it.result }
        assertEquals(first, generator.generateCompleteModels(model).map { it.result })
        assertEquals(6, first.size)
    }
}
