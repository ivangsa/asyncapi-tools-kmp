package com.asyncapi.kmp.generator.html.testing

import com.asyncapi.kmp.parser.AsyncApiParser
import io.zenwave360.jsonrefparser.io.DocumentLoader

internal expect fun readTextFile(path: String): String

/** D11 corpus: AsyncAPI 3 spec examples (oracle inputs). */
internal const val CORPUS: String = "${TestPaths.REPO}/testing/oracle/inputs/asyncapi"

/** AsyncAPI file → resolved map, as the generator flow prepares it (same as asyncapi-generator's tests). */
@Suppress("UNCHECKED_CAST")
internal suspend fun parseAsyncApiFile(path: String): Map<String, Any?> {
    val uri = if (path.startsWith("/")) "file://$path" else "file:///$path"
    return AsyncApiParser.fromText(readTextFile(path).replace("\r\n", "\n"), uri)
        .withLoaders(FileLoader)
        .dereference()
        .applyTraits()
        .convertSchemaFormats()
        .assignParserIds()
        .getDocument()
        .effectiveRoot as Map<String, Any?>
}

private object FileLoader : DocumentLoader {
    override fun canLoad(uri: String): Boolean = uri.startsWith("file:")

    override suspend fun load(uri: String): String {
        val path = uri.removePrefix("file://").let { if (Regex("^/[A-Za-z]:").containsMatchIn(it)) it.substring(1) else it }
        return readTextFile(path).replace("\r\n", "\n")
    }
}
