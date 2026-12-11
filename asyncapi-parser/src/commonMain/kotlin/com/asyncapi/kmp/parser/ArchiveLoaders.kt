package com.asyncapi.kmp.parser

import io.zenwave360.jsonrefparser.io.DocumentLoader

/**
 * Loaders for `classpath:` and `jar:` URIs (documents and relative `$ref`s inside a jar/zip). JVM: one
 * `ArchiveDocumentLoader`; other platforms: empty. [AsyncApiParser] appends them to every loader chain.
 */
expect fun archiveDocumentLoaders(): List<DocumentLoader>

/** `classpath:` / `jar:` URI (JVM-only inputs). */
fun isArchiveUri(uri: String): Boolean = uri.startsWith(CLASSPATH_SCHEME) || uri.startsWith(JAR_SCHEME)

internal const val CLASSPATH_SCHEME = "classpath:"
internal const val JAR_SCHEME = "jar:"
