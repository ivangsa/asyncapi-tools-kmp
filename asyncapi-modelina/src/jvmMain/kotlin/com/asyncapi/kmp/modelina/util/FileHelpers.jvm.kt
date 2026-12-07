package com.asyncapi.kmp.modelina.util

import java.nio.file.Files
import java.nio.file.Paths

internal actual fun writeToFileSystem(directory: String, relativePath: String, content: String) {
    val file = Paths.get(directory).resolve(relativePath).toAbsolutePath()
    file.parent?.let { Files.createDirectories(it) }
    Files.write(file, content.toByteArray(Charsets.UTF_8))
}
