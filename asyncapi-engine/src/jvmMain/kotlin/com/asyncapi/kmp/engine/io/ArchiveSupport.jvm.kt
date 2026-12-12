package com.asyncapi.kmp.engine.io

import com.asyncapi.kmp.engine.InternalEngineApi
import com.asyncapi.kmp.generator.loader.TemplateSetLocation
import com.asyncapi.kmp.generator.TemplateSetManifest
import com.asyncapi.kmp.parser.ArchiveDocumentLoader
import java.io.File
import java.net.URL
import java.nio.file.FileSystems
import java.nio.file.Files
import java.nio.file.Path

@InternalEngineApi
public actual fun platformTemplateSetLocations(): List<TemplateSetLocation> = listOf(ClasspathTemplateSetLocation())

@InternalEngineApi
public actual fun absoluteArchiveUri(uri: String, cwd: String): String {
    if (!uri.startsWith("jar:file:")) return uri
    val (archive, entry) = ArchiveDocumentLoader.splitJarUri(uri)
    val rest = archive.removePrefix("file:")
    if (rest.startsWith("/")) return uri
    return "jar:${File(cwd, rest).absoluteFile.normalize().toURI()}!/$entry"
}

/**
 * Template sets inside the class path (`classpath:<dir>`, resolved with [classLoader], else the thread context class
 * loader, else this class's loader) or an archive (`jar:file:<jar|zip>!/<dir>`). Archives are read in place through
 * a zip [java.nio.file.FileSystem] (nothing extracted); a class-path directory (`file:` resource) is read as a
 * directory. Sets are trusted like local ones (D38).
 */
internal class ClasspathTemplateSetLocation(private val classLoader: ClassLoader? = null) : TemplateSetLocation {
    override fun accepts(spec: String): Boolean = spec.startsWith(CLASSPATH) || spec.startsWith(JAR)

    override suspend fun files(spec: String): Map<String, ByteArray>? =
        if (spec.startsWith(CLASSPATH)) classpathFiles(spec.removePrefix(CLASSPATH)) else jarFiles(spec)

    private fun classpathFiles(raw: String): Map<String, ByteArray>? {
        val dir = raw.replace('\\', '/').trim('/')
        val prefix = if (dir.isEmpty()) "" else "$dir/"
        for (loader in loaders()) {
            val manifest = loader.getResource(prefix + TemplateSetManifest.FILE_NAME)
            val url = manifest ?: loader.getResource(dir) ?: continue
            return filesAt(url, fromManifest = manifest != null)
        }
        return null
    }

    /** Files of the set whose manifest (or root directory) resource is [url]. */
    private fun filesAt(url: URL, fromManifest: Boolean): Map<String, ByteArray>? = when (url.protocol) {
        "file" -> {
            val target = File(url.toURI())
            readTree((if (fromManifest) target.parentFile else target).toPath())
        }
        "jar" -> {
            val text = url.toString()
            val base = if (fromManifest) text.removeSuffix(TemplateSetManifest.FILE_NAME) else text
            jarFiles(base)
        }
        else -> throw UnsupportedOperationException("template set at '$url': unsupported class path resource (${url.protocol}:)")
    }

    private fun jarFiles(uri: String): Map<String, ByteArray>? {
        val (archive, entry) = ArchiveDocumentLoader.splitJarUri(if ("!/" in uri) uri else "$uri!/")
        val file = ArchiveDocumentLoader.fileOf(archive)
            ?: throw UnsupportedOperationException("template set '$uri': only jar:file: archives are supported")
        if (!file.isFile) return null
        FileSystems.newFileSystem(file.toPath()).use { zip ->
            return readTree(zip.getPath("/$entry"))
        }
    }

    /** Every regular file below [root], relative `/` paths → bytes; `null` when [root] is not a directory. */
    private fun readTree(root: Path): Map<String, ByteArray>? {
        if (!Files.isDirectory(root)) return null
        val out = linkedMapOf<String, ByteArray>()
        Files.walk(root).use { paths ->
            paths.filter { Files.isRegularFile(it) }.sorted().forEach { path ->
                out[root.relativize(path).joinToString("/") { it.toString() }] = Files.readAllBytes(path)
            }
        }
        return out
    }

    private fun loaders(): List<ClassLoader> = listOfNotNull(
        classLoader,
        Thread.currentThread().contextClassLoader,
        ClasspathTemplateSetLocation::class.java.classLoader,
    ).distinct()

    private companion object {
        const val CLASSPATH = "classpath:"
        const val JAR = "jar:"
    }
}
