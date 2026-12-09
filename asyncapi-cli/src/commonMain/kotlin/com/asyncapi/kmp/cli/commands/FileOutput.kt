package com.asyncapi.kmp.cli.commands

import com.asyncapi.kmp.cli.CliServices
import com.asyncapi.kmp.cli.errors.ApplicationError
import com.asyncapi.kmp.cli.errors.CliErrorCode
import com.asyncapi.kmp.cli.input.SpecSource
import com.asyncapi.kmp.cli.input.Specification
import com.asyncapi.kmp.cli.io.FileFailure
import com.asyncapi.kmp.cli.io.FileSystemException

/** [path] resolved against cwd (upstream `path.resolve`). */
internal fun CliServices.absolute(path: String): String = fs.resolve(env.cwd, path)

/** Every file under [dir], absolute, sorted. A missing directory is empty. */
internal fun CliServices.listTree(dir: String): List<String> {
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
internal fun CliServices.isFile(path: String): Boolean = try {
    fs.isFile(path)
} catch (_: FileSystemException) {
    false
}

/**
 * Writes [text] to [path] (relative to cwd, UTF-8, replacing). Upstream lets the Node error reach the error mapper:
 * ENOENT → 30, EACCES/EPERM → 31; anything else here → 35.
 */
internal fun CliServices.writeOutput(path: String, text: String) {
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

private val SENSITIVE_QUERY_KEY = Regex("token|key|secret|password|auth", RegexOption.IGNORE_CASE)

/**
 * Removes credentials and sensitive query parameters from http(s) URLs; other values unchanged.
 * Upstream: src/apps/cli/internal/output/source.ts `redactUrl` (no URL normalization here).
 */
internal fun redactUrl(value: String): String {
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
internal fun describeSource(services: CliServices, input: String?, spec: Specification): Map<String, Any?> =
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
