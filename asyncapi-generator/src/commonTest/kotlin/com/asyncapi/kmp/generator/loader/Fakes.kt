package com.asyncapi.kmp.generator.loader

/** In-memory [TemplateFileSystem]: files keyed by full path (`/`). */
internal class MemoryFileSystem(override val home: String = "/home/u") : TemplateFileSystem {
    val files = LinkedHashMap<String, ByteArray>()

    fun put(path: String, text: String) {
        files[path] = text.encodeToByteArray()
    }

    override fun exists(path: String): Boolean = path in files || isDirectory(path)

    override fun isDirectory(path: String): Boolean = files.keys.any { it.startsWith(path.trimEnd('/') + "/") }

    override fun readBytes(path: String): ByteArray = files[path] ?: throw IllegalStateException("no such file: $path")

    override fun listFiles(dir: String): List<String> =
        files.keys.filter { it.startsWith(dir.trimEnd('/') + "/") }.map { it.removePrefix(dir.trimEnd('/') + "/") }.sorted()

    override fun writeBytes(path: String, bytes: ByteArray) {
        files[path] = bytes
    }

    override fun deleteRecursively(path: String) {
        files.keys.removeAll { it == path || it.startsWith(path.trimEnd('/') + "/") }
    }
}

/** Serves [responses] by URL, records [calls]; unknown URL = 404; [failing] URLs throw. */
internal class FakeHttp(val responses: MutableMap<String, ByteArray> = mutableMapOf()) : TemplateHttp {
    val calls = mutableListOf<String>()
    val headersSeen = mutableListOf<Map<String, String>>()
    val failing = mutableSetOf<String>()

    override suspend fun get(url: String, headers: Map<String, String>): HttpResponse {
        calls += url
        headersSeen += headers
        if (url in failing) throw IllegalStateException("connection refused")
        val body = responses[url] ?: return HttpResponse(404, ByteArray(0))
        return HttpResponse(200, body)
    }
}

internal class FakeGit(val files: Map<String, String> = emptyMap(), val error: String? = null) : GitClient {
    val clones = mutableListOf<Triple<String, String?, String>>()
    lateinit var fs: MemoryFileSystem

    override suspend fun clone(url: String, ref: String?, dir: String): String? {
        clones += Triple(url, ref, dir)
        if (error != null) return error
        for ((p, t) in files) fs.put("$dir/$p", t)
        return null
    }
}

/** Zip with stored (method 0) entries. */
internal fun storedZip(entries: Map<String, String>): ByteArray {
    val out = ArrayList<Byte>()
    val central = ArrayList<Byte>()
    fun le(v: Long, n: Int, to: MutableList<Byte>) { for (i in 0 until n) to.add((v ushr (8 * i)).toByte()) }
    for ((name, text) in entries) {
        val nameB = name.encodeToByteArray()
        val data = text.encodeToByteArray()
        val offset = out.size.toLong()
        val crc = Crc32.of(data).toLong() and 0xffffffffL
        le(0x04034b50, 4, out); le(20, 2, out); le(0, 2, out); le(0, 2, out); le(0, 4, out); le(crc, 4, out)
        le(data.size.toLong(), 4, out); le(data.size.toLong(), 4, out); le(nameB.size.toLong(), 2, out); le(0, 2, out)
        out.addAll(nameB.toList()); out.addAll(data.toList())
        le(0x02014b50, 4, central); le(20, 2, central); le(20, 2, central); le(0, 2, central); le(0, 2, central)
        le(0, 4, central); le(crc, 4, central); le(data.size.toLong(), 4, central); le(data.size.toLong(), 4, central)
        le(nameB.size.toLong(), 2, central); le(0, 2, central); le(0, 2, central); le(0, 2, central); le(0, 2, central)
        le(0, 4, central); le(offset, 4, central); central.addAll(nameB.toList())
    }
    val cdOffset = out.size.toLong()
    out.addAll(central)
    le(0x06054b50, 4, out); le(0, 2, out); le(0, 2, out)
    le(entries.size.toLong(), 2, out); le(entries.size.toLong(), 2, out)
    le(central.size.toLong(), 4, out); le(cdOffset, 4, out); le(0, 2, out)
    return out.toByteArray()
}

/** Deflated (level 9, python `zipfile`) archive: `sdk-main/` with manifest, a 300-line `big.hbs`, `partials/p.hbs`, `helpers/h.js`. */
internal const val DEFLATED_ZIP_BASE64: String =
        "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" +
        "anNQSwUGAAAAAAQABAATAQAAYQUAAAAA"

internal fun bigTemplate(): String =
    (0 until 300).joinToString("") { i -> "line $i: hello {{name}} world ${"abcdefghij"[i % 10].toString().repeat(i % 7 + 1)}\n" }

internal const val MANIFEST = "name: sdk\ntemplates:\n  - {slot: common, template: a.hbs, target: a.txt}\n"
