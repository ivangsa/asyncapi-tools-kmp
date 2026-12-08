package com.asyncapi.kmp.tools.diff

import com.asyncapi.kmp.parser.AsyncApiParser
import com.asyncapi.kmp.tools.testing.TestPaths
import com.asyncapi.kmp.tools.testing.readTextFile
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull
import kotlin.test.assertEquals
import kotlin.test.fail

internal fun readDiffResource(name: String): String =
    readTextFile("${TestPaths.DIFF_FIXTURES}/$name").replace("\r\n", "\n")

internal fun parseDiffJson(name: String): Any? = parseJson(readDiffResource(name))

internal fun parseJson(text: String): Any? = Json.parseToJsonElement(text).toContract()

/** parser-js `Parser.parse` + `document.json()`: dereference, traits, schema formats, parser ids. */
internal suspend fun parseSpecText(text: String): Any? =
    AsyncApiParser.fromText(text)
        .dereference()
        .applyTraits()
        .convertSchemaFormats()
        .assignParserIds()
        .getDocument()
        .effectiveRoot

internal suspend fun parseSpecResource(name: String): Any? = parseSpecText(readDiffResource(name))

internal fun withoutType(changes: List<DiffChange>): List<Map<String, Any?>> =
    changes.map { it.toMap().filterKeys { key -> key != "type" } }

/**
 * `@asyncapi/diff` snapshots were taken from a parser that left `traits` on the effective message.
 * This parser removes that array in `applyTraits()` (the source view still has it). Schema ids and
 * every other field match the snapshot.
 */
internal fun withoutAppliedTraits(value: Any?): Any? = when (value) {
    is Map<*, *> -> LinkedHashMap<String, Any?>().also { copy ->
        for ((key, child) in value) {
            if (key.toString() == "traits") continue
            copy[key.toString()] = withoutAppliedTraits(child)
        }
    }
    is List<*> -> value.map { withoutAppliedTraits(it) }
    else -> value
}

/** Jest `toEqual`: map key order is not significant. Array order is. */
internal fun assertLoose(expected: Any?, actual: Any?, path: String = "$") {
    when {
        expected is Map<*, *> && actual is Map<*, *> -> {
            val eKeys = expected.keys.map { it.toString() }.toSet()
            val aKeys = actual.keys.map { it.toString() }.toSet()
            if (eKeys != aKeys) fail("$path keys: expected $eKeys but was $aKeys")
            for (key in eKeys) {
                assertLoose(mapValue(expected, key), mapValue(actual, key), "$path.$key")
            }
        }
        expected is List<*> && actual is List<*> -> {
            assertEquals(expected.size, actual.size, "$path length")
            expected.indices.forEach { i -> assertLoose(expected[i], actual[i], "$path[$i]") }
        }
        expected is Number && actual is Number -> assertEquals(expected.toDouble(), actual.toDouble(), path)
        else -> assertEquals(expected, actual, path)
    }
}

/** Change-object key order included (JSON.stringify / golden stdout). */
internal fun assertStrict(expected: Any?, actual: Any?, path: String = "$") {
    when {
        expected is Map<*, *> && actual is Map<*, *> -> {
            val eKeys = expected.keys.map { it.toString() }
            val aKeys = actual.keys.map { it.toString() }
            if (eKeys != aKeys) fail("$path key order: expected $eKeys but was $aKeys")
            for (key in eKeys) {
                assertStrict(mapValue(expected, key), mapValue(actual, key), "$path.$key")
            }
        }
        expected is List<*> && actual is List<*> -> {
            assertEquals(expected.size, actual.size, "$path length")
            expected.indices.forEach { i -> assertStrict(expected[i], actual[i], "$path[$i]") }
        }
        expected is Number && actual is Number -> assertEquals(expected.toDouble(), actual.toDouble(), path)
        else -> assertEquals(expected, actual, path)
    }
}

private fun mapValue(map: Map<*, *>, key: String): Any? =
    map.entries.first { it.key.toString() == key }.value

private fun JsonElement.toContract(): Any? = when (this) {
    is JsonNull -> null
    is JsonPrimitive -> when {
        isString -> content
        booleanOrNull != null -> booleanOrNull
        longOrNull != null && '.' !in content && 'e' !in content.lowercase() -> longOrNull
        doubleOrNull != null -> doubleOrNull
        else -> content
    }
    is JsonArray -> map { it.toContract() }
    is JsonObject -> LinkedHashMap<String, Any?>().also { out ->
        for ((key, value) in this) out[key] = value.toContract()
    }
}
