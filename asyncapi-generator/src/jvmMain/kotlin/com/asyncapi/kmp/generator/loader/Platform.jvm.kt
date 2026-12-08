package com.asyncapi.kmp.generator.loader

import java.io.File
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse.BodyHandlers
import java.time.Duration

private object JvmTemplateFileSystem : TemplateFileSystem {
    override val home: String get() = System.getProperty("user.home")

    override fun exists(path: String): Boolean = File(path).exists()

    override fun isDirectory(path: String): Boolean = File(path).isDirectory

    override fun readBytes(path: String): ByteArray = File(path).readBytes()

    override fun listFiles(dir: String): List<String> {
        // `Files.walk` does not follow symlinked directories (no cycles); symlinks to files are listed.
        val root = File(dir).toPath()
        return java.nio.file.Files.walk(root).use { paths ->
            paths.filter { java.nio.file.Files.isRegularFile(it) }
                .map { root.relativize(it).toString().replace(java.io.File.separatorChar, '/') }
                .toList().sorted()
        }
    }

    override fun writeBytes(path: String, bytes: ByteArray) {
        val f = File(path)
        f.parentFile?.mkdirs()
        f.writeBytes(bytes)
    }

    override fun deleteRecursively(path: String) {
        File(path).deleteRecursively()
    }
}

public actual fun platformTemplateFileSystem(): TemplateFileSystem = JvmTemplateFileSystem

// Blocking `send` (the loader runs once per generation). Proxy/auth: system defaults only (OQ28).
private val client: HttpClient by lazy {
    HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).connectTimeout(Duration.ofSeconds(30)).build()
}

public actual fun platformTemplateHttp(): TemplateHttp = TemplateHttp { url, headers ->
    val request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(120)).GET()
    headers.forEach { (k, v) -> request.header(k, v) }
    val response = client.send(request.build(), BodyHandlers.ofByteArray())
    HttpResponse(response.statusCode(), response.body())
}

public actual fun platformGitClient(): GitClient = GitClient { url, ref, dir ->
    val command = mutableListOf("git", "clone", "--depth", "1", "--quiet")
    if (ref != null) command += listOf("--branch", ref)
    command += listOf(url, dir)
    try {
        val process = ProcessBuilder(command).redirectErrorStream(true).start()
        val output = process.inputStream.readBytes().decodeToString().trim()
        if (process.waitFor() != 0) {
            output.ifEmpty { "git exited with an error" }
        } else {
            File(dir, ".git").deleteRecursively()
            null
        }
    } catch (e: java.io.IOException) {
        "cannot run git: ${e.message}"
    }
}
