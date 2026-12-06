package com.asyncapi.kmp.parser

import com.asyncapi.kmp.parser.testing.assertJsonEquals
import com.asyncapi.kmp.parser.testing.jsonLeaves
import com.asyncapi.kmp.parser.testing.parseJson
import com.asyncapi.kmp.parser.testing.upstreamFile
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame

/**
 * Upstream: openapi-schema-parser `test/parser.spec.ts` (+ behavior of `@openapi-contrib/openapi-schema-to-json-schema`
 * with the parser's options). Dropped (no schema validation in the parser, ajv not ported): `should return Mime Types`,
 * `should validate valid OpenAPI 3`, `should validate invalid OpenAPI 3`, `should validate valid AsyncAPI`,
 * `should validate invalid AsyncAPI`.
 */
class OpenApiToJsonSchemaTest {
    private fun convert(json: String): Map<String, Any?> = OpenApiToJsonSchema.convert(parseJson(json))

    private fun assertConverts(expected: String, input: String) {
        val result = convert(input)
        assertJsonEquals(parseJson(expected), result)
        assertEquals(jsonLeaves(parseJson(expected)), jsonLeaves(result), "key order")
    }

    @Test
    fun `should parse OpenAPI 3`() {
        val message = parseJson(upstreamFile("openapi-schema-parser/test/documents/valid.json")) as Map<*, *>
        assertJsonEquals(parseJson(OUTPUT_VALID), OpenApiToJsonSchema.convert(message["payload"]))
    }

    @Test
    fun `should parse valid AsyncAPI`() = runTest {
        val document = AsyncApiParser.fromText(upstreamFile("openapi-schema-parser/test/documents/valid-asyncapi.yaml"))
            .dereference().convertSchemaFormats().getDocument()
        assertJsonEquals(parseJson(OUTPUT_VALID), document.atPointer("/channels/myChannel/publish/message/payload"))
        assertJsonEquals(parseJson(OUTPUT_VALID), document.atPointer("/components/messages/testMessage/payload"))
        assertEquals(emptyList(), document.parserDiagnostics)
    }

    @Test
    fun `nullable becomes a null type and enum value`() = assertConverts(
        """{"type": ["string", "null"], "enum": ["a", null]}""",
        """{"type": "string", "nullable": true, "enum": ["a"]}""",
    )

    @Test
    fun `nullable without type is only removed`() = assertConverts("""{"description": "d"}""", """{"nullable": true, "description": "d"}""")

    @Test
    fun `numeric formats get their bounds`() {
        assertConverts(
            """{"type": "integer", "format": "int32", "minimum": -2147483648, "maximum": 2147483647}""",
            """{"type": "integer", "format": "int32"}""",
        )
        assertConverts(
            """{"type": "integer", "format": "int64", "minimum": 0, "maximum": 9223372036854775807}""",
            """{"type": "integer", "format": "int64", "minimum": 0}""",
        )
        assertConverts(
            """{"type": "number", "format": "float", "maximum": 1, "minimum": -3.402823669209385e38}""",
            """{"type": "number", "format": "float", "maximum": 1}""",
        )
        assertConverts(
            """{"type": "number", "format": "double", "minimum": -1.7976931348623157e308, "maximum": 1.7976931348623157e308}""",
            """{"type": "number", "format": "double", "minimum": null}""",
        )
    }

    @Test
    fun `byte format gets a base64 pattern, other formats are kept`() {
        assertEquals("^[\\w\\d+\\/=]*$", convert("""{"type": "string", "format": "byte"}""")["pattern"])
        assertConverts("""{"type": "string", "format": "date"}""", """{"type": "string", "format": "date"}""")
    }

    @Test
    fun `required is limited to declared properties and empty keywords are removed`() {
        assertConverts(
            """{"type": "object", "required": ["a"], "properties": {"a": {"type": "string"}}}""",
            """{"type": "object", "required": ["a", "b"], "properties": {"a": {"type": "string"}, "c": 1}}""",
        )
        assertConverts("""{"type": "object"}""", """{"type": "object", "required": ["x"], "properties": {}}""")
    }

    @Test
    fun `unsupported keywords are dropped, the kept ones stay`() = assertConverts(
        """{"type": "string", "discriminator": {"propertyName": "t"}, "readOnly": true, "writeOnly": false, "deprecated": true}""",
        """{"type": "string", "externalDocs": {"url": "u"}, "discriminator": {"propertyName": "t"}, "readOnly": true,
           "writeOnly": false, "deprecated": true, "${'$'}schema": "x"}""",
    )

    @Test
    fun `example becomes examples and xml becomes x-xml`() = assertConverts(
        """{"type": "object", "properties": {"a": {"type": "string", "examples": ["e0", "e"], "x-xml": {"name": "A"}}},
           "examples": [{"a": "x"}]}""",
        """{"type": "object", "example": {"a": "x"}, "properties": {"a": {"type": "string", "examples": ["e0"], "example": "e", "xml": {"name": "A"}}}}""",
    )

    @Test
    fun `combiners, items and additionalProperties are converted`() = assertConverts(
        """{"allOf": [{"type": ["string", "null"]}], "not": {"type": "integer", "format": "int32", "minimum": -2147483648, "maximum": 2147483647},
           "items": {"type": ["number", "null"]}, "additionalProperties": {"examples": [1]}}""",
        """{"allOf": [{"type": "string", "nullable": true}, 5], "not": {"type": "integer", "format": "int32"},
           "items": {"type": "number", "nullable": true}, "additionalProperties": {"example": 1}, "anyOf": null}""",
    )

    @Test
    fun `invalid types are rejected`() {
        val error = assertFailsWith<IllegalArgumentException> { convert("""{"type": "file"}""") }
        assertEquals("Type \"file\" is not a valid type", error.message)
    }

    @Test
    fun `reports invalid types as conversion failures`() = runTest {
        val document = AsyncApiParser.fromText(
            """{"asyncapi": "3.0.0", "info": {"title": "t", "version": "1"}, "channels": {"c": {"messages": {"m": {"payload":
                 {"schemaFormat": "application/vnd.oai.openapi;version=3.0.0", "schema": {"type": "file"}}}}}}}""",
        ).dereference().convertSchemaFormats().getDocument()
        val diagnostic = document.parserDiagnostics.single()
        assertEquals("SCHEMA_FORMAT_CONVERSION_FAILED", diagnostic.code)
        assertEquals("/channels/c/messages/m/payload/schema", diagnostic.pointer)
    }

    @Test
    fun `cycles are preserved`() {
        val node = linkedMapOf<String, Any?>("type" to "object", "nullable" to true)
        node["properties"] = linkedMapOf("self" to node)
        val result = OpenApiToJsonSchema.convert(node)
        assertSame(result, (result["properties"] as Map<*, *>)["self"])
        assertEquals(listOf("object", "null"), result["type"])
    }

    @Test
    fun `every combiner is converted`() {
        // QUIRK Q25 (fixed): upstream leaves `oneOf[0..1]` unconverted after a 2-element `allOf`.
        val result = convert(
            """{"allOf": [{"type": "string"}, {"type": "string"}], "oneOf": [{"type": "string", "nullable": true}, {"type": "integer", "nullable": true}, {"type": "boolean", "nullable": true}]}""",
        )
        assertEquals(
            listOf(listOf("string", "null"), listOf("integer", "null"), listOf("boolean", "null")),
            (result["oneOf"] as List<*>).map { (it as Map<*, *>)["type"] },
        )
    }

    @Test
    fun `the input is not modified`() {
        // QUIRK Q26 (fixed): upstream writes converted schemas into the input's combiner arrays and appends examples
        // to the input's `examples` list.
        val input = parseJson(
            """{"oneOf": [{"type": "string", "nullable": true}], "properties": {"a": {"examples": [1], "example": 2}},
               "patternProperties": {"^x": {"example": 3}}}""",
        )
        val before = jsonLeaves(input)
        OpenApiToJsonSchema.convert(input)
        assertEquals(before, jsonLeaves(input))
    }

    @Test
    fun `items, additionalProperties and not are aliased as schemas`() {
        // QUIRK Q27 (fixed): upstream iterates their keys as if they were maps of schemas.
        assertConverts(
            """{"type": "array", "items": {"type": "object", "properties": {"a": {"type": "string", "examples": ["x"]}}, "examples": [{}]}}""",
            """{"type": "array", "items": {"type": "object", "example": {}, "properties": {"a": {"type": "string", "example": "x"}}}}""",
        )
        assertConverts(
            """{"additionalProperties": {"x-xml": {"name": "v"}}, "not": {"examples": [1]}, "additionalItems": {"examples": [2]}}""",
            """{"additionalProperties": {"xml": {"name": "v"}}, "not": {"example": 1}, "additionalItems": {"example": 2}}""",
        )
    }

    @Test
    fun `xml is renamed on the root schema too`() {
        // QUIRK Q28 (fixed)
        assertConverts("""{"type": "string", "x-xml": {"name": "root"}}""", """{"type": "string", "xml": {"name": "root"}}""")
    }

    private companion object {
        const val OUTPUT_VALID = """{"type":["object","null"],"properties":{"name":{"type":"string"},"discriminatorTest":{"discriminator":{"propertyName":"objectType"},"oneOf":[{"type":"object","properties":{"objectType":{"type":"string"},"prop1":{"type":"string"}}},{"type":"object","properties":{"objectType":{"type":"string"},"prop2":{"type":"string"}}}]},"test":{"type":"object","properties":{"testing":{"type":"string"}}}},"examples":[{"name":"Fran"}]}"""
    }
}
