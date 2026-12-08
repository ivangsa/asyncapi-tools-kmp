package com.asyncapi.kmp.cli.testing

import java.io.File
import java.nio.file.Files

internal actual fun readTextFile(path: String): String = File(path).readText(Charsets.UTF_8)

internal actual fun createTempDirectory(): String =
    Files.createTempDirectory("asyncapi-cli-").toRealPath().toString()

internal actual fun deleteRecursively(path: String) {
    File(path).deleteRecursively()
}

internal actual fun listDirectory(path: String): List<String> = File(path).list()?.sorted().orEmpty()

internal actual fun isDirectoryPath(path: String): Boolean = File(path).isDirectory
