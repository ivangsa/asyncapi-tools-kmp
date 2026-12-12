package com.asyncapi.kmp.cli.output

import com.asyncapi.kmp.engine.output.JsonText
import kotlin.test.Test
import kotlin.test.assertEquals

/** Expected values = node `JSON.stringify(value, null, indent)`. */
class JsonTextTest {
    private val value = linkedMapOf("a" to emptyList<Any>(), "b" to emptyMap<String, Any>(), "c" to null, "d" to listOf(1, "x", true))

    @Test
    fun `compact like JSON stringify`() {
        assertEquals("""{"a":[],"b":{},"c":null,"d":[1,"x",true]}""", JsonText.stringify(value))
    }

    @Test
    fun `two-space indent like JSON stringify`() {
        assertEquals(
            "{\n  \"a\": [],\n  \"b\": {},\n  \"c\": null,\n  \"d\": [\n    1,\n    \"x\",\n    true\n  ]\n}",
            JsonText.stringify(value, "  "),
        )
    }

    @Test
    fun `string escapes like JSON stringify`() {
        assertEquals(
            "\"q\\\" b\\\\ \\b\\f\\n\\r\\t \\u0001\\u001f é \uD83D\uDE00 \\ud800\"",
            JsonText.stringify("q\" b\\ \b\u000C\n\r\t \u0001\u001f é \uD83D\uDE00 " + Char(0xD800)), // lone surrogate built at runtime: Kotlin/JS emits literals as UTF-8 ("?")
        )
    }

    @Test
    fun `numbers like JSON stringify`() {
        val cases = listOf(
            0 to "0", -2.0 to "-2", 0.5 to "0.5", 0.1 to "0.1", 1.5 to "1.5", 123456789012.5 to "123456789012.5",
            1e20 to "100000000000000000000", 1e21 to "1e+21", 1.5e25 to "1.5e+25", 0.000001 to "0.000001",
            1e-7 to "1e-7", -2.5e-8 to "-2.5e-8", Double.NaN to "null", Double.POSITIVE_INFINITY to "null", 42L to "42",
        )
        for ((n, expected) in cases) assertEquals(expected, JsonText.stringify(n), "$n")
    }
}
