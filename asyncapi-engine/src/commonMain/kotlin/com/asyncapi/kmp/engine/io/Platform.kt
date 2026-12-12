package com.asyncapi.kmp.engine.io

import com.asyncapi.kmp.engine.InternalEngineApi
import com.asyncapi.kmp.engine.errors.CliErrorCode
import com.asyncapi.kmp.engine.input.ProxyChoice
import io.zenwave360.jsonrefparser.io.DocumentLoader
import io.zenwave360.jsonrefparser.model.AuthenticationValue

/** Why a [FileSystem] operation failed (Node `err.code` / JVM `java.nio.file` exception type). */
@InternalEngineApi
public enum class FileFailure { NOT_FOUND, PERMISSION_DENIED, IS_DIRECTORY, OTHER }

@InternalEngineApi
public class FileSystemException(
    val failure: FileFailure,
    val path: String,
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause)

/** Local file system (D30: contexts, auth config, input files). Paths are native; relative ones are resolved by callers. */
@InternalEngineApi
public interface FileSystem {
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
@InternalEngineApi
public interface CliEnvironment {
    val cwd: String
    val home: String
    fun variable(name: String): String?
    /** Whole stdin as UTF-8 (input `-`, D30). */
    fun readStdin(): String
}

@InternalEngineApi
public expect fun platformFileSystem(): FileSystem

@InternalEngineApi
public expect fun platformEnvironment(): CliEnvironment

/** Platform proxy routing for template downloads (see `ProxyRouting`). */
@InternalEngineApi
public expect fun platformProxyRouting(): ProxyRouting

/**
 * JSRP default loaders for [auth]; with a [proxy] the HTTP loader goes through it (JVM `HttpLoader.withProxy`, Node
 * `FetchLoader.withDispatcher`; OQ22). Throws `ApplicationError` PROXY_ERROR when the platform cannot apply it.
 */
@InternalEngineApi
public expect fun platformLoaders(auth: List<AuthenticationValue>, proxy: ProxyChoice?): List<DocumentLoader>

/**
 * Error code of a failed HTTP fetch from its platform error types (upstream `classifyFetchError`):
 * timeout → NETWORK_TIMEOUT, connection → CONNECTION_FAILED, else URL_FETCH_FAILED.
 */
@InternalEngineApi
public expect fun classifyFetchError(error: Throwable): CliErrorCode
