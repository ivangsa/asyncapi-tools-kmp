package com.asyncapi.kmp.parser

import io.zenwave360.jsonrefparser.io.DocumentLoader
import java.io.File
import java.io.FileNotFoundException
import java.net.JarURLConnection
import java.net.URI
import java.net.URL
import java.util.zip.ZipFile

/**
 * JSRP [DocumentLoader] for `classpath:<path>` (resource of [classLoader], else the thread context / this class
 * loader) and `jar:<url>!/<entry>` URIs (`jar:file:` read with [ZipFile], nothing extracted; other `jar:` URLs via
 * [JarURLConnection] without caching). Relative `$ref`s resolve against these URIs like file URIs (OQ17 baseUri).
 */
class ArchiveDocumentLoader @JvmOverloads constructor(private val classLoader: ClassLoader? = null) : DocumentLoader {
    override fun canLoad(uri: String): Boolean = isArchiveUri(uri)

    override suspend fun load(uri: String): String = readBytes(uri).decodeToString().removePrefix("﻿")

    /** Bytes of a `classpath:` or `jar:` URI; [FileNotFoundException] when missing. */
    fun readBytes(uri: String): ByteArray {
        val clean = uri.substringBefore('#')
        return when {
            clean.startsWith(CLASSPATH_SCHEME) -> readClasspath(clean)
            clean.startsWith(JAR_SCHEME) -> readJar(clean)
            else -> throw IllegalArgumentException("not a classpath: or jar: URI: $uri")
        }
    }

    private fun readClasspath(uri: String): ByteArray {
        val path = normalizeEntry(uri.removePrefix(CLASSPATH_SCHEME))
        for (loader in candidateLoaders()) {
            loader.getResource(path)?.let { url ->
                val connection = url.openConnection().apply { useCaches = false }
                return connection.getInputStream().use { it.readBytes() }
            }
        }
        throw FileNotFoundException("classpath resource not found: $path")
    }

    private fun readJar(uri: String): ByteArray {
        val (archive, entry) = splitJarUri(uri)
        val file = fileOf(archive)
        if (file != null) {
            if (!file.isFile) throw FileNotFoundException("archive not found: ${file.path}")
            ZipFile(file).use { zip ->
                val e = zip.getEntry(entry) ?: throw FileNotFoundException("entry '$entry' not found in ${file.path}")
                return zip.getInputStream(e).use { it.readBytes() }
            }
        }
        val connection = URL(uri).openConnection().apply { useCaches = false }
        return connection.getInputStream().use { it.readBytes() }
    }

    private fun candidateLoaders(): List<ClassLoader> = listOfNotNull(
        classLoader,
        Thread.currentThread().contextClassLoader,
        ArchiveDocumentLoader::class.java.classLoader,
    ).distinct()

    companion object {
        /** `jar:<archive>!/<entry>` → (archive URL, entry without leading `/`, `.`/`..` segments resolved). */
        @JvmStatic
        fun splitJarUri(uri: String): Pair<String, String> {
            val body = uri.substringBefore('#').removePrefix(JAR_SCHEME)
            val bang = body.indexOf("!/")
            require(bang > 0) { "invalid jar: URI (expected jar:<url>!/<entry>): $uri" }
            return body.substring(0, bang) to normalizeEntry(body.substring(bang + 2))
        }

        /** Local file of a `file:` archive URL (absolute `file:/…`, `file:///…` or relative `file:x.zip`), else `null`. */
        @JvmStatic
        fun fileOf(archive: String): File? {
            if (!archive.startsWith("file:")) return null
            val rest = archive.removePrefix("file:")
            return if (rest.startsWith("/")) File(URI(archive.replace(" ", "%20"))) else File(rest)
        }

        internal fun normalizeEntry(path: String): String {
            val out = ArrayDeque<String>()
            for (segment in path.replace('\\', '/').split('/')) {
                when (segment) {
                    "", "." -> {}
                    ".." -> out.removeLastOrNull()
                    else -> out.addLast(segment)
                }
            }
            return out.joinToString("/")
        }
    }
}

actual fun archiveDocumentLoaders(): List<DocumentLoader> = listOf(ArchiveDocumentLoader())
