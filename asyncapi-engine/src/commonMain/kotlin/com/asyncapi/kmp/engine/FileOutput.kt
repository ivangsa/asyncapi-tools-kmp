package com.asyncapi.kmp.engine

import com.asyncapi.kmp.engine.CliServices
import com.asyncapi.kmp.engine.errors.ApplicationError
import com.asyncapi.kmp.engine.document.DocumentText
import com.asyncapi.kmp.engine.errors.CliErrorCode
import com.asyncapi.kmp.engine.input.SpecSource
import com.asyncapi.kmp.engine.input.Specification
import com.asyncapi.kmp.engine.io.FileFailure
import com.asyncapi.kmp.engine.io.FileSystemException
import kotlin.coroutines.cancellation.CancellationException

/** [path] resolved against cwd (upstream `path.resolve`). */
@InternalEngineApi
public fun CliServices.absolute(path: String): String = fs.resolve(env.cwd, path)

/** Every file under [dir], absolute, sorted. A missing directory is empty. */
@InternalEngineApi
public fun CliServices.listTree(dir: String): List<String> {
    if (!fs.isDirectory(dir)) return emptyList()
    val out = mutableListOf<String>()
    fun walk(path: String) {
        for (name in fs.children(path)) {
            val child = fs.resolve(path, name)
            when {
                fs.isDirectory(child) -> walk(child)
                fs.isFile(child) -> out += child
            }
        }
    }
    walk(dir)
    return out.sorted()
}

/** True when [path] is a file; invalid paths are not. */
@InternalEngineApi
public fun CliServices.isFile(path: String): Boolean = try {
    fs.isFile(path)
} catch (_: FileSystemException) {
    false
}

/**
 * Writes [text] to [path] (relative to cwd, UTF-8, replacing). Upstream lets the Node error reach the error mapper:
 * ENOENT → 30, EACCES/EPERM → 31; anything else here → 35.
 */
@InternalEngineApi
public fun CliServices.writeOutput(path: String, text: String) {
    try {
        fs.writeText(absolute(path), text)
    } catch (e: FileSystemException) {
        val code = when (e.failure) {
            FileFailure.NOT_FOUND -> CliErrorCode.FILE_NOT_FOUND
            FileFailure.PERMISSION_DENIED -> CliErrorCode.FILE_PERMISSION_DENIED
            else -> CliErrorCode.FILE_WRITE_FAILED
        }
        throw ApplicationError(code, "Could not write ${path}: ${e.message}", linkedMapOf("path" to absolute(path)), cause = e)
    }
}

/**
 * `--config` file of `generate models` / `generate fromTemplate` as a YAML/JSON object. Missing → `FILE_NOT_FOUND`
 * (30), unreadable → `FILE_READ_FAILED` (34), not YAML/JSON or not an object → `CLI_FLAG_VALUE_INVALID` (51).
 */
@InternalEngineApi
public suspend fun CliServices.loadConfigFile(path: String): Map<*, *> {
    val absolute = absolute(path)
    val text = try {
        fs.readText(absolute)
    } catch (e: FileSystemException) {
        val code = if (e.failure == FileFailure.NOT_FOUND) CliErrorCode.FILE_NOT_FOUND else CliErrorCode.FILE_READ_FAILED
        throw ApplicationError(code, "Could not read config file $path: ${e.message}", linkedMapOf("path" to absolute), cause = e)
    }
    val value = try {
        DocumentText.load(text)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        throw ApplicationError(CliErrorCode.CLI_FLAG_VALUE_INVALID, "Invalid config file $path: ${e.message}", linkedMapOf("path" to absolute), cause = e)
    }
    return value as? Map<*, *> ?: throw ApplicationError(
        CliErrorCode.CLI_FLAG_VALUE_INVALID,
        "Config file $path must be an object.",
        linkedMapOf("path" to absolute),
    )
}

private val SENSITIVE_QUERY_KEY = Regex("token|key|secret|password|auth", RegexOption.IGNORE_CASE)

/**
 * Removes credentials and sensitive query parameters from http(s) URLs; other values unchanged.
 * Upstream: src/apps/cli/internal/output/source.ts `redactUrl` (no URL normalization here).
 */
@InternalEngineApi
public fun redactUrl(value: String): String {
    val match = Regex("^(https?://)(?:[^/?#@]*@)?([^?#]*)(\\?[^#]*)?(#.*)?$", RegexOption.IGNORE_CASE).matchEntire(value) ?: return value
    val (scheme, rest, query, fragment) = match.destructured
    val redactedQuery = query.removePrefix("?").split('&').filter { it.isNotEmpty() }.joinToString("&", prefix = if (query.isEmpty()) "" else "?") {
        val key = it.substringBefore('=')
        if (SENSITIVE_QUERY_KEY.containsMatchIn(key)) "$key=[REDACTED]" else it
    }
    return scheme + rest + redactedQuery + fragment
}

/**
 * Where the input came from, for `--json` data (upstream `describeSource`): `url`, `file`, `context` (input is a
 * context name), `auto-detected` (no input), plus `stdin` (D30).
 */
@InternalEngineApi
public fun describeSource(services: CliServices, input: String?, spec: Specification): Map<String, Any?> =
    when (val source = spec.source) {
        is SpecSource.Url -> linkedMapOf("input" to redactUrl(input ?: source.url), "kind" to "url", "resolved" to redactUrl(source.url))
        SpecSource.Stdin -> linkedMapOf("input" to (input ?: "-"), "kind" to "stdin", "resolved" to "-")
        is SpecSource.File -> {
            val kind = when {
                input.isNullOrEmpty() -> "auto-detected"
                services.absolute(input) == source.absolutePath -> "file"
                else -> "context"
            }
            linkedMapOf("input" to (input ?: source.path), "kind" to kind, "resolved" to source.absolutePath)
        }
    }
