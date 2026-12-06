package com.asyncapi.kmp.modelina.testing

import com.asyncapi.kmp.parser.AsyncApiParser
import io.zenwave360.jsonrefparser.io.DocumentLoader

/**
 * AsyncAPI text → map contract with the KMP parser (test-only dependency, D1): `dereference()`, `applyTraits()`,
 * `convertSchemaFormats()`, `assignParserIds()` (D2, D4, D10 end-to-end).
 *
 * @param uri base URI; `file:` URIs resolve relative `$ref`s from disk (JVM and Node)
 */
internal suspend fun parseAsyncApi(text: String, uri: String = "memory://anonymous"): Any? =
    AsyncApiParser.fromText(text, uri)
        .let { if (uri.startsWith("file:")) it.withLoaders(FileLoader) else it }
        .dereference()
        .applyTraits()
        .convertSchemaFormats()
        .assignParserIds()
        .getDocument()
        .effectiveRoot

/** Parse the AsyncAPI document at [path] (absolute, `/` separators), relative `$ref`s from disk. */
internal suspend fun parseAsyncApiFile(path: String, text: String = readTextFileLf(path)): Any? =
    parseAsyncApi(text, fileUri(path))

/** `file:` URI of an absolute path (`C:/x` → `file:///C:/x`). */
internal fun fileUri(path: String): String = if (path.startsWith("/")) "file://$path" else "file:///$path"

private object FileLoader : DocumentLoader {
    override fun canLoad(uri: String): Boolean = uri.startsWith("file:")

    override suspend fun load(uri: String): String {
        val path = uri.removePrefix("file://").let { if (Regex("^/[A-Za-z]:").containsMatchIn(it)) it.substring(1) else it }
        return readTextFileLf(path)
    }
}
