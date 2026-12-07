package com.asyncapi.kmp.modelina.util

/**
 * Writes [content] to [relativePath] (may contain `/`) resolved against [directory], creating missing parent
 * directories and overwriting an existing file (JVM: java.nio.file, JS: Node `fs`). Synchronous (D8). Throws if the
 * file cannot be written.
 *
 * Upstream: src/helpers/FileHelpers.ts `writerToFileSystem`. `ensureFilesWritten` (polling the file size until the
 * async write landed) dropped: the write is synchronous.
 */
internal expect fun writeToFileSystem(directory: String, relativePath: String, content: String)

/**
 * File writing primitive used by the file output (`generateToFiles`); tests inject their own.
 *
 * Upstream: `FileGenerator` (src/generators/AbstractFileGenerator.ts).
 */
internal fun interface FileWriter {
    fun write(directory: String, relativePath: String, content: String)

    companion object {
        /** [writeToFileSystem]. */
        val FILE_SYSTEM: FileWriter = FileWriter(::writeToFileSystem)
    }
}
