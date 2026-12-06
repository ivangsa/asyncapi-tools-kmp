package com.asyncapi.kmp.parser

import com.asyncapi.kmp.parser.testing.assertJsonEquals
import com.asyncapi.kmp.parser.testing.jsonLeaves
import com.asyncapi.kmp.parser.testing.parseJson
import com.asyncapi.kmp.parser.testing.upstreamFile
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

/**
 * Upstream: avro-schema-parser `test/avro-schema-parser.spec.ts`.
 * Dropped (no schema validation in the parser, avsc not ported): `should return Mime Types`,
 * `should validate invalid Avro schemas as invalid`, `should validate valid Avro schemas`,
 * `should identify bugs in Avro schemas`, `should validate valid AsyncAPI`, `should validate invalid AsyncAPI`.
 */
class AvroToJsonSchemaTest {
    private fun avro(json: String): Any? = parseJson(json)

    private fun convert(json: String): Map<String, Any?> = AvroToJsonSchema.convert(avro(json))

    private fun fixture(name: String): Map<*, *> =
        parseJson(upstreamFile("avro-schema-parser/test/documents/$name")) as Map<*, *>

    private fun doTest(name: String, expected: String) =
        assertJsonEquals(parseJson(expected), AvroToJsonSchema.convert(fixture(name)["payload"]))

    // --- AvroSchemaParser ---

    @Test
    fun `should parse Avro schema 1_8_2`() = doTest("asyncapi-avro-1.8.2.json", OUTPUT_182)

    @Test
    fun `should parse Avro schema 1_9_0`() = doTest("asyncapi-avro-1.9.0.json", OUTPUT_190)

    @Test
    fun `should parse Avro schema 1_9_0 with a namespace`() =
        doTest("asyncapi-avro-1.9.0-namespace.json", OUTPUT_190.replace("\"Person\"", "\"com.company.Person\""))

    @Test
    fun `should parse Avro schema in kafka bindings`() = runTest {
        val message = upstreamFile("avro-schema-parser/test/documents/asyncapi-avro-1.9.0-bindings.json")
        val document = AsyncApiParser.fromText(
            """{"asyncapi": "2.4.0", "info": {"title": "t", "version": "1"}, "channels": {},
               "components": {"messages": {"m": $message}}}""",
        ).dereference().convertSchemaFormats().getDocument()
        val converted = document.atPointer("/components/messages/m") as Map<*, *>

        assertJsonEquals(parseJson(OUTPUT_190.replace("\"Person\"", "\"com.company.Person\"")), converted["payload"])
        // JSON.stringify comparisons upstream: key order matters.
        assertEquals(jsonLeaves(parseJson(KAFKA_KEY_TRANSFORMED)), jsonLeaves(document.atPointer("/components/messages/m/bindings/kafka/key")))
        assertEquals(jsonLeaves(parseJson(KAFKA_KEY_ORIGINAL)), jsonLeaves(converted["x-parser-original-bindings-kafka-key"]))
    }

    @Test
    fun `should handle additional Avro attributes like`() =
        doTest("asyncapi-avro-1.9.0-additional-attributes.json", OUTPUT_ADDITIONAL_ATTRIBUTES)

    @Test
    fun `Issue #111 should handle pre defined records in schemas`() = doTest("asyncapi-avro-111-1.9.0.json", OUTPUT_111)

    @Test
    fun `Issue #113 should handle pre defined records in top level oneOf schema`() =
        doTest("asyncapi-avro-113-1.9.0.json", OUTPUT_113)

    @Test
    fun `Issue #148 should handle records references in a top level record`() {
        // QUIRK Q19 (fixed): upstream expects `{}` for the names referenced from unions.
        val result = AvroToJsonSchema.convert(fixture("asyncapi-avro-148-1.9.0.json")["payload"])
        assertJsonEquals(parseJson(OUTPUT_148), result)
        val properties = result["properties"] as Map<*, *>
        assertSame(
            ((properties["FieldThatDefineRecordInUnion"] as Map<*, *>)["oneOf"] as List<*>)[0],
            ((properties["FieldThatReuseRecordDefinedInUnion"] as Map<*, *>)["oneOf"] as List<*>)[0],
        )
        assertSame(properties["Record1"], ((properties["FieldThatReuseRecord1"] as Map<*, *>)["oneOf"] as List<*>)[0])
    }

    @Test
    fun `should parse valid AsyncAPI`() = runTest {
        val document = AsyncApiParser.fromText(upstreamFile("avro-schema-parser/test/documents/valid-asyncapi.yaml"))
            .dereference().convertSchemaFormats().getDocument()
        val expected = parseJson(OUTPUT_190)
        assertJsonEquals(expected, document.atPointer("/channels/myChannel/publish/message/payload"))
        assertJsonEquals(expected, document.atPointer("/components/messages/testMessage/payload"))
        assertEquals(emptyList(), document.parserDiagnostics)
    }

    @Test
    fun `should include reused types in required properties`() = runTest {
        val document = AsyncApiParser.fromText(upstreamFile("avro-schema-parser/test/documents/asyncapi-with-reused-enums.yaml"))
            .dereference().convertSchemaFormats().getDocument()
        assertEquals(
            listOf("r1", "r2", "r3", "r5"),
            document.atPointer("/components/messages/example_message/payload/schema/required"),
        )
    }

    // --- avroToJsonSchema() ---

    @Test
    fun `transforms null values`() = assertJsonEquals(avro("""{"type": "null"}"""), convert("""{"type": "null"}"""))

    @Test
    fun `transforms boolean values`() = assertJsonEquals(avro("""{"type": "boolean"}"""), convert("""{"type": "boolean"}"""))

    @Test
    fun `transforms int values`() = assertJsonEquals(avro(INT), convert("""{"type": "int"}"""))

    @Test
    fun `transforms long values`() = assertJsonEquals(avro(LONG), convert("""{"type": "long"}"""))

    @Test
    fun `transforms float values`() =
        assertJsonEquals(avro("""{"type": "number", "format": "float"}"""), convert("""{"type": "float"}"""))

    @Test
    fun `transforms double values`() =
        assertJsonEquals(avro("""{"type": "number", "format": "double"}"""), convert("""{"type": "double"}"""))

    @Test
    fun `transforms bytes values`() =
        assertEquals(mapOf("type" to "string", "pattern" to BYTES_PATTERN), convert("""{"type": "bytes"}"""))

    @Test
    fun `transforms string values`() = assertJsonEquals(avro("""{"type": "string"}"""), convert("""{"type": "string"}"""))

    @Test
    fun `transforms fixed values`() = assertJsonEquals(
        mapOf("type" to "string", "pattern" to BYTES_PATTERN, "minLength" to 5, "maxLength" to 5),
        convert("""{"type": "fixed", "size": 5}"""),
    )

    @Test
    fun `transforms union values`() =
        assertJsonEquals(avro("""{"oneOf": [$INT, {"type": "null"}]}"""), convert("""["null", "int"]"""))

    @Test
    fun `transforms map values`() = assertJsonEquals(
        avro("""{"type": "object", "additionalProperties": $LONG}"""),
        convert("""{"type": "map", "values": "long"}"""),
    )

    @Test
    fun `transforms array values`() =
        assertJsonEquals(avro("""{"type": "array", "items": $LONG}"""), convert("""{"type": "array", "items": "long"}"""))

    @Test
    fun `transforms enum values`() = assertJsonEquals(
        avro("""{"type": "string", "enum": ["one", "two", "three"], "default": "one", "description": "My test enum"}"""),
        convert("""{"type": "enum", "doc": "My test enum", "symbols": ["one", "two", "three"], "default": "one"}"""),
    )

    @Test
    fun `transforms record values`() = assertJsonEquals(
        avro(
            """{"type": "object", "x-parser-schema-id": "MyName", "description": "My test record", "required": ["key1"],
               "properties": {
                 "key1": {"type": "integer", "minimum": $LONG_MIN, "maximum": $LONG_MAX, "description": "Key1 docs"},
                 "key2": {"type": "string", "default": "value2", "description": "Key2 docs"}}}""",
        ),
        convert(
            """{"type": "record", "doc": "My test record", "name": "MyName", "fields": [
                 {"name": "key1", "type": "long", "doc": "Key1 docs"},
                 {"name": "key2", "type": "string", "default": "value2", "doc": "Key2 docs"}]}""",
        ),
    )

    @Test
    fun `assigns default values correctly in types and fields`() {
        assertJsonEquals(
            avro("""{"type": "integer", "minimum": $INT_MIN, "maximum": $INT_MAX, "default": 1}"""),
            convert("""{"type": "int", "default": 1}"""),
        )
        assertJsonEquals(
            avro("""{"type": "object", "properties": {"field1": {"type": "string", "default": "AsyncAPI rocks!"}}}"""),
            convert("""{"type": "record", "fields": [{"name": "field1", "type": "string", "default": "AsyncAPI rocks!"}]}"""),
        )
    }

    @Test
    fun `treats array Avro documents as unions`() = assertJsonEquals(
        avro("""{"oneOf": [{"type": "integer", "minimum": $INT_MIN, "maximum": $INT_MAX, "default": 1}, {"type": "string"}]}"""),
        convert("""[{"type": "int", "default": 1}, "string"]"""),
    )

    @Test
    fun `support record references`() {
        val key1 = """{"description": "Key1 docs", "properties": {"test": {"type": "string"}}, "required": ["test"],
                      "type": "object", "x-parser-schema-id": "recordKey1"}"""
        assertJsonEquals(
            avro(
                """{"description": "My test record", "required": ["key1", "key2"], "type": "object", "x-parser-schema-id": "MyName",
                   "properties": {"key1": $key1,
                     "key2": {"properties": {"recordReference": $key1}, "required": ["recordReference"], "type": "object"}}}""",
            ),
            convert(
                """{"type": "record", "doc": "My test record", "name": "MyName", "fields": [
                     {"name": "key1", "type": {"type": "record", "name": "recordKey1", "doc": "Key1 docs",
                       "fields": [{"type": "string", "name": "test"}]}},
                     {"name": "key2", "type": {"type": "record", "fields": [{"name": "recordReference", "type": "recordKey1"}]}}]}""",
            ),
        )
    }

    // --- supportExampleAttribute ---

    @Test
    fun `transforms example on union values`() = assertJsonEquals(
        avro(
            """{"type": "object", "x-parser-schema-id": "MyName", "properties": {"example": {"oneOf": [
                 {"type": "integer", "minimum": $INT_MIN, "maximum": $INT_MAX, "examples": [3]}, {"type": "null"}]}}}""",
        ),
        convert("""{"type": "record", "name": "MyName", "fields": [{"name": "example", "type": ["null", "int"], "example": 3}]}"""),
    )

    // --- requiredAttributesMapping() ---

    @Test
    fun `support required fields`() {
        val result = convert(
            """{"type": "record", "doc": "My test record", "name": "MyName", "fields": [
                 {"name": "required1", "type": ["int", "long"]},
                 {"name": "required2", "type": ["long"]},
                 {"name": "notRequiredBecauseDefault", "type": "string", "default": "value2"},
                 {"name": "notRequiredBecauseUnionWithNull", "type": ["null", "string"]}]}""",
        )
        assertEquals("object", result["type"])
        assertEquals("MyName", result["x-parser-schema-id"])
        assertEquals("My test record", result["description"])
        assertEquals(listOf("required1", "required2"), result["required"])
    }

    // --- additionalAttributesMapping() ---

    @Test
    fun `support minimum and maximum for float`() = assertJsonEquals(
        avro("""{"type": "number", "format": "float", "minimum": 0, "maximum": 10}"""),
        convert("""{"type": "float", "minimum": 0, "maximum": 10}"""),
    )

    @Test
    fun `support exclusiveMinimum and exclusiveMaximum for float`() = assertJsonEquals(
        avro("""{"type": "number", "format": "float", "exclusiveMinimum": 0, "exclusiveMaximum": 10}"""),
        convert("""{"type": "float", "exclusiveMinimum": 0, "exclusiveMaximum": 10}"""),
    )

    @Test
    fun `support minimum and maximum for double`() = assertJsonEquals(
        avro("""{"type": "number", "format": "double", "minimum": 0, "maximum": 10}"""),
        convert("""{"type": "double", "minimum": 0, "maximum": 10}"""),
    )

    @Test
    fun `support exclusiveMinimum and exclusiveMaximum for double`() = assertJsonEquals(
        avro("""{"type": "number", "format": "double", "exclusiveMinimum": 0, "exclusiveMaximum": 10}"""),
        convert("""{"type": "double", "exclusiveMinimum": 0, "exclusiveMaximum": 10}"""),
    )

    @Test
    fun `support minimum and maximum for long and int`() {
        assertJsonEquals(avro("""{"type": "integer", "minimum": 0, "maximum": 10}"""), convert("""{"type": "long", "minimum": 0, "maximum": 10}"""))
        assertJsonEquals(avro("""{"type": "integer", "minimum": 0, "maximum": 10}"""), convert("""{"type": "int", "minimum": 0, "maximum": 10}"""))
    }

    @Test
    fun `long and int type support exclusiveMinimum and exclusiveMaximum`() {
        listOf("long", "int").forEach { type ->
            val result = convert("""{"type": "$type", "exclusiveMinimum": 0, "exclusiveMaximum": 10}""")
            assertEquals("integer", result["type"])
            assertEquals(0L, result["exclusiveMinimum"])
            assertEquals(10L, result["exclusiveMaximum"])
        }
    }

    @Test
    fun `support pattern, minLength and maxLength for string`() = assertJsonEquals(
        avro("""{"type": "string", "pattern": "${'$'}pattern^", "minLength": 1, "maxLength": 10}"""),
        convert("""{"type": "string", "pattern": "${'$'}pattern^", "minLength": 1, "maxLength": 10}"""),
    )

    @Test
    fun `handle non-negative integer value for minLength and maxLength`() =
        assertJsonEquals(avro("""{"type": "string"}"""), convert("""{"type": "string", "minLength": -1, "maxLength": -110}"""))

    @Test
    fun `support minItems and maxItems for array`() {
        val result = convert("""{"type": "array", "items": "long", "minItems": 0, "maxItems": 10}""")
        assertEquals("integer", (result["items"] as Map<*, *>)["type"])
        assertEquals(0L, result["minItems"])
        assertEquals(10L, result["maxItems"])
    }

    @Test
    fun `support uniqueItems for array`() {
        val result = convert("""{"type": "array", "items": "long", "uniqueItems": true}""")
        assertEquals("integer", (result["items"] as Map<*, *>)["type"])
        assertEquals(true, result["uniqueItems"])
    }

    // --- fixed upstream quirks ---

    @Test
    fun `resolves named types in arrays, maps and unions`() {
        // QUIRK Q19 (fixed)
        val result = convert(
            """{"type": "record", "name": "Root", "fields": [
                 {"name": "address", "type": {"type": "record", "name": "Address", "fields": [{"name": "zip", "type": "string"}]}},
                 {"name": "list", "type": {"type": "array", "items": "Address"}},
                 {"name": "byName", "type": {"type": "map", "values": {"type": "Address"}}},
                 {"name": "maybe", "type": ["null", "Address"]}]}""",
        )
        val properties = result["properties"] as Map<*, *>
        val address = properties["address"]
        assertSame(address, (properties["list"] as Map<*, *>)["items"])
        assertSame(address, (properties["byName"] as Map<*, *>)["additionalProperties"])
        assertSame(address, ((properties["maybe"] as Map<*, *>)["oneOf"] as List<*>)[0])
    }

    @Test
    fun `recursive records become cyclic schemas`() {
        // QUIRK Q19 (fixed)
        val result = convert(
            """{"type": "record", "name": "Node", "fields": [
                 {"name": "value", "type": "string"}, {"name": "next", "type": ["null", "Node"]}]}""",
        )
        val next = (result["properties"] as Map<*, *>)["next"] as Map<*, *>
        assertSame(result, (next["oneOf"] as List<*>)[0])
        assertEquals(listOf("value"), result["required"])
    }

    @Test
    fun `boolean examples keep their value`() {
        // QUIRK Q20 (fixed): upstream maps `true` to `[false]`.
        assertEquals(listOf(true), convert("""{"type": "boolean", "example": true}""")["examples"])
        assertEquals(listOf(true), convert("""{"type": "boolean", "example": "true"}""")["examples"])
        assertEquals(listOf(false), convert("""{"type": "boolean", "example": "no"}""")["examples"])
    }

    @Test
    fun `int examples are parsed like parseInt`() {
        assertEquals(listOf(12L), convert("""{"type": "int", "example": "12abc"}""")["examples"])
        assertEquals(listOf(53003L), convert("""{"type": "int", "example": 53003}""")["examples"])
    }

    @Test
    fun `referenced types are required unless the field has a default`() {
        // QUIRK Q21 (fixed): upstream checks the default of the referenced enum.
        val result = convert(
            """{"type": "record", "name": "R", "fields": [
                 {"name": "a", "type": {"type": "enum", "name": "E", "symbols": ["X", "Y"], "default": "X"}},
                 {"name": "b", "type": "E"},
                 {"name": "c", "type": "E", "default": "Y"}]}""",
        )
        assertEquals(listOf("a", "b"), result["required"])
    }

    @Test
    fun `field names never become schema ids`() {
        // QUIRK Q22 (fixed): upstream tags the `Other` field with `x-parser-schema-id: Other`.
        val result = convert(
            """{"type": "record", "name": "R", "fields": [
                 {"name": "x", "type": {"type": "record", "name": "Other", "fields": []}},
                 {"name": "Other", "type": "string"}]}""",
        )
        assertEquals(mapOf("type" to "string"), (result["properties"] as Map<*, *>)["Other"])
    }

    private companion object {
        const val BYTES_PATTERN = "^[\u0000-\u00ff]*$"
        const val INT_MIN = "-2147483648"
        const val INT_MAX = "2147483647"
        const val LONG_MIN = "-9223372036854775808"
        const val LONG_MAX = "9223372036854775807"
        const val INT = """{"type": "integer", "minimum": $INT_MIN, "maximum": $INT_MAX}"""
        const val LONG = """{"type": "integer", "minimum": $LONG_MIN, "maximum": $LONG_MAX}"""

        const val OUTPUT_182 = """{"type":"object","required":["name","favoriteProgrammingLanguage","address"],"properties":{"name":{"type":"string","examples":["Donkey"]},"age":{"oneOf":[{"type":"integer","minimum":-2147483648,"maximum":2147483647},{"type":"null"}],"default":null},"favoriteProgrammingLanguage":{"type":"string","enum":["JS","Java","Go","Rust","C"]},"address":{"type":"object","x-parser-schema-id":"Address","required":["zipcode"],"properties":{"zipcode":{"type":"integer","minimum":-2147483648,"maximum":2147483647,"examples":[53003]}}}}}"""
        const val OUTPUT_190 = """{"type":"object","required":["name","favoriteProgrammingLanguage","address","someid"],"properties":{"name":{"type":"string","examples":["Donkey"]},"age":{"oneOf":[{"type":"integer","minimum":-2147483648,"maximum":2147483647,"examples":[123]},{"type":"null"}],"default":null},"favoriteProgrammingLanguage":{"type":"string","enum":["JS","Java","Go","Rust","C"],"default":"JS"},"address":{"type":"object","x-parser-schema-id":"Address","required":["zipcode"],"properties":{"zipcode":{"type":"integer","minimum":-2147483648,"maximum":2147483647,"examples":[53003]}}},"someid":{"type":"string","format":"uuid"}},"x-parser-schema-id":"Person"}"""
        const val KAFKA_KEY_TRANSFORMED = """{"type":"object","required":["name","favoriteProgrammingLanguage","address","someid"],"properties":{"name":{"type":"string","examples":["Donkey"]},"age":{"oneOf":[{"type":"integer","minimum":-2147483648,"maximum":2147483647,"examples":[123]},{"type":"null"}],"default":null},"favoriteProgrammingLanguage":{"type":"string","enum":["JS","Java","Go","Rust","C"],"default":"JS"},"address":{"type":"object","required":["zipcode"],"properties":{"zipcode":{"type":"integer","minimum":-2147483648,"maximum":2147483647,"examples":[53003]}},"x-parser-schema-id":"Address"},"someid":{"type":"string","format":"uuid"}},"x-parser-schema-id":"com.company.Person"}"""
        const val KAFKA_KEY_ORIGINAL = """{"name":"Person","namespace":"com.company","type":"record","fields":[{"name":"name","type":"string","example":"Donkey"},{"name":"age","type":["null","int"],"default":null,"example":123},{"name":"favoriteProgrammingLanguage","type":{"name":"ProgrammingLanguage","type":"enum","symbols":["JS","Java","Go","Rust","C"],"default":"JS"}},{"name":"address","type":{"name":"Address","type":"record","fields":[{"name":"zipcode","type":"int","example":53003}]}},{"name":"someid","type":"string","logicalType":"uuid"}]}"""
        const val OUTPUT_ADDITIONAL_ATTRIBUTES = """{"type":"object","required":["name","serialNo","favoriteProgrammingLanguage","certifications","address","weight","height","someid"],"properties":{"name":{"type":"string","examples":["Donkey"],"minLength":0},"serialNo":{"type":"string","minLength":0,"maxLength":50},"email":{"oneOf":[{"type":"string","examples":["donkey@asyncapi.com"],"pattern":"^[\\w-\\.]+@([\\w-]+\\.)+[\\w-]{2,4}${'$'}"},{"type":"null"}]},"age":{"oneOf":[{"type":"integer","minimum":-2147483648,"maximum":2147483647,"examples":[123],"exclusiveMinimum":0,"exclusiveMaximum":200},{"type":"null"}],"default":null},"favoriteProgrammingLanguage":{"type":"string","enum":["JS","Java","Go","Rust","C"],"default":"JS"},"certifications":{"type":"array","items":{"type":"string"},"minItems":1,"maxItems":500,"uniqueItems":true},"address":{"type":"object","x-parser-schema-id":"Address","required":["zipcode"],"properties":{"zipcode":{"type":"integer","minimum":-2147483648,"maximum":2147483647,"examples":[53003]},"country":{"oneOf":[{"type":"string"},{"type":"null"}]}}},"weight":{"type":"number","format":"float","examples":[65.1],"minimum":0,"maximum":500},"height":{"type":"number","format":"double","examples":[1.85],"minimum":0,"maximum":3},"someid":{"type":"string","format":"uuid"}},"x-parser-schema-id":"com.company.Person"}"""
        const val OUTPUT_111 = """{"type":"object","required":["metadata","auth_code","refresh_token","triggered_by"],"properties":{"metadata":{"type":"object","x-parser-schema-id":"com.foo.EventMetadata","required":["id","timestamp"],"properties":{"id":{"type":"string","format":"uuid","description":"Unique identifier for this specific event"},"timestamp":{"type":"integer","minimum":-9223372036854776000,"maximum":9223372036854776000,"description":"Instant the event took place (not necessary when it was published)"},"correlation_id":{"oneOf":[{"type":"string","format":"uuid"},{"type":"null"}],"description":"id of the event that resulted in this\nevent being published (optional)","default":null},"publisher_context":{"oneOf":[{"type":"object","additionalProperties":{"type":"string"}},{"type":"null"}],"description":"optional set of key-value pairs of context to be echoed back\nin any resulting message (like a richer\ncorrelationId.\n\nThese values are likely only meaningful to the publisher\nof the correlated event","default":null}},"description":"Metadata to be associated with every published event"},"auth_code":{"type":"object","x-parser-schema-id":"com.foo.EncryptedString","required":["value","nonce","key"],"properties":{"value":{"type":"string","description":"A sequence of bytes that has been AES encrypted in CTR mode."},"nonce":{"type":"string","description":"A nonce, used by the CTR encryption mode for our encrypted value. Not encrypted, not a secret."},"key":{"type":"string","description":"An AES key, used to encrypt the value field, that has itself been encrypted using RSA."}},"description":"Encrypted auth_code received when user authorizes the app."},"refresh_token":{"type":"object","required":["value","nonce","key"],"properties":{"value":{"type":"string","description":"A sequence of bytes that has been AES encrypted in CTR mode."},"nonce":{"type":"string","description":"A nonce, used by the CTR encryption mode for our encrypted value. Not encrypted, not a secret."},"key":{"type":"string","description":"An AES key, used to encrypt the value field, that has itself been encrypted using RSA."}},"description":"Encrypted auth_code received when user authorizes the app.","x-parser-schema-id":"com.foo.EncryptedString"},"triggered_by":{"type":"string","format":"uuid","description":"ID of the user who triggered this event."}},"description":"An example schema to illustrate the issue","x-parser-schema-id":"com.foo.connections.ConnectionRequested"}"""
        const val OUTPUT_113 = """{"oneOf":[{"type":"object","required":["streetaddress","city"],"properties":{"streetaddress":{"type":"string"},"city":{"type":"string"}},"x-parser-schema-id":"com.example.Address"},{"type":"object","required":["firstname","lastname","address"],"properties":{"firstname":{"type":"string"},"lastname":{"type":"string"},"address":{"type":"object","required":["streetaddress","city"],"properties":{"streetaddress":{"type":"string"},"city":{"type":"string"}},"x-parser-schema-id":"com.example.Address"}},"x-parser-schema-id":"com.example.Person"}]}"""
        // Upstream expects `{}` for FieldThatReuseRecordDefinedInUnion/FieldThatReuseRecord1 first branches (Q19).
        const val RECORD1 = """{"type":"object","required":["string"],"properties":{"string":{"type":"string","description":"field in Record1"}},"description":"Reused in other fields","x-parser-schema-id":"Record1"}"""
        const val IN_UNION = """{"type":"object","required":["number"],"properties":{"number":{"type":"integer","minimum":0,"maximum":2,"description":"field in RecordDefinedInUnion"}},"x-parser-schema-id":"com.example.model.RecordDefinedInUnion"}"""
        const val OUTPUT_148 = """{"type":"object","required":["Record1","simpleField"],"properties":{"Record1":$RECORD1,"FieldThatDefineRecordInUnion":{"oneOf":[$IN_UNION,{"type":"null"}],"default":null},"FieldThatReuseRecordDefinedInUnion":{"oneOf":[$IN_UNION,{"type":"null"}],"default":null},"FieldThatReuseRecord1":{"oneOf":[$RECORD1,{"type":"null"}],"default":null},"simpleField":{"type":"string"}},"x-parser-schema-id":"com.example.RecordWithReferences"}"""
    }
}
