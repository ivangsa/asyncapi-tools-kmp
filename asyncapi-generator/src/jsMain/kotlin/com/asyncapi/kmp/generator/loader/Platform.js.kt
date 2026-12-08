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
    fun readdirSync(path: String, options: dynamic): Array<String>
    fun writeFileSync(path: String, data: Uint8Array)
    fun mkdirSync(path: String, options: dynamic)
    fun rmSync(path: String, options: dynamic)
}

@JsModule("node:os")
private external object NodeOs {
    fun homedir(): String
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

private object NodeTemplateFileSystem : TemplateFileSystem {
    override val home: String get() = NodeOs.homedir()

    override fun exists(path: String): Boolean = NodeFs.existsSync(path)

    override fun isDirectory(path: String): Boolean = NodeFs.statSync(path, js("({throwIfNoEntry: false})"))?.isDirectory() == true

    override fun readBytes(path: String): ByteArray = NodeFs.readFileSync(path).toBytes()

    override fun listFiles(dir: String): List<String> {
        val names = NodeFs.readdirSync(dir, js("({recursive: true})")).map { it.replace("\\", "/") }
        return names.filter { !isDirectory("$dir/$it") }.sorted()
    }

    override fun writeBytes(path: String, bytes: ByteArray) {
        NodeFs.mkdirSync(NodePath.dirname(path), js("({recursive: true})"))
        NodeFs.writeFileSync(path, bytes.toUint8())
    }

    override fun deleteRecursively(path: String) {
        NodeFs.rmSync(path, js("({recursive: true, force: true})"))
    }
}

public actual fun platformTemplateFileSystem(): TemplateFileSystem = NodeTemplateFileSystem

// Node >= 18 global fetch (follows redirects). Proxy: not honored (OQ28).
public actual fun platformTemplateHttp(): TemplateHttp = TemplateHttp { url, headers ->
    val init = js("({})")
    val h = js("({})")
    headers.forEach { (k, v) -> h[k] = v }
    init.headers = h
    val response: dynamic = awaitPromise(js("fetch")(url, init))
    val buffer: dynamic = awaitPromise(response.arrayBuffer())
    HttpResponse((response.status as Number).toInt(), Int8Array(buffer.unsafeCast<org.khronos.webgl.ArrayBuffer>()).unsafeCast<ByteArray>())
}

private suspend fun awaitPromise(promise: dynamic): dynamic = suspendCoroutine { c ->
    promise.then({ v: dynamic -> c.resume(v) }, { e: dynamic -> c.resumeWithException(Exception(e?.message?.toString() ?: e.toString())) })
}

public actual fun platformGitClient(): GitClient = GitClient { url, ref, dir ->
    val args = mutableListOf("clone", "--depth", "1", "--quiet")
    if (ref != null) args += listOf("--branch", ref)
    args += listOf(url, dir)
    val result = NodeChildProcess.spawnSync("git", args.toTypedArray(), js("({encoding: 'utf8'})"))
    when {
        result.error != null -> "cannot run git: ${result.error.message}"
        (result.status as Number?)?.toInt() != 0 -> ((result.stderr as String?)?.trim()).orEmpty().ifEmpty { "git exited with an error" }
        else -> {
            NodeFs.rmSync("$dir/.git", js("({recursive: true, force: true})"))
            null
        }
    }
}
