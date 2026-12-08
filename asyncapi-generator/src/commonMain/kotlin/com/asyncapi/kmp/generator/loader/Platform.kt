package com.asyncapi.kmp.generator.loader

/**
 * File access of the loaders (injectable; tests use an in-memory one). Paths use `/` or native separators; the loader
 * builds paths with `/`. Failures throw (the loader turns them into diagnostics).
 */
public interface TemplateFileSystem {
    /** User home (`~`): the cache lives in `<home>/.asyncapi/templates`. */
    public val home: String

    public fun exists(path: String): Boolean

    public fun isDirectory(path: String): Boolean

    public fun readBytes(path: String): ByteArray

    /** Every file below [dir] (recursive), relative to [dir], `/`-separated, sorted by code point. */
    public fun listFiles(dir: String): List<String>

    /** Writes [bytes], creating parent directories (`mkdir -p`). */
    public fun writeBytes(path: String, bytes: ByteArray)

    /** Deletes a file or directory tree; no-op if absent. */
    public fun deleteRecursively(path: String)
}

/** Response of [TemplateHttp.get]. */
public class HttpResponse(public val status: Int, public val body: ByteArray)

/**
 * Binary HTTP GET for remote sets (zip archives). Redirects are followed. Proxy and auth (D30) are the
 * implementation's business: the CLI wraps its own settings; [platformTemplateHttp] honors none (OQ28).
 */
public fun interface TemplateHttp {
    /** Network failures throw. */
    public suspend fun get(url: String, headers: Map<String, String>): HttpResponse
}

/** Clones a git repository into [dir] (no `.git` kept). Returns an error message, `null` on success. */
public fun interface GitClient {
    public suspend fun clone(url: String, ref: String?, dir: String): String?
}

/** Real file system of the platform (JVM `java.io`, Node `fs`). */
public expect fun platformTemplateFileSystem(): TemplateFileSystem

/** Real HTTP client of the platform (JVM `java.net.http`, Node `fetch`). */
public expect fun platformTemplateHttp(): TemplateHttp

/** `git` executable of the platform (JVM/Node: system `git` on PATH, `git clone --depth 1`). */
public expect fun platformGitClient(): GitClient
