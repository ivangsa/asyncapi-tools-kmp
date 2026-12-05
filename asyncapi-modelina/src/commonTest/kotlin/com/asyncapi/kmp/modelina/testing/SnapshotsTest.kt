package com.asyncapi.kmp.modelina.testing

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SnapshotsTest {
    private val snapFiles = listOf(
        "generators/typescript/__snapshots__/TypeScriptGenerator.spec.ts.snap",
        "generators/java/__snapshots__/JavaGenerator.spec.ts.snap",
        "generators/csharp/__snapshots__/CSharpGenerator.spec.ts.snap",
        "generators/python/__snapshots__/PythonGenerator.spec.ts.snap",
        "processors/__snapshots__/AsyncAPIInputProcessor.spec.ts.snap",
        "interpreter/__snapshots__/Intepreter.spec.ts.snap",
    )

    @Test
    fun parsesEveryEntry() {
        for (f in snapFiles) {
            val path = "${TestPaths.UPSTREAM_TEST}/$f"
            val expected = Regex("^exports\\[`", RegexOption.MULTILINE).findAll(readTextFileLf(path)).count()
            assertEquals(expected, SnapFile.upstream(f).keys.size, f)
        }
    }

    /** Every string snapshot must round-trip through our pretty-format string printer (escaping check). */
    @Test
    fun stringEntriesRoundTripThroughPrettyFormat() {
        var checked = 0
        for (f in snapFiles) {
            val snap = SnapFile.upstream(f)
            for (k in snap.keys) {
                val raw = snap[k]
                if (!raw.startsWith("\"")) continue
                assertEquals(raw, prettyFormat(unprettyString(raw)), "$f :: $k")
                checked++
            }
        }
        assertTrue(checked > 50, "checked $checked")
    }

    @Test
    fun arrayOfStringsEntries() {
        val snap = SnapFile.upstream("generators/typescript/__snapshots__/TypeScriptGenerator.spec.ts.snap")
        val arrays = snap.keys.filter { snap[it].startsWith("Array [") }
        assertTrue(arrays.isNotEmpty())
        for (k in arrays) {
            val items = splitTopLevelArrayOfStrings(snap[k]) ?: continue
            assertEquals(snap[k], prettyFormat(items), k)
        }
    }

    @Test
    fun prettyFormatBasics() {
        assertEquals("Array []", prettyFormat(emptyList<Any>()))
        assertEquals("Object {}", prettyFormat(emptyMap<String, Any>()))
        assertEquals("Array [\n  \"a\",\n  1,\n  null,\n]", prettyFormat(listOf("a", 1L, null)))
        assertEquals(
            "Object {\n  \"a\": Object {\n    \"b\": true,\n  },\n  \"z\": -0,\n}",
            prettyFormat(mapOf("z" to -0.0, "a" to mapOf("b" to true))),
        )
        val cyclic = LinkedHashMap<String, Any?>()
        cyclic["me"] = cyclic
        assertEquals("Object {\n  \"me\": [Circular],\n}", prettyFormat(cyclic))
        val obj = object : JsPrettyObject {
            override val jsConstructorName = "CommonModel"
            override fun jsProperties() = mapOf("type" to "string", "\$id" to JsUndefined)
        }
        assertEquals("CommonModel {\n  \"\$id\": undefined,\n  \"type\": \"string\",\n}", prettyFormat(obj))
    }
}

/** Inverse of pretty-format's escaped string printing: `"..."` with `\"` and `\\`. */
internal fun unprettyString(raw: String): String {
    require(raw.length >= 2 && raw.first() == '"' && raw.last() == '"')
    val sb = StringBuilder()
    var i = 1
    while (i < raw.length - 1) {
        if (raw[i] == '\\') {
            sb.append(raw[i + 1])
            i += 2
        } else {
            sb.append(raw[i++])
        }
    }
    return sb.toString()
}

/** Splits `Array [\n  "...",\n  "...",\n]` (strings only, depth 1); null if any item is not a string. */
private fun splitTopLevelArrayOfStrings(raw: String): List<String>? {
    val body = raw.removePrefix("Array [\n").removeSuffix("]")
    val items = mutableListOf<String>()
    var i = 0
    while (i < body.length) {
        if (!body.startsWith("  \"", i)) return null
        var j = i + 3
        val sb = StringBuilder("\"")
        while (body[j] != '"') {
            if (body[j] == '\\') {
                sb.append(body[j]).append(body[j + 1])
                j += 2
            } else {
                sb.append(body[j++])
            }
        }
        sb.append('"')
        items += unprettyString(sb.toString())
        i = j + 1
        if (!body.startsWith(",\n", i)) return null
        i += 2
    }
    return items
}
