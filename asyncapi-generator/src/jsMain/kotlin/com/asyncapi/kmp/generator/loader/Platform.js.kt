package com.asyncapi.kmp.generator.loader

import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.suspendCoroutine
import org.khronos.webgl.Int8Array
import org.khronos.webgl.Uint8Array

@JsModule("node:fs")
private external object NodeFs {
    fun existsSync(path: String): Boolean
    fun statSync(path: String, options: dynamic): dynamic
    fun readFileSync(path: String): Uint8Array
    fun readdirSync(path: String, options: dynamic): dynamic
    fun writeFileSync(path: String, data: Uint8Array)
    fun mkdirSync(path: String, options: dynamic)
    fun rmSync(path: String, options: dynamic)
}

@JsModule("node:os")
private external object NodeOs {
    fun homedir(): String
    fun tmpdir(): String
}

@JsModule("node:path")
private external object NodePath {
    fun dirname(path: String): String
}

@JsModule("node:child_process")
private external object NodeChildProcess {
    fun spawnSync(command: String, args: Array<String>, options: dynamic): dynamic
}

private fun ByteArray.toUint8(): Uint8Array {
    val i8 = unsafeCast<Int8Array>()
    return Uint8Array(i8.buffer, i8.byteOffset, i8.length)
}

private fun Uint8Array.toBytes(): ByteArray = Int8Array(buffer, byteOffset, length).unsafeCast<ByteArray>().copyOf()

/**
 * Node throws plain JS `Error`s, which are not Kotlin `Exception`s: loader `catch (e: Exception)` blocks would never
 * see them. Every Node call goes through this and rethrows as a Kotlin exception.
 */
private inline fun <T> node(block: () -> T): T =
    try {
        block()
    } catch (e: dynamic) {
        // any JS `Error` is `is Throwable` in Kotlin/JS, but only Kotlin exceptions are `is Exception`
        if (e is Exception) throw e
        val message: Any? = e?.message
        val text: String = if (message is String && message.isNotBlank()) message else "file system error"
        throw RuntimeException(text)
    }

private object NodeTemplateFileSystem : TemplateFileSystem {
    override val home: String get() = node { NodeOs.homedir() }

    override fun exists(path: String): Boolean = node { NodeFs.existsSync(path) }

    override fun isDirectory(path: String): Boolean =
        node { NodeFs.statSync(path, js("({throwIfNoEntry: false})"))?.isDirectory() == true }

    override fun readBytes(path: String): ByteArray = node { NodeFs.readFileSync(path).toBytes() }

    // Manual walk: `readdirSync({recursive})` needs Node >= 18.17.
    override fun listFiles(dir: String): List<String> {
        val out = mutableListOf<String>()
        fun walk(rel: String) {
            val abs = if (rel.isEmpty()) dir else "$dir/$rel"
            for (name in node { NodeFs.readdirSync(abs, js("({withFileTypes: true})")) }.unsafeCast<Array<dynamic>>()) {
                val child = if (rel.isEmpty()) name.name as String else "$rel/${name.name as String}"
                if (name.isDirectory() as Boolean) walk(child)
                else if (name.isFile() as Boolean) out += child
                else if (name.isSymbolicLink() as Boolean && exists("$dir/$child") && !isDirectory("$dir/$child")) out += child
            }
        }
        walk("")
        return out.sorted()
    }

    override fun writeBytes(path: String, bytes: ByteArray) {
        node {
            NodeFs.mkdirSync(NodePath.dirname(path), js("({recursive: true})"))
            NodeFs.writeFileSync(path, bytes.toUint8())
        }
    }

    override fun deleteRecursively(path: String) {
        node { NodeFs.rmSync(path, js("({recursive: true, force: true})")) }
    }
}

public actual fun platformTemplateFileSystem(): TemplateFileSystem = NodeTemplateFileSystem

// Node >= 18 global fetch. Redirects are followed manually (max 10) so an https -> http downgrade can be rejected,
// like on the JVM. Proxy: not honored (OQ28).
public actual fun platformTemplateHttp(): TemplateHttp = TemplateHttp { url, headers ->
    var current = url
    var redirects = 0
    while (true) {
        val init = js("({})")
        val h = js("({})")
        headers.forEach { (k, v) -> h[k] = v }
        init.headers = h
        init.redirect = "manual"
        val response: dynamic = awaitPromise(js("fetch")(current, init))
        val status = (response.status as Number).toInt()
        if (status in 300..399 && status != 304) {
            val location = response.headers.get("location") as String?
            if (location != null) {
                if (++redirects > 10) throw RuntimeException("too many redirects: $url")
                val next = js("new URL(location, current).href") as String
                if (current.startsWith("https://") && !next.startsWith("https://")) {
                    throw RuntimeException("refusing redirect from https to non-https: $next")
                }
                current = next
                continue
            }
        }
        val buffer: dynamic = awaitPromise(response.arrayBuffer())
        return@TemplateHttp HttpResponse(status, Int8Array(buffer.unsafeCast<org.khronos.webgl.ArrayBuffer>()).unsafeCast<ByteArray>())
    }
    @Suppress("UNREACHABLE_CODE")
    error("unreachable")
}

private suspend fun awaitPromise(promise: dynamic): dynamic = suspendCoroutine { c ->
    promise.then({ v: dynamic -> c.resume(v) }, { e: dynamic -> c.resumeWithException(Exception(e?.message?.toString() ?: e.toString())) })
}

public actual fun platformGitClient(): GitClient = GitClient { url, ref, dir ->
    val env: dynamic = js("process.env")
    val windows = js("process.platform") == "win32"
    val git = findGit(env.PATH as String?, env.PATHEXT as String?, windows) { p -> node { NodeFs.statSync(p, js("({throwIfNoEntry: false})"))?.isFile() == true } }
        ?: return@GitClient "cannot run git: not found on PATH"
    val opts: dynamic = js("({encoding: 'utf8'})")
    opts.cwd = NodeOs.tmpdir() // neutral cwd
    val result = NodeChildProcess.spawnSync(git, gitCloneArgs(url, ref, dir).toTypedArray(), opts)
    when {
        result.error != null -> "cannot run git: ${result.error.message}"
        (result.status as Number?)?.toInt() != 0 -> ((result.stderr as String?)?.trim()).orEmpty().ifEmpty { "git exited with an error" }
        else -> {
            node { NodeFs.rmSync("$dir/.git", js("({recursive: true, force: true})")) }
            null
        }
    }
}
