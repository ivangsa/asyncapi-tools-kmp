package com.asyncapi.kmp.modelina.testing

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.longOrNull

/** Reads a UTF-8 text file by absolute path (JVM: java.io, JS: node:fs). */
internal expect fun readTextFile(path: String): String

internal expect fun fileExists(path: String): Boolean

/** Names of the entries of directory [path] (files and directories), sorted; empty if it does not exist. */
internal expect fun listFiles(path: String): List<String>

/** Creates a new empty directory under the system temp directory; returns its absolute path. */
internal expect fun createTempDirectory(prefix: String): String

/** Deletes [path] and everything below it, if it exists. */
internal expect fun deleteRecursively(path: String)

/** Runs [block] with a fresh temp directory, deleted afterwards. */
internal fun <T> withTempDirectory(block: (String) -> T): T {
    val dir = createTempDirectory("modelina-test-")
    try {
        return block(dir)
    } finally {
        deleteRecursively(dir)
    }
}

/** Text normalized like the oracle comparison (D10): CRLF/CR -> LF. */
internal fun readTextFileLf(path: String): String = readTextFile(path).replace("\r\n", "\n").replace('\r', '\n')

internal fun readJsonFile(path: String): JsonElement = Json.parseToJsonElement(readTextFile(path))

/**
 * JsonElement -> map-contract values (docs/map-contract.md): LinkedHashMap, List, String,
 * Long (integral numbers), Double, Boolean, null.
 */
internal fun JsonElement.toPlain(): Any? = when (this) {
    JsonNull -> null
    is JsonObject -> LinkedHashMap<String, Any?>().also { m -> forEach { (k, v) -> m[k] = v.toPlain() } }
    is JsonArray -> map { it.toPlain() }
    is JsonPrimitive -> when {
        isString -> content
        booleanOrNull != null -> booleanOrNull
        longOrNull != null && !content.contains('.') && !content.contains('e', ignoreCase = true) -> longOrNull
        else -> content.toDouble()
    }
}

/** JSON text -> map-contract values (test inputs written as upstream's object literals). */
internal fun parseJson(text: String): Any? = Json.parseToJsonElement(text).toPlain()
