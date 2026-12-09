package com.asyncapi.kmp.generator.sampler

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Upstream: openapi-sampler 1.3.1 `test/integration.spec.js`, `test/unit/{array,number,object,string}.spec.js`.
 * Names = upstream titles (a title repeated upstream is ported once). Dropped: the ajv/regex validity checks of
 * `string.spec.js` (exact values are asserted instead), `Date.parse` checks (the exact date is asserted), the
 * mocha/chai/sinon setup.
 */
class OpenApiSamplerTest {
    private fun traversal(options: SamplerOptions = SamplerOptions()) = Traversal(options, null)

    // ---- unit/array.spec.js
    @Test
    fun `sampleArray should return empty array by default`() {
        assertEquals(emptyList<Any?>(), traversal().sampleArray(emptyMap(), null))
    }

    @Test
    fun `sampleArray should return elements of correct type`() {
        assertSameValue(listOf(0), traversal().sampleArray(mapOf("items" to mapOf("type" to "number")), null))
        assertSameValue(listOf(0), traversal().sampleArray(mapOf("contains" to mapOf("type" to "number")), null))
    }

    @Test
    fun `sampleArray should return correct number of elements based on maxItems`() {
        assertEquals(emptyList<Any?>(), traversal().sampleArray(mapOf("items" to mapOf("type" to "number"), "maxItems" to 0), null))
    }

    @Test
    fun `sampleArray should return correct number of elements based on minItems`() {
        assertSameValue(listOf(0, 0, 0), traversal().sampleArray(mapOf("items" to mapOf("type" to "number"), "minItems" to 3), null))
    }

    @Test
    fun `sampleArray should correctly sample tuples`() {
        val tuple = listOf(mapOf("type" to "number"), mapOf("type" to "string"), emptyMap<String, Any?>())
        assertSameValue(listOf(0, "string", null), traversal().sampleArray(mapOf("items" to tuple), null))
    }

    @Test
    fun `sampleArray should correctly sample tuples for 3_1`() {
        val tuple = listOf(mapOf("type" to "number"), mapOf("type" to "string"), emptyMap<String, Any?>())
        assertSameValue(listOf(0, "string", null), traversal().sampleArray(mapOf("prefixItems" to tuple), null))
    }

    // ---- unit/number.spec.js
    @Test
    fun `sampleNumber should return 0 by default`() {
        assertSameValue(0, sampleNumber(emptyMap()))
    }

    @Test
    fun `sampleNumber should return minimum if minimum is specified`() {
        assertSameValue(3, sampleNumber(mapOf("minimum" to 3)))
    }

    @Test
    fun `sampleNumber should return minimum +1 for exclusiveMinimum`() {
        assertSameValue(4, sampleNumber(mapOf("minimum" to 3, "exclusiveMinimum" to true)))
    }

    @Test
    fun `sampleNumber should return maximum if maximum is negative`() {
        assertSameValue(-3, sampleNumber(mapOf("maximum" to -3)))
    }

    @Test
    fun `sampleNumber should return maximum -1 if maximum is negative and exclusiveMaximum`() {
        assertSameValue(-4, sampleNumber(mapOf("maximum" to -3, "exclusiveMaximum" to true)))
        assertSameValue(
            -1,
            sampleNumber(mapOf("maximum" to -3, "exclusiveMaximum" to true, "minimum" to 1, "exclusiveMinimum" to true)),
        )
    }

    @Test
    fun `sampleNumber should return minimum if both minimum and maximum are specified`() {
        assertSameValue(3, sampleNumber(mapOf("maximum" to 10, "minimum" to 3)))
    }

    @Test
    fun `sampleNumber should return exclusiveMinimum + 1 if exclusiveMinimum is specified for draft v7`() {
        assertSameValue(4, sampleNumber(mapOf("exclusiveMinimum" to 3)))
    }

    @Test
    fun `sampleNumber should return exclusiveMaximum - 1 if exclusiveMaximum is specified for draft v7`() {
        assertSameValue(-4, sampleNumber(mapOf("exclusiveMaximum" to -3)))
    }

    @Test
    fun `sampleNumber should return middle point if boundary integer is not possible for draft v7`() {
        assertSameValue(2.5, sampleNumber(mapOf("exclusiveMinimum" to 2, "exclusiveMaximum" to 3)))
    }

    @Test
    fun `sampleNumber should return closer to minimum possible int for draft v7`() {
        assertSameValue(2, sampleNumber(mapOf("minimum" to 2, "maximum" to 3)))
        assertSameValue(9, sampleNumber(mapOf("exclusiveMinimum" to 8, "exclusiveMaximum" to 13)))
    }

    // ---- unit/object.spec.js
    private fun sampleObject(schema: Map<String, Any?>, options: SamplerOptions = SamplerOptions()) =
        traversal(options).sampleObject(schema, null)

    @Test
    fun `sampleObject should return emtpy object by default`() {
        assertEquals(emptyMap<String, Any?>(), sampleObject(emptyMap()))
    }

    @Test
    fun `sampleObject should instantiate all properties`() {
        val schema = mapOf("properties" to mapOf("a" to mapOf("type" to "string"), "b" to mapOf("type" to "integer")))
        assertSameValue(mapOf("a" to "string", "b" to 0), sampleObject(schema))
    }

    @Test
    fun `sampleObject should skip readonly properties if skipReadOnly=true`() {
        val schema = mapOf("properties" to mapOf("a" to mapOf("type" to "string"), "b" to mapOf("type" to "integer", "readOnly" to true)))
        assertSameValue(mapOf("a" to "string"), sampleObject(schema, SamplerOptions(skipReadOnly = true)))
    }

    private fun nestedAnnotated(annotation: String) = mapOf(
        "properties" to mapOf(
            "a" to mapOf("type" to "string"),
            "b" to mapOf(
                "type" to "object",
                "properties" to mapOf(
                    "b1" to mapOf("type" to "number", annotation to true),
                    "b2" to mapOf("type" to "number"),
                ),
            ),
        ),
    )

    @Test
    fun `sampleObject should skip readonly properties in nested objects if skipReadOnly=true`() {
        assertSameValue(
            mapOf("a" to "string", "b" to mapOf("b2" to 0)),
            sampleObject(nestedAnnotated("readOnly"), SamplerOptions(skipReadOnly = true)),
        )
    }

    private fun oneOfObject(annotation: String) = mapOf(
        "properties" to mapOf(
            "a" to mapOf("type" to "string"),
            "b" to mapOf(
                "type" to "object",
                "oneOf" to listOf(
                    mapOf("type" to "object", "properties" to mapOf("c" to mapOf("type" to "string"))),
                    mapOf("type" to "object", "properties" to mapOf("d" to mapOf("type" to "string"))),
                ),
                annotation to true,
            ),
        ),
    )

    @Test
    fun `sampleObject should skip readonly properties in oneOfs if skipReadOnly=true`() {
        assertSameValue(mapOf("a" to "string"), sampleObject(oneOfObject("readOnly"), SamplerOptions(skipReadOnly = true)))
    }

    @Test
    fun `sampleObject should skip writeonly properties if writeonly=true`() {
        val schema = mapOf("properties" to mapOf("a" to mapOf("type" to "string"), "b" to mapOf("type" to "integer", "writeOnly" to true)))
        assertSameValue(mapOf("a" to "string"), sampleObject(schema, SamplerOptions(skipWriteOnly = true)))
    }

    @Test
    fun `sampleObject should skip writeonly properties in nested objects if writeonly=true`() {
        assertSameValue(
            mapOf("a" to "string", "b" to mapOf("b2" to 0)),
            sampleObject(nestedAnnotated("writeOnly"), SamplerOptions(skipWriteOnly = true)),
        )
    }

    @Test
    fun `sampleObject should skip writeonly properties in oneOfs if skipReadOnly=true`() {
        assertSameValue(mapOf("a" to "string"), sampleObject(oneOfObject("writeOnly"), SamplerOptions(skipWriteOnly = true)))
    }

    @Test
    fun `sampleObject should should instantiate 2 additionalProperties`() {
        assertSameValue(
            mapOf("property1" to "string", "property2" to "string"),
            sampleObject(mapOf("additionalProperties" to mapOf("type" to "string"))),
        )
    }

    @Test
    fun `sampleObject should use custom property name when x-additionalPropertiesName is defined`() {
        val schema = mapOf("additionalProperties" to mapOf("type" to "string", "x-additionalPropertiesName" to "attribute-name"))
        assertSameValue(mapOf("attribute-name1" to "string", "attribute-name2" to "string"), sampleObject(schema))
    }

    @Test
    fun `sampleObject should skip non-required properties if skipNonRequired=true`() {
        val schema = mapOf(
            "properties" to mapOf("a" to mapOf("type" to "string"), "b" to mapOf("type" to "integer")),
            "required" to listOf("a"),
        )
        assertSameValue(mapOf("a" to "string"), sampleObject(schema, SamplerOptions(skipNonRequired = true)))
    }

    @Test
    fun `sampleObject should pass propertyName context to samplers`() {
        val schema = mapOf(
            "properties" to mapOf(
                "fooId" to mapOf("type" to "string", "format" to "uuid"),
                "barId" to mapOf("type" to "string", "format" to "uuid"),
            ),
        )
        assertSameValue(
            mapOf("fooId" to "fb4274c7-4fcd-4035-8958-a680548957ff", "barId" to "3c966637-4898-4972-9a9d-baefa6cd6c89"),
            sampleObject(schema),
        )
    }

    // ---- unit/string.spec.js
    private fun sampleString(schema: Map<String, Any?>, propertyName: String? = null) = StringSamples.sample(schema, propertyName)

    @Test
    fun `sampleString should return string by default`() {
        assertEquals("string", sampleString(emptyMap()))
    }

    @Test
    fun `sampleString should return string of appropriate length if minLength specified`() {
        assertEquals(20, sampleString(mapOf("minLength" to 20)).length)
    }

    @Test
    fun `sampleString should return string of appropriate length if maxLength specified`() {
        assertEquals(2, sampleString(mapOf("maxLength" to 2)).length)
    }

    @Test
    fun `sampleString should return email for format email`() {
        assertEquals("user@example.com", sampleString(mapOf("format" to "email")))
    }

    @Test
    fun `sampleString should return password for format password`() {
        assertEquals("pa\$\$word", sampleString(mapOf("format" to "password")))
    }

    @Test
    fun `sampleString should return password of appropriate length if minLength specified`() {
        val res = sampleString(mapOf("format" to "password", "minLength" to 20))
        assertEquals("pa\$\$word_", res.substring(0, 9))
        assertEquals(20, res.length)
    }

    @Test
    fun `sampleString should return deterministic date string for format date`() {
        assertEquals("2019-08-24", sampleString(mapOf("format" to "date")))
    }

    @Test
    fun `sampleString should return deterministic date string for format date-time`() {
        assertEquals("2019-08-24T14:15:22Z", sampleString(mapOf("format" to "date-time")))
    }

    @Test
    fun `sampleString should not throw if incorrect maxLength applied to date-time`() {
        assertEquals("2019-08-24T14:15:22Z", sampleString(mapOf("format" to "date-time", "maxLength" to 5)))
    }

    @Test
    fun `sampleString should not throw if incorrect minLength applied to date-time`() {
        assertEquals("2019-08-24T14:15:22Z", sampleString(mapOf("format" to "date-time", "minLength" to 100)))
    }

    @Test
    fun `sampleString should return deterministic time string for format date-time`() {
        assertEquals("14:15:22Z", sampleString(mapOf("format" to "time")))
    }

    @Test
    fun `sampleString should not throw if incorrect maxLength applied to time`() {
        assertEquals("14:15:22Z", sampleString(mapOf("format" to "time", "maxLength" to 5)))
    }

    @Test
    fun `sampleString should not throw if incorrect minLength applied to time`() {
        assertEquals("14:15:22Z", sampleString(mapOf("format" to "time", "minLength" to 100)))
    }

    @Test
    fun `sampleString should return ip for ipv4 format`() {
        assertEquals("192.168.0.1", sampleString(mapOf("format" to "ipv4")))
    }

    @Test
    fun `sampleString should return ipv6 for ipv6 format`() {
        assertEquals("2001:0db8:85a3:0000:0000:8a2e:0370:7334", sampleString(mapOf("format" to "ipv6")))
    }

    @Test
    fun `sampleString should return vaild hostname for hostname format`() {
        assertEquals("example.com", sampleString(mapOf("format" to "hostname")))
    }

    @Test
    fun `sampleString should return vaild URI for uri format`() {
        assertEquals("http://example.com", sampleString(mapOf("format" to "uri")))
    }

    @Test
    fun `sampleString should return valid uuid for uuid format without propertyName context`() {
        assertEquals("497f6eca-6276-4993-bfeb-53cbbbba6f08", sampleString(mapOf("format" to "uuid")))
    }

    @Test
    fun `sampleString should return valid uuid for uuid format with propertyName context`() {
        assertEquals("fb4274c7-4fcd-4035-8958-a680548957ff", sampleString(mapOf("format" to "uuid"), "fooId"))
    }

    @Test
    fun `sampleString should return valid format for every other supported format`() {
        val expected = mapOf(
            "idn-email" to "пошта@укр.нет", "idn-hostname" to "приклад.укр", "iri" to "http://example.com/entity/1",
            "iri-reference" to "/entity/1", "uri-reference" to "../dictionary", "uri-template" to "http://example.com/{endpoint}",
            "json-pointer" to "/json/pointer", "relative-json-pointer" to "1/relative/json/pointer", "regex" to "/regex/",
        )
        for ((format, value) in expected) assertEquals(value, sampleString(mapOf("format" to format)), format)
    }

    // ---- integration.spec.js: Primitives
    @Test
    fun `Primitives should sample string`() = assertEquals("string", sample(mapOf("type" to "string")))

    @Test
    fun `Primitives should sample number`() = assertSameValue(0, sample(mapOf("type" to "number")))

    @Test
    fun `Primitives should sample boolean`() = assertEquals(true, sample(mapOf("type" to "boolean")))

    @Test
    fun `Primitives should use default property`() = assertSameValue(100, sample(mapOf("type" to "number", "default" to 100)))

    @Test
    fun `Primitives should support type array`() = assertEquals("string", sample(mapOf("type" to listOf("string", "number"))))

    @Test
    fun `Primitives should use null for null`() = assertNull(sample(mapOf("type" to "null")))

    @Test
    fun `Primitives should use null if type is not specified`() = assertNull(sample(emptyMap<String, Any?>()))

    @Test
    fun `Primitives should use null if type array is empty`() = assertNull(sample(mapOf("type" to emptyList<String>())))

    // ---- Objects
    @Test
    fun `Objects should sample object without properties`() = assertEquals(emptyMap<String, Any?>(), sample(mapOf("type" to "object")))

    @Test
    fun `Objects should sample object with property`() {
        val schema = mapOf("type" to "object", "properties" to mapOf("title" to mapOf("type" to "string")))
        assertSameValue(mapOf("title" to "string"), sample(schema))
    }

    @Test
    fun `Objects should sample object with property with default value`() {
        val schema = mapOf("type" to "object", "properties" to mapOf("title" to mapOf("type" to "string", "default" to "Example")))
        assertSameValue(mapOf("title" to "Example"), sample(schema))
    }

    @Test
    fun `Objects should sample object with more than one property`() {
        val schema = mapOf(
            "type" to "object",
            "properties" to mapOf(
                "title" to mapOf("type" to "string", "default" to "Example"),
                "amount" to mapOf("type" to "number", "default" to 10),
            ),
        )
        assertSameValue(mapOf("title" to "Example", "amount" to 10), sample(schema))
    }

    @Test
    fun `Objects should sample both properties and additionalProperties`() {
        val schema = mapOf(
            "type" to "object",
            "properties" to mapOf("test" to mapOf("type" to "string")),
            "additionalProperties" to mapOf("type" to "number"),
        )
        assertSameValue(mapOf("test" to "string", "property1" to 0, "property2" to 0), sample(schema))
    }

    // ---- AllOf
    private fun amount() = mapOf(
        "type" to "object",
        "properties" to mapOf("amount" to mapOf("type" to "number", "default" to 1)),
    )

    @Test
    fun `AllOf should sample schema with allOf`() {
        val schema = mapOf(
            "allOf" to listOf(
                mapOf("type" to "object", "properties" to mapOf("title" to mapOf("type" to "string"))),
                amount(),
            ),
        )
        assertSameValue(mapOf("title" to "string", "amount" to 1), sample(schema))
    }

    @Test
    fun `AllOf should not throw for schemas with allOf with different types`() {
        val schema = mapOf("allOf" to listOf(mapOf("type" to "string"), amount()))
        assertSameValue(mapOf("amount" to 1), sample(schema))
    }

    @Test
    fun `AllOf deep array`() {
        fun arr(items: Map<String, Any?>) = mapOf(
            "type" to "object",
            "properties" to mapOf("arr" to mapOf("type" to "array", "items" to items)),
        )
        val schema = mapOf(
            "allOf" to listOf(
                arr(mapOf("type" to "object")),
                arr(mapOf("type" to "object", "properties" to mapOf("name" to mapOf("type" to "string")))),
            ),
        )
        assertSameValue(mapOf("arr" to listOf(mapOf("name" to "string"))), sample(schema))
    }

    @Test
    fun `AllOf should not be confused by subschema without type`() {
        val schema = mapOf("type" to "string", "allOf" to listOf(mapOf("description" to "test")))
        assertEquals("string", sample(schema))
    }

    @Test
    fun `AllOf should not throw for array allOf`() {
        val schema = mapOf(
            "type" to "array",
            "allOf" to listOf(mapOf("type" to "array", "items" to mapOf("type" to "string"))),
        )
        assertTrue(sample(schema) is List<*>)
    }

    @Test
    fun `AllOf should sample schema with allOf even if some type is not specified`() {
        val expected = mapOf("title" to "string", "amount" to 1)
        val first = mapOf(
            "properties" to mapOf("title" to mapOf("type" to "string")),
            "allOf" to listOf(amount()),
        )
        assertSameValue(expected, sample(first))
        val second = mapOf(
            "type" to "object",
            "properties" to mapOf("title" to mapOf("type" to "string")),
            "allOf" to listOf(mapOf("properties" to mapOf("amount" to mapOf("type" to "number", "default" to 1)))),
        )
        assertSameValue(expected, sample(second))
    }

    @Test
    fun `AllOf should merge deep properties`() {
        fun parent(child: String, type: String) = mapOf(
            "type" to "object",
            "properties" to mapOf(
                "parent" to mapOf("type" to "object", "properties" to mapOf(child to mapOf("type" to type))),
            ),
        )
        val schema = mapOf("type" to "object", "allOf" to listOf(parent("child1", "string"), parent("child2", "number")))
        assertSameValue(mapOf("parent" to mapOf("child1" to "string", "child2" to 0)), sample(schema))
    }

    @Test
    fun `Q371 allOf member without type under an untyped parent keeps its inferred type`() {
        val schema = mapOf("allOf" to listOf(mapOf("properties" to mapOf("a" to mapOf("type" to "string")))))
        assertSameValue(mapOf("a" to "string"), sample(schema))
    }

    // ---- Example
    @Test
    fun `Example should use example`() {
        val obj = mapOf("test" to "test", "properties" to mapOf("test" to mapOf("type" to "string")))
        assertSameValue(obj, sample(mapOf("type" to "object", "example" to obj)))
    }

    @Test
    fun `Example should use falsy example`() = assertEquals(false, sample(mapOf("type" to "string", "example" to false)))

    @Test
    fun `Example should use enum`() = assertEquals("test1", sample(mapOf("type" to "string", "enum" to listOf("test1", "test2"))))

    // ---- Detection
    @Test
    fun `Detection should detect autodetect types based on props`() {
        val schema = mapOf("properties" to mapOf("a" to mapOf("minimum" to 10), "b" to mapOf("minLength" to 1)))
        assertSameValue(mapOf("a" to 10, "b" to "string"), sample(schema))
    }

    // ---- Compound keywords
    @Test
    fun `Compound keywords should support basic if-then-else usage`() {
        val schema = mapOf(
            "type" to "object",
            "properties" to mapOf("top" to mapOf("type" to "number")),
            "if" to mapOf("properties" to mapOf("foo" to mapOf("type" to "string", "format" to "email"))),
            "then" to mapOf("properties" to mapOf("bar" to mapOf("type" to "string"))),
            "else" to mapOf("properties" to mapOf("baz" to mapOf("type" to "number"))),
        )
        assertSameValue(mapOf("foo" to "user@example.com", "bar" to "string", "top" to 0), sample(schema))
    }

    private val stringOrNumber = listOf(mapOf("type" to "string"), mapOf("type" to "number"))

    @Test
    fun `oneOf and anyOf should support oneOf`() = assertEquals("string", sample(mapOf("oneOf" to stringOrNumber)))

    @Test
    fun `oneOf and anyOf should support anyOf`() = assertEquals("string", sample(mapOf("anyOf" to stringOrNumber)))

    @Test
    fun `oneOf and anyOf should prefer oneOf if anyOf and oneOf are on the same level`() {
        val schema = mapOf("anyOf" to listOf(mapOf("type" to "string")), "oneOf" to listOf(mapOf("type" to "number")))
        assertSameValue(0, sample(schema))
    }

    private fun circularAlternative(keyword: String) = mapOf(
        "definitions" to mapOf(
            "A" to mapOf(
                "properties" to mapOf("a" to mapOf("type" to "string")),
                keyword to listOf(mapOf("\$ref" to "#/definitions/A")),
            ),
        ),
    )

    @Test
    fun `oneOf and anyOf should work with nested circular oneOf`() {
        assertSameValue(
            mapOf("a" to "string"),
            sample(mapOf("\$ref" to "#/definitions/A"), SamplerOptions(), circularAlternative("oneOf")),
        )
    }

    @Test
    fun `oneOf and anyOf should work with nested circular anyOf`() {
        assertSameValue(
            mapOf("a" to "string"),
            sample(mapOf("\$ref" to "#/definitions/A"), SamplerOptions(), circularAlternative("anyOf")),
        )
    }

    private val basicSchema: Map<String, Any?> = mapOf(
        "oneOf" to stringOrNumber,
        "anyOf" to stringOrNumber,
        "allOf" to listOf(
            mapOf("type" to "object", "properties" to mapOf("title" to mapOf("type" to "string"))),
            mapOf("type" to "object", "properties" to mapOf("amount" to mapOf("type" to "number", "default" to 1))),
        ),
        "if" to mapOf("properties" to mapOf("foo" to mapOf("type" to "string", "format" to "email"))),
        "then" to mapOf("properties" to mapOf("bar" to mapOf("type" to "string"))),
        "else" to mapOf("properties" to mapOf("baz" to mapOf("type" to "number"))),
    )

    @Test
    fun `inferring type from root schema should infer example from root schema which has defined const keyword`() =
        assertEquals("foobar", sample(basicSchema + ("const" to "foobar")))

    @Test
    fun `inferring type from root schema should infer example from root schema which has defined examples keyword`() =
        assertEquals("foobar", sample(basicSchema + ("examples" to listOf("foobar"))))

    @Test
    fun `inferring type from root schema should infer example from root schema which has defined default keyword`() =
        assertEquals("foobar", sample(basicSchema + ("default" to "foobar")))

    @Test
    fun `inferring type from root schema should infer example from root schema which has defined enum keyword`() =
        assertEquals("foobar", sample(basicSchema + ("enum" to listOf("foobar"))))

    @Test
    fun `inferring type from root schema should infer example from root schema which has defined const and examples keyword (const has higher priority)`() =
        assertEquals("foobar", sample(basicSchema + mapOf("const" to "foobar", "examples" to listOf("barfoo"))))

    @Test
    fun `inferring type from root schema should infer example from root schema which has defined examples and enum keyword (examples have higher priority)`() =
        assertEquals("foobar", sample(basicSchema + mapOf("enum" to listOf("barfoo"), "examples" to listOf("foobar"))))

    @Test
    fun `inferring type from root schema should infer example from root schema which has defined enum and default keyword (enum have higher priority)`() =
        assertEquals("foobar", sample(basicSchema + mapOf("default" to "barfoo", "enum" to listOf("foobar"))))

    // ---- $refs
    @Test
    fun `refs should follow ref`() {
        val schema = mapOf("properties" to mapOf("test" to mapOf("\$ref" to "#/defs/Schema")))
        val spec = mapOf(
            "defs" to mapOf(
                "Schema" to mapOf("type" to "object", "properties" to mapOf("a" to mapOf("type" to "string"))),
            ),
        )
        assertSameValue(mapOf("test" to mapOf("a" to "string")), sample(schema, SamplerOptions(), spec))
    }

    @Test
    fun `refs should not follow circular ref`() {
        val spec = mapOf(
            "defs" to mapOf(
                "str" to mapOf("type" to "string"),
                "Schema" to mapOf(
                    "type" to "object",
                    "properties" to mapOf("a" to mapOf("\$ref" to "#/defs/str"), "b" to mapOf("\$ref" to "#/defs/Schema")),
                ),
            ),
        )
        val expected = mapOf("a" to "string", "b" to emptyMap<String, Any?>())
        assertSameValue(expected, sample(mapOf("\$ref" to "#/defs/Schema"), SamplerOptions(), spec))
    }

    @Test
    fun `refs should not follow circular ref if more than one in properties`() {
        val spec = mapOf(
            "defs" to mapOf(
                "Schema" to mapOf(
                    "type" to "object",
                    "properties" to mapOf("a" to mapOf("\$ref" to "#/defs/Schema"), "b" to mapOf("\$ref" to "#/defs/Schema")),
                ),
            ),
        )
        val expected = mapOf("a" to emptyMap<String, Any?>(), "b" to emptyMap<String, Any?>())
        assertSameValue(expected, sample(mapOf("\$ref" to "#/defs/Schema"), SamplerOptions(), spec))
    }

    @Test
    fun `refs should throw if schema has ref and spec is not provided`() {
        val e = assertFailsWith<IllegalArgumentException> { sample(mapOf("\$ref" to "#/defs/Schema")) }
        assertTrue("You must provide full specification in the third parameter" in e.message.orEmpty())
    }

    @Test
    fun `refs should ignore readOnly params if referenced`() {
        val schema = mapOf(
            "type" to "object",
            "properties" to mapOf(
                "a" to mapOf("allOf" to listOf(mapOf("\$ref" to "#/defs/Prop")), "description" to "prop A"),
                "b" to mapOf("type" to "string"),
            ),
        )
        val spec = mapOf("defs" to mapOf("Prop" to mapOf("type" to "string", "readOnly" to true)))
        assertSameValue(mapOf("b" to "string"), sample(schema, SamplerOptions(skipReadOnly = true), spec))
    }

    // ---- circular references in JS object (identity cycles)
    @Test
    fun `circular references in JS object should not follow circular references in JS object`() {
        val properties = linkedMapOf<String, Any?>("a" to mapOf("type" to "string"))
        val circular = mapOf("type" to "object", "properties" to properties)
        properties["b"] = circular
        val expected = mapOf("a" to "string", "b" to mapOf("a" to "string", "b" to emptyMap<String, Any?>()))
        assertSameValue(expected, sample(circular))
    }

    @Test
    fun `circular references in JS object should not detect false-positive circular references in JS object`() {
        val a = mapOf("type" to "string", "example" to "test")
        val b = mapOf("type" to "integer", "example" to 1)
        val c = mapOf("type" to "object", "properties" to mapOf("test" to mapOf("type" to "string")))
        val d = mapOf("type" to "array", "items" to mapOf("type" to "string"))
        val e = mapOf("allOf" to listOf(c, c))
        val f = mapOf("oneOf" to listOf(d, d))
        val g = mapOf("anyOf" to listOf(c, c))
        val h = mapOf("\$ref" to "#/a")
        val properties = linkedMapOf<String, Any?>()
        val expected = linkedMapOf<String, Any?>()
        val testObject = mapOf("test" to "string")
        val cases = listOf(
            Triple("a", a, "test"), Triple("b", b, 1), Triple("c", c, testObject), Triple("d", d, listOf("string")),
            Triple("e", e, testObject), Triple("f", f, listOf("string")), Triple("g", g, testObject), Triple("h", h, "test"),
        )
        for ((name, schema, value) in cases) {
            properties[name] = schema
            properties[name + name] = schema
            expected[name] = value
            expected[name + name] = value
        }
        val nonCircular = mapOf("type" to "object", "properties" to properties)
        val spec = mapOf("nonCircularSchema" to nonCircular, "a" to a)
        assertSameValue(expected, sample(nonCircular, SamplerOptions(), spec))
    }

    @Test
    fun `circular references in JS object should not follow circular references in JS object when more that one circular reference present`() {
        val properties = linkedMapOf<String, Any?>()
        val circular = mapOf("type" to "object", "properties" to properties)
        properties["a"] = circular
        properties["b"] = circular
        val inner = mapOf("a" to emptyMap<String, Any?>(), "b" to emptyMap<String, Any?>())
        assertSameValue(mapOf("a" to inner, "b" to inner), sample(circular))
    }

    // ---- ours: JS details and D19 quirks
    @Test
    fun `maxSampleDepth cuts nesting`() {
        val c = mapOf("type" to "object", "properties" to mapOf("c" to mapOf("type" to "string")))
        val b = mapOf("type" to "object", "properties" to mapOf("b" to c))
        val nested = mapOf("type" to "object", "properties" to mapOf("a" to b))
        assertSameValue(mapOf("a" to mapOf("b" to emptyMap<String, Any?>())), sample(nested, SamplerOptions(maxSampleDepth = 2)))
    }

    @Test
    fun `integer-like property names come first as in JS`() {
        val properties = linkedMapOf<String, Any?>("b" to mapOf("type" to "string"), "10" to mapOf("type" to "string"), "2" to mapOf("type" to "string"))
        assertEquals(listOf("2", "10", "b"), (sample(mapOf("properties" to properties)) as Map<*, *>).keys.toList())
    }

    @Test
    fun `Q370 format and type names that are object prototype members sample as unknown`() {
        assertEquals("string", sample(mapOf("type" to "string", "format" to "constructor")))
        assertNull(sample(mapOf("type" to "toString")))
    }

    @Test
    fun `Q372 null keywords are absent`() {
        val schema = mapOf("type" to "object", "properties" to null, "additionalProperties" to null, "examples" to null, "allOf" to null)
        assertEquals(emptyMap<String, Any?>(), sample(schema))
        assertSameValue(mapOf("a" to null), sample(mapOf("properties" to mapOf("a" to null))))
    }

    @Test
    fun `uuid seeds are deterministic`() {
        assertEquals("fb4274c7-4fcd-4035-8958-a680548957ff", StringSamples.uuid("fooId"))
        assertEquals("497f6eca-6276-4993-bfeb-53cbbbba6f08", StringSamples.uuid("id"))
    }
}
