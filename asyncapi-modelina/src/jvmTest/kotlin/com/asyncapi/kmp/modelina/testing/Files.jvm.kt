package com.asyncapi.kmp.modelina.testing

import java.io.File

internal actual fun readTextFile(path: String): String = File(path).readText(Charsets.UTF_8)

internal actual fun fileExists(path: String): Boolean = File(path).exists()

internal actual fun listFiles(path: String): List<String> = File(path).list()?.sorted() ?: emptyList()

internal actual fun createTempDirectory(prefix: String): String =
    java.nio.file.Files.createTempDirectory(prefix).toFile().absolutePath

internal actual fun deleteRecursively(path: String) {
    File(path).deleteRecursively()
}
