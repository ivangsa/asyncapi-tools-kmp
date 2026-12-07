package com.asyncapi.kmp.cli.testing

internal expect fun readTextFile(path: String): String

/** A new empty temp directory (absolute, native separators). */
internal expect fun createTempDirectory(): String

internal expect fun deleteRecursively(path: String)
