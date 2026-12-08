package com.asyncapi.kmp.cli.testing

internal expect fun readTextFile(path: String): String

/** A new empty temp directory (absolute, native separators). */
internal expect fun createTempDirectory(): String

internal expect fun deleteRecursively(path: String)

/** Entry names (sorted) of the directory [path]; empty when [path] is not a directory. */
internal expect fun listDirectory(path: String): List<String>

internal expect fun isDirectoryPath(path: String): Boolean
