package com.asyncapi.kmp.cli.io

import com.asyncapi.kmp.cli.errors.CliErrorCode

/** Why a [FileSystem] operation failed (Node `err.code` / JVM `java.nio.file` exception type). */
internal enum class FileFailure { NOT_FOUND, PERMISSION_DENIED, IS_DIRECTORY, OTHER }

internal class FileSystemException(
    val failure: FileFailure,
    val path: String,
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause)

/** Local file system (D30: contexts, auth config, input files). Paths are native; relative ones are resolved by callers. */
internal interface FileSystem {
    /** [path] resolved against [base] (absolute [path] wins), normalized, native separators. Invalid path → [FileSystemException]. */
    fun resolve(base: String, path: String): String
    /** Parent directory of the absolute [path], null at the root. */
    fun parent(path: String): String?
    fun isFile(path: String): Boolean
    fun isDirectory(path: String): Boolean
    /** UTF-8 text; throws [FileSystemException]. */
    fun readText(path: String): String
    /** UTF-8 text, replacing the file; throws [FileSystemException]. */
    fun writeText(path: String, text: String)
    /** Bytes, replacing the file; throws [FileSystemException]. */
    fun writeBytes(path: String, bytes: ByteArray)
    /** `mkdir -p`; throws [FileSystemException]. */
    fun createDirectories(path: String)

    /** Entry names of [path]. Empty when [path] is missing or not a directory. */
    fun children(path: String): List<String>
}

/** Process environment: cwd, home (`os.homedir()`), env variables, stdin. Tests inject their own (never the real `~`). */
internal interface CliEnvironment {
    val cwd: String
    val home: String
    fun variable(name: String): String?
    /** Whole stdin as UTF-8 (input `-`, D30). */
    fun readStdin(): String
}

internal expect fun platformFileSystem(): FileSystem

internal expect fun platformEnvironment(): CliEnvironment

/** Platform proxy routing for the JSRP HTTP loaders (see `ProxyRouting`, OQ22). */
internal expect fun platformProxyRouting(): ProxyRouting

/**
 * Error code of a failed HTTP fetch from its platform error types (upstream `classifyFetchError`):
 * timeout → NETWORK_TIMEOUT, connection → CONNECTION_FAILED, else URL_FETCH_FAILED.
 */
internal expect fun classifyFetchError(error: Throwable): CliErrorCode
