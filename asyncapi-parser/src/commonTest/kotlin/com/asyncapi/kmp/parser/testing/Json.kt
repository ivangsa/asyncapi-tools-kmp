package com.asyncapi.kmp.parser.testing

import io.zenwave360.jsonrefparser.io.DocumentLoader
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlin.test.assertEquals
import kotlin.test.fail

/** Reads a UTF-8 text file by absolute path (JVM: java.io, JS: node:fs). */
internal expect fun readTextFile(path: String): String

/** File names in directory [path] (absolute), sorted. */
internal expect fun listFiles(path: String): List<String>

/** JSON text → map-contract values (mutable LinkedHashMap/List, Long for integral numbers, Double). */
internal fun parseJson(text: String): Any? = Json.parseToJsonElement(text).toPlain()

private fun JsonElement.toPlain(): Any? = when (this) {
    JsonNull -> null
    is JsonObject -> LinkedHashMap<String, Any?>().also { m -> forEach { (k, v) -> m[k] = v.toPlain() } }
    is JsonArray -> mapTo(mutableListOf()) { it.toPlain() }
    is JsonPrimitive -> when {
        isString -> content
        booleanOrNull != null -> booleanOrNull
        content.none { it == '.' || it == 'e' || it == 'E' } -> content.toLongOrNull() ?: content.toDouble()
        else -> content.toDouble()
    }
}

/** Map-contract equality including object key order; numbers compared as Double. */
internal fun assertValueEquals(expected: Any?, actual: Any?, path: String = "") {
    when (expected) {
        is Map<*, *> -> {
            val map = actual as? Map<*, *> ?: fail("$path: expected object, was $actual")
            assertEquals(expected.keys.map { it.toString() }, map.keys.map { it.toString() }, "$path: key order")
            expected.forEach { (k, v) -> assertValueEquals(v, map[k], "$path/$k") }
        }
        is List<*> -> {
            val list = actual as? List<*> ?: fail("$path: expected array, was $actual")
            assertEquals(expected.size, list.size, "$path: size")
            expected.forEachIndexed { i, v -> assertValueEquals(v, list[i], "$path/$i") }
        }
        is Number -> assertEquals(expected.toDouble(), (actual as? Number)?.toDouble(), path)
        else -> assertEquals(expected, actual, path)
    }
}

/** Structural JSON equality: object key order ignored, numbers compared as Double. */
internal fun assertJsonEquals(expected: Any?, actual: Any?, path: String = "") {
    when (expected) {
        is Map<*, *> -> {
            val map = actual as? Map<*, *> ?: fail("$path: expected object, was $actual")
            assertEquals(expected.keys.map { it.toString() }.toSet(), map.keys.map { it.toString() }.toSet(), "$path: keys")
            expected.forEach { (k, v) -> assertJsonEquals(v, map[k], "$path/$k") }
        }
        is List<*> -> {
            val list = actual as? List<*> ?: fail("$path: expected array, was $actual")
            assertEquals(expected.size, list.size, "$path: size")
            expected.forEachIndexed { i, v -> assertJsonEquals(v, list[i], "$path/$i") }
        }
        is Number -> assertEquals(expected.toDouble(), (actual as? Number)?.toDouble(), path)
        else -> assertEquals(expected, actual, path)
    }
}

/**
 * Every leaf of a JSON graph as `pointer → value` lines, in document order (tree walk, cycles rejected);
 * same format as `testing/oracle/parser/generate.mjs`: empty object `{}`, empty array `[]`, numbers as Double.
 */
internal fun jsonLeaves(value: Any?): List<String> {
    val out = mutableListOf<String>()
    val ancestors = mutableListOf<Any>()
    fun walk(node: Any?, pointer: String) {
        if ((node is Map<*, *> || node is List<*>) && ancestors.any { it === node }) error("cycle at $pointer")
        when (node) {
            is Map<*, *> -> if (node.isEmpty()) out += "$pointer {}" else {
                ancestors += node
                node.forEach { (k, v) -> walk(v, "$pointer/${k.toString().replace("~", "~0").replace("/", "~1")}") }
                ancestors.removeAt(ancestors.lastIndex)
            }
            is List<*> -> if (node.isEmpty()) out += "$pointer []" else {
                ancestors += node
                node.forEachIndexed { i, v -> walk(v, "$pointer/$i") }
                ancestors.removeAt(ancestors.lastIndex)
            }
            is String -> out += "$pointer \"$node\""
            is Number -> out += "$pointer ${node.toDouble()}"
            else -> out += "$pointer $node"
        }
    }
    walk(value, "")
    return out
}

/** Leaves of an `testing/oracle/parser/goldens/<name>.json` (parser-js output), in [jsonLeaves] format. */
internal fun parserGoldenLeaves(name: String): List<String> {
    val golden = parseJson(readTextFile("${TestPaths.PARSER_ORACLE}/goldens/$name")) as Map<*, *>
    return (golden["leaves"] as List<*>).map { row ->
        row as List<*>
        val pointer = row[0] as String
        when (row[1]) {
            "s" -> "$pointer \"${row[2]}\""
            "n" -> "$pointer ${(row[2] as Number).toDouble()}"
            "b" -> "$pointer ${row[2]}"
            "z" -> "$pointer null"
            "o" -> "$pointer {}"
            "a" -> "$pointer []"
            else -> error("bad golden row $row")
        }
    }
}

internal fun upstreamFile(path: String): String = readTextFile("${TestPaths.UPSTREAM_TEST}/$path")

internal fun parserCase(name: String): String = readTextFile("${TestPaths.PARSER_ORACLE}/cases/$name")

/** `file:` URI of an absolute path (`C:/x` → `file:///C:/x`). */
internal fun fileUri(path: String): String = if (path.startsWith("/")) "file://$path" else "file:///$path"

/** Disk loader for `file:` URIs (JVM + Node), LF-normalized. */
internal object TestFileLoader : DocumentLoader {
    override fun canLoad(uri: String): Boolean = uri.startsWith("file:")

    override suspend fun load(uri: String): String {
        val path = uri.removePrefix("file://").let {
            if (Regex("^/[A-Za-z]:").containsMatchIn(it)) it.substring(1) else it
        }
        return readTextFile(path).replace("\r\n", "\n")
    }
}
