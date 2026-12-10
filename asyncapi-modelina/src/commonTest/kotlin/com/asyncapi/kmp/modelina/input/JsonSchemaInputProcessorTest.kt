package com.asyncapi.kmp.modelina.input

import com.asyncapi.kmp.modelina.interpreter.arr
import com.asyncapi.kmp.modelina.interpreter.obj
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import com.asyncapi.kmp.modelina.metamodel.ObjectModel
import com.asyncapi.kmp.modelina.metamodel.ProcessorOptions
import com.asyncapi.kmp.modelina.metamodel.StringModel
import com.asyncapi.kmp.modelina.testing.MockLogger
import com.asyncapi.kmp.modelina.testing.TestPaths
import com.asyncapi.kmp.modelina.testing.readJsonFile
import com.asyncapi.kmp.modelina.testing.toPlain
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

// Upstream: test/processors/JsonSchemaInputProcessor.spec.ts
// Dropped (mocks of internals, D20): `Should ignore models which does not have $id` (mocked interpreter);
// "convertSchemaToCommonModel called with the (resolved) input" assertions became assertions on the real models.
class JsonSchemaInputProcessorTest {
    private fun fixture(name: String): Any? =
        readJsonFile("${TestPaths.UPSTREAM_TEST}/processors/JsonSchemaInputProcessor/$name").toPlain()

    private fun assertAddressModel(inputMetaModel: InputMetaModel, inputSchema: Any?) {
        assertSame(inputSchema, inputMetaModel.originalInput)
        assertEquals(listOf("root"), inputMetaModel.models.keys.toList())
        val model = assertIs<ObjectModel>(inputMetaModel.models["root"])
        val street = assertIs<StringModel>(model.properties["street_address"]?.property)
        assertEquals("street_address", street.name)
    }

    // process()

    @Test
    fun `should throw error when trying to process wrong schema`() {
        val e = assertFailsWith<IllegalArgumentException> {
            JsonSchemaInputProcessor().process(obj("\$schema" to "http://json-schema.org/draft-99/schema#"))
        }
        assertEquals("Input is not a JSON Schema, so it cannot be processed.", e.message)
    }

    @Test
    fun `should process draft 7 schemas`() {
        val inputSchema = fixture("draft-7.json")
        val logger = MockLogger()
        assertAddressModel(JsonSchemaInputProcessor().process(inputSchema, ProcessorOptions(logger = logger)), inputSchema)
        assertEquals(
            listOf(
                "Processing input as a JSON Schema Draft 7 document",
                "Completed processing input as JSON Schema draft 7 document",
            ),
            logger.debugMock.calls.map { it[0] },
        )
    }

    @Test
    fun `should process draft 6 schemas`() {
        val inputSchema = fixture("draft-6.json")
        val logger = MockLogger()
        assertAddressModel(JsonSchemaInputProcessor().process(inputSchema, ProcessorOptions(logger = logger)), inputSchema)
        assertEquals(
            listOf(
                "Processing input as a JSON Schema Draft 6 document",
                "Completed processing input as JSON Schema draft 6 document",
            ),
            logger.debugMock.calls.map { it[0] },
        )
    }

    @Test
    fun `should process draft 4 schemas`() {
        val inputSchema = fixture("draft-4.json")
        val logger = MockLogger()
        assertAddressModel(JsonSchemaInputProcessor().process(inputSchema, ProcessorOptions(logger = logger)), inputSchema)
        assertEquals(
            listOf(
                "Processing input as JSON Schema Draft 4 document",
                "Completed processing input as JSON Schema draft 4 document",
            ),
            logger.debugMock.calls.map { it[0] },
        )
    }

    @Test
    fun `should not mutate the input`() {
        val inputSchema = fixture("draft-7.json")
        val before = fixture("draft-7.json")
        JsonSchemaInputProcessor().process(inputSchema)
        assertEquals(before, inputSchema)
    }

    @Test
    fun `should be able to use $ref`() = runTest {
        val inputSchema = fixture("references.json")
        val inputMetaModel = JsonSchemaInputProcessor().processResolvingRefs(inputSchema)
        assertSame(inputSchema, inputMetaModel.originalInput)
        val model = assertIs<ObjectModel>(inputMetaModel.models["root"])
        val street = assertIs<StringModel>(model.properties["street_address"]?.property)
        assertEquals("test", street.name)
        assertEquals(obj("type" to "string", "x-modelgen-inferred-name" to "test"), street.originalInput)
    }

    @Test
    fun `should be able to use $ref when circular`() = runTest {
        val inputSchema = fixture("references_circular.json")
        val inputMetaModel = JsonSchemaInputProcessor().processResolvingRefs(inputSchema)
        val model = assertIs<ObjectModel>(inputMetaModel.models["root"])
        val street = assertIs<ObjectModel>(model.properties["street_address"]?.property)
        assertEquals("test", street.name)
        assertSame(street, street.properties["floor"]?.property)
    }

    @Test
    fun `$ref siblings win over target keys`() = runTest { // OQ2: @apidevtools precedence
        val inputSchema = obj(
            "\$id" to "Root",
            "type" to "object",
            "properties" to obj("a" to obj("\$ref" to "#/definitions/A", "description" to "local")),
            "definitions" to obj("A" to obj("type" to "string", "description" to "target")),
        )
        val model = assertIs<ObjectModel>(JsonSchemaInputProcessor().processResolvingRefs(inputSchema).models["Root"])
        val a = model.properties["a"]!!.property.originalInput as Map<*, *>
        assertEquals("local", a["description"])
    }

    @Test
    fun `dereferencing keeps null values in examples`() = runTest {
        val inputSchema = obj(
            "\$id" to "Root",
            "type" to "object",
            "examples" to arr(null, "a"),
            "properties" to obj("a" to obj("\$ref" to "#/definitions/A")),
            "definitions" to obj("A" to obj("type" to "string")),
        )
        val model = assertIs<ObjectModel>(JsonSchemaInputProcessor().processResolvingRefs(inputSchema).models["Root"])
        assertEquals(arr(null, "a"), (model.originalInput as Map<*, *>)["examples"])
    }

    @Test
    fun `should fail correctly when reference cannot be resolved`() = runTest {
        val e = assertFailsWith<IllegalArgumentException> {
            JsonSchemaInputProcessor().processResolvingRefs(fixture("wrong_references.json"))
        }
        assertTrue(e.message!!.startsWith("Could not dereference \$ref in input, is all the references correct?"), e.message)
    }

    @Test
    fun `should require the suspend entry for input with $ref`() {
        val e = assertFailsWith<UnresolvedRefException> { JsonSchemaInputProcessor().process(fixture("references.json")) }
        assertEquals("#/definitions/test", e.ref)
        assertEquals("#/properties/street_address", e.pointer)
    }

    @Test
    fun `should process root $ref into definitions without the suspend entry`() {
        val schema = obj(
            "definitions" to obj("root" to obj("type" to "object", "properties" to obj("a" to obj("type" to "string")))),
            "\$ref" to "#/definitions/root",
        )
        val model = assertIs<ObjectModel>(JsonSchemaInputProcessor().process(schema).models["root"])
        assertIs<StringModel>(model.properties["a"]?.property)
    }

    // shouldProcess()

    @Test
    fun `should process draft 7 input schema`() {
        val processor = JsonSchemaInputProcessor()
        assertTrue(processor.shouldProcess(obj("\$schema" to "http://json-schema.org/draft-07/schema#")))
        assertTrue(processor.shouldProcess(obj("\$schema" to "http://json-schema.org/draft-07/schema")))
    }

    @Test
    fun `should process draft 6 input schema`() {
        val processor = JsonSchemaInputProcessor()
        assertTrue(processor.shouldProcess(obj("\$schema" to "http://json-schema.org/draft-06/schema#")))
        assertTrue(processor.shouldProcess(obj("\$schema" to "http://json-schema.org/draft-06/schema")))
    }

    @Test
    fun `should process draft 4 input schema`() {
        val processor = JsonSchemaInputProcessor()
        assertTrue(processor.shouldProcess(obj("\$schema" to "http://json-schema.org/draft-04/schema#")))
        assertTrue(processor.shouldProcess(obj("\$schema" to "http://json-schema.org/draft-04/schema")))
    }

    @Test
    fun `should not process input with wrong $schema`() {
        assertEquals(false, JsonSchemaInputProcessor().shouldProcess(obj("\$schema" to "http://json-schema.org/draft-99/schema#")))
    }

    @Test
    fun `should by default process input if $schema is not defined`() {
        assertEquals(true, JsonSchemaInputProcessor().shouldProcess(obj()))
    }

    // dereferenceInputs()

    @Test
    fun `should handle root $ref`() {
        val schema = obj("definitions" to obj("root" to obj("type" to "string")), "\$ref" to "#/definitions/root")
        val dereferencedSchema = JsonSchemaInputProcessor.handleRootReference(schema)
        assertEquals(obj("definitions" to obj("root" to obj("type" to "string")), "type" to "string"), dereferencedSchema)
    }

    @Test
    fun `should handle root $ref that cannot be processed`() {
        val schema = obj(
            "definitions" to obj("root" to obj("definitions" to obj("innerRoot" to obj("type" to "string")))),
            "\$ref" to "#/definitions/root/definitions/innerRoot",
        )
        val e = assertFailsWith<IllegalArgumentException> { JsonSchemaInputProcessor.handleRootReference(schema) }
        assertEquals(
            "Cannot handle input, because it has a root `\$ref`, please manually resolve the first reference.",
            e.message,
        )
    }

    @Test
    fun `should not resolve example containing $ref keyword`() = runTest {
        val example = obj("\$ref" to "#/none/existing/reference")
        val schema = obj("examples" to arr(example), "properties" to obj("\$ref" to obj("type" to "string")))
        val dereferencedSchema = dereferenceInputs(schema, MockLogger(), AbstractInputProcessor.DEFAULT_BASE_URI)
        val examples = (dereferencedSchema as Map<*, *>)["examples"] as List<*>
        assertEquals(obj("\$ref" to "#/none/existing/reference"), examples[0])
    }

    @Test
    fun `should resolve example containing $ref keyword if part of properties`() = runTest {
        val schema = obj(
            "definitions" to obj("reference" to obj("type" to "string")),
            "properties" to obj("\$ref" to obj("\$ref" to "#/definitions/reference")),
        )
        val dereferencedSchema = dereferenceInputs(schema, MockLogger(), AbstractInputProcessor.DEFAULT_BASE_URI)
        val properties = (dereferencedSchema as Map<*, *>)["properties"] as Map<*, *>
        assertEquals(obj("type" to "string"), properties["\$ref"])
    }

    // convertSchemaToCommonModel()

    @Test
    fun `should fail to interpret a false schema`() {
        val e = assertFailsWith<IllegalArgumentException> { JsonSchemaInputProcessor.convertSchemaToCommonModel(false) }
        assertEquals("Could not interpret schema to internal model", e.message)
    }

    // reflectSchemaName()

    @Test
    fun `should work`() {
        val schema = obj(
            "properties" to obj(
                "reference" to obj("\$ref" to "#/definitions/def"),
                "prop" to obj("type" to "string"),
                "allOfCase" to obj("allOf" to arr(obj("type" to "string"), obj("type" to "string"))),
                "object" to obj("type" to "object", "properties" to obj("prop" to obj("type" to "string"))),
                "propWithObject" to obj(
                    "type" to "object",
                    "properties" to obj("propWithObject" to obj("type" to "object")),
                ),
            ),
            "patternProperties" to obj("patternProp" to obj("type" to "string")),
            "dependencies" to obj("dep" to obj("type" to "string")),
            "definitions" to obj(
                "def" to obj("type" to "string"),
                "oneOfCase" to obj("oneOf" to arr(obj("type" to "string"), obj("type" to "string"))),
            ),
            "anyOf" to arr(
                obj("type" to "string"),
                obj("type" to "object", "properties" to obj("prop" to obj("type" to "string"))),
            ),
        )
        val expected = JsonSchemaInputProcessor.reflectSchemaNames(schema)
        fun nameAt(vararg path: Any): Any? {
            var node: Any? = expected
            for (p in path) node = if (p is Int) (node as List<*>)[p] else (node as Map<*, *>)[p]
            return (node as Map<*, *>)["x-modelgen-inferred-name"]
        }

        // root
        assertEquals("root", nameAt())
        // properties
        assertNull(nameAt("properties", "reference"))
        assertEquals("prop", nameAt("properties", "prop"))
        assertEquals("allOfCase_allOf_0", nameAt("properties", "allOfCase", "allOf", 0))
        assertEquals("allOfCase_allOf_1", nameAt("properties", "allOfCase", "allOf", 1))
        assertEquals("object", nameAt("properties", "object"))
        assertEquals("object_prop", nameAt("properties", "object", "properties", "prop"))
        assertEquals("propWithObject", nameAt("properties", "propWithObject"))
        assertEquals("propWithObject_propWithObject", nameAt("properties", "propWithObject", "properties", "propWithObject"))
        // patternProperties
        assertEquals("pattern_property_0", nameAt("patternProperties", "patternProp"))
        // dependencies
        assertEquals("dep", nameAt("dependencies", "dep"))
        // definitions
        assertEquals("def", nameAt("definitions", "def"))
        assertEquals("oneOfCase_oneOf_0", nameAt("definitions", "oneOfCase", "oneOf", 0))
        assertEquals("oneOfCase_oneOf_1", nameAt("definitions", "oneOfCase", "oneOf", 1))
        // anyOf
        assertEquals("anyOf_0", nameAt("anyOf", 0))
        assertEquals("anyOf_1", nameAt("anyOf", 1))
        assertEquals("anyOf_1_prop", nameAt("anyOf", 1, "properties", "prop"))
        // input untouched
        assertNull((schema["properties"] as Map<*, *>).let { (it["prop"] as Map<*, *>)["x-modelgen-inferred-name"] })
    }

    @Test
    fun `should number duplicate names`() { // QUIRK Q1 (fixed): upstream names every duplicate `_1`
        val schema = obj(
            "properties" to obj("prop" to obj("type" to "string")),
            "dependencies" to obj("prop" to obj("type" to "string")),
            "definitions" to obj("prop" to obj("type" to "string")),
        )
        val named = JsonSchemaInputProcessor.reflectSchemaNames(schema) as Map<*, *>
        val names = listOf("properties", "dependencies", "definitions").map {
            ((named[it] as Map<*, *>)["prop"] as Map<*, *>)["x-modelgen-inferred-name"]
        }
        assertEquals(listOf("prop", "prop_1", "prop_2"), names)
    }
}
