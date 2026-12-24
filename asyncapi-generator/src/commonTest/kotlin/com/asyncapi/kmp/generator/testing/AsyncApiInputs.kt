package com.asyncapi.kmp.generator.testing

import com.asyncapi.kmp.parser.AsyncApiParser
import io.zenwave360.jsonrefparser.io.DocumentLoader

internal expect fun readTextFile(path: String): String

/** File names in directory [path], sorted. */
internal expect fun listFiles(path: String): List<String>

/** Text with LF line endings. */
internal fun readTextFileLf(path: String): String = readTextFile(path).replace("\r\n", "\n")

/** D11 corpus: AsyncAPI 3 spec examples + social-media (oracle inputs). */
internal const val CORPUS: String = "${TestPaths.REPO}/testing/oracle/inputs/asyncapi"

/** cli fixtures (testing/oracle/cli). */
internal const val CLI_FIXTURES: String = "${TestPaths.REPO}/testing/oracle/cli/fixtures"

/**
 * AsyncAPI text → resolved map with the KMP parser, as the generator flow does: `dereference()`, `applyTraits()`,
 * `convertSchemaFormats()`, `assignParserIds()`. `file:` URIs resolve relative `$ref`s from disk.
 */
@Suppress("UNCHECKED_CAST")
internal suspend fun parseAsyncApi(text: String, uri: String = "memory://anonymous"): Map<String, Any?> =
    AsyncApiParser.fromText(text, uri)
        .let { if (uri.startsWith("file:")) it.withLoaders(FileLoader) else it }
        .dereference()
        .applyTraits()
        .convertSchemaFormats()
        .assignParserIds()
        .getDocument()
        .effectiveRoot as Map<String, Any?>

/** Parse the AsyncAPI document at [path] (absolute, `/` separators). */
internal suspend fun parseAsyncApiFile(path: String): Map<String, Any?> = parseAsyncApi(readTextFileLf(path), fileUri(path))

private fun fileUri(path: String): String = if (path.startsWith("/")) "file://$path" else "file:///$path"

private object FileLoader : DocumentLoader {
    override fun canLoad(uri: String): Boolean = uri.startsWith("file:")

    override suspend fun load(uri: String): String {
        val path = uri.removePrefix("file://").let { if (Regex("^/[A-Za-z]:").containsMatchIn(it)) it.substring(1) else it }
        return readTextFileLf(path)
    }
}
