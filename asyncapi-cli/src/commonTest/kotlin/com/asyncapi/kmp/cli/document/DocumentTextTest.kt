package com.asyncapi.kmp.cli.document

import com.asyncapi.kmp.engine.document.DocumentText
import com.asyncapi.kmp.engine.document.TextFormat
import com.asyncapi.kmp.engine.output.JsonText
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DocumentTextTest {
    private suspend fun roundTrip(value: Any?) {
        val yaml = DocumentText.toYaml(value)
        assertEquals(JsonText.stringify(value), JsonText.stringify(DocumentText.load(yaml)), "YAML:\n$yaml")
    }

    @Test
    fun `detects json and yaml`() = runTest {
        assertEquals(TextFormat.JSON, DocumentText.detect("""{"a": 1}"""))
        assertEquals(TextFormat.JSON, DocumentText.detect("  \n{}"))
        assertEquals(TextFormat.YAML, DocumentText.detect("a: 1\nb: [1, 2]"))
        assertEquals(TextFormat.YAML, DocumentText.detect("plain text"))
    }

    @Test
    fun `rejects invalid json and invalid yaml`() = runTest {
        assertNull(DocumentText.detect("{a: 1,}"))
        assertNull(DocumentText.detect("""{"a": 1,}"""))
        assertNull(DocumentText.detect("a: [1, 2\nb: {"))
        assertNull(DocumentText.detect("a: 1\n b: 2"))
    }

    @Test
    fun `keeps key order`() = runTest {
        val value = DocumentText.load("""{"z": 1, "a": {"y": [1, 2], "b": null}, "m": "x"}""")
        assertEquals("""{"z":1,"a":{"y":[1,2],"b":null},"m":"x"}""", JsonText.stringify(value))
        assertEquals("{\n  \"z\": 1,\n  \"a\": {\n    \"y\": [\n      1,\n      2\n    ],\n    \"b\": null\n  },\n  \"m\": \"x\"\n}", DocumentText.toJson(value))
    }

    @Test
    fun `yaml emitter round trips nested structures`() = runTest {
        roundTrip(linkedMapOf("z" to 1L, "a" to linkedMapOf("y" to listOf(1L, 2L, listOf("x", listOf<Any?>())), "b" to null), "m" to "x"))
        roundTrip(listOf(linkedMapOf("a" to 1L, "b" to listOf(linkedMapOf("c" to emptyMap<String, Any?>()))), "s", listOf(listOf("deep"))))
        roundTrip("just a string")
        roundTrip(emptyList<Any?>())
        roundTrip(linkedMapOf<String, Any?>())
    }

    @Test
    fun `yaml emitter quotes ambiguous strings`() = runTest {
        val strings = listOf(
            "", " lead", "trail ", "null", "true", "False", "yes", "NO", "~", "1883", "1.0", "-5", "0x1F", "1e3", "2024-01-01",
            "a: b", "a #b", "#c", "- x", "? x", "[a]", "{a}", "a,b", "*alias", "&anchor", "!tag", "|", ">", "'q'", "\"dq\"", "%d", "@at",
            "multi\nline\n", "tab\there", "back\\slash", "3.0.0", "test.mosquitto.org:{port}", "https://x.org/a?b=c#d", "key: ", "emoji 🌃 ✅",
            "ünï", "line\u2028sep", "a:b", "a:", ".inf", ".5", "<<", "=", "\$ref", "#/components/x", "\u0000",
        )
        for (s in strings) roundTrip(linkedMapOf("k" to s, s to "v", "l" to listOf(s)))
    }

    @Test
    fun `yaml emitter keeps scalar types`() = runTest {
        val doc = DocumentText.load("a: 1\nb: 1.5\nc: '1'\nd: true\ne: null\nf: \"true\"\ng: 3.0.0\n")
        assertEquals(DocumentText.toJson(doc), DocumentText.toJson(DocumentText.load(DocumentText.toYaml(doc))))
        val yaml = DocumentText.toYaml(doc)
        assertTrue("c: \"1\"" in yaml, yaml)
        assertTrue("g: 3.0.0" in yaml, yaml)
    }

    @Test
    fun `yaml emitter output shape`() = runTest {
        val yaml = DocumentText.toYaml(DocumentText.load("""{"a":{"b":[1,{"c":2,"d":[3]}]},"e":"x"}"""))
        assertEquals("a:\n  b:\n    - 1\n    - c: 2\n      d:\n        - 3\ne: x\n", yaml)
    }
}
