package com.asyncapi.kmp.cli.testing

import com.asyncapi.kmp.engine.CliServices
import com.asyncapi.kmp.engine.input.LoaderFactory
import com.asyncapi.kmp.engine.input.ProxyChoice
import com.asyncapi.kmp.engine.input.ProxySettings
import com.asyncapi.kmp.engine.io.CliEnvironment
import com.asyncapi.kmp.engine.io.platformFileSystem
import com.asyncapi.kmp.engine.io.ProxyRouting
import com.asyncapi.kmp.engine.io.ProcessResult
import com.asyncapi.kmp.engine.io.ProcessRunner
import com.asyncapi.kmp.engine.io.TemplateTransport
import com.asyncapi.kmp.engine.io.TransportResponse
import io.zenwave360.jsonrefparser.io.DocumentLoader
import io.zenwave360.jsonrefparser.io.defaultLoaders
import io.zenwave360.jsonrefparser.model.AuthenticationType
import io.zenwave360.jsonrefparser.model.AuthenticationValue

/** Injected environment: never the real `~`/cwd/env/stdin. */
internal class FakeEnvironment(
    override val cwd: String,
    override val home: String,
    val variables: MutableMap<String, String> = mutableMapOf(),
    var stdin: String = "",
) : CliEnvironment {
    override fun variable(name: String): String? = variables[name]
    override fun readStdin(): String = stdin
}

/** One recorded HTTP request of [FakeHttp]: URL + the auth headers JSRP would send. */
internal class FakeRequest(val url: String, val headers: Map<String, String>, val proxy: ProxyChoice? = null)

/**
 * Local fake for HTTP (no network in tests): serves [responses] by URL, records each request with the headers the
 * JSRP HTTP loaders inject (`AuthenticationValue` of type HEADER matching the URL). Unknown URL → failure.
 */
internal class FakeHttp(val responses: MutableMap<String, String> = mutableMapOf()) : LoaderFactory {
    val requests = mutableListOf<FakeRequest>()

    override fun create(auth: List<AuthenticationValue>, proxy: ProxyChoice?): List<DocumentLoader> =
        listOf(Loader(auth, proxy)) + defaultLoaders(emptyList()).filterNot { it.canLoad("https://example.com/") }

    private inner class Loader(private val auth: List<AuthenticationValue>, private val proxy: ProxyChoice?) : DocumentLoader {
        override fun canLoad(uri: String) = uri.startsWith("http://") || uri.startsWith("https://")

        override suspend fun load(uri: String): String {
            val headers = auth.filter { it.type == AuthenticationType.HEADER && it.matches(uri) }.associate { it.key to it.value }
            requests += FakeRequest(uri, headers, proxy)
            return responses[uri] ?: throw io.zenwave360.jsonrefparser.io.HttpStatusException(404, "Not Found", uri)
        }
    }
}

/** Records proxy routing per fetched URL instead of touching the platform. */
internal class RecordingProxyRouting : ProxyRouting {
    val routed = mutableListOf<Pair<String, ProxyChoice>>()
    override fun route(url: String, choice: ProxyChoice, settings: ProxySettings) {
        routed += url to choice
    }
}

/**
 * Scripted `git`: [answers] by joined args after the leading `-C dir` / `-c k=v` pairs; unknown commands behave like
 * a missing executable (exit -1). [calls] keep the full command line and [cwds] the working directories.
 */
internal class FakeProcesses(val answers: MutableMap<String, ProcessResult> = mutableMapOf()) : ProcessRunner {
    val calls = mutableListOf<List<String>>()
    val cwds = mutableListOf<String>()
    override fun run(command: String, args: List<String>, cwd: String): ProcessResult {
        calls += listOf(command) + args
        cwds += cwd
        var rest = args
        while (rest.size >= 2 && (rest[0] == "-C" || rest[0] == "-c")) rest = rest.drop(2)
        return answers[rest.joinToString(" ")] ?: ProcessResult(-1, "", "cannot run $command")
    }
}

/** Scripted template downloads: [responses] by URL (unknown URL: 404); records url, headers and proxy. */
internal class FakeTransport(val responses: MutableMap<String, TransportResponse> = mutableMapOf()) : TemplateTransport {
    class Call(val url: String, val headers: Map<String, String>, val proxy: ProxyChoice?)
    val calls = mutableListOf<Call>()
    override suspend fun get(url: String, headers: Map<String, String>, proxy: ProxyChoice?): TransportResponse {
        calls += Call(url, headers, proxy)
        return responses[url] ?: TransportResponse(404, ByteArray(0))
    }
}

/** A temp `home` + `work` (cwd) on the real file system, fake HTTP and proxy routing. */
internal class TestWorld {
    val root: String = createTempDirectory()
    val fs = platformFileSystem()
    val home: String = path("home").also { fs.createDirectories(it) }
    val cwd: String = path("work").also { fs.createDirectories(it) }
    val env = FakeEnvironment(cwd, home, mutableMapOf("NO_COLOR" to "1"))
    val http = FakeHttp()
    val proxyRouting = RecordingProxyRouting()
    val processes = FakeProcesses()
    val transport = FakeTransport()
    val services = CliServices(env, fs, http, processes, transport, proxyRouting)

    /** Fresh services (stores cache their paths per run, like a new process) over the same home/cwd/fakes. */
    fun newServices() = CliServices(env, fs, http, processes, transport, proxyRouting)

    /** Runs `asyncapi <args>` in-process with [newServices]. */
    suspend fun run(vararg args: String): CliResult = cli(*args, services = newServices())

    fun path(relative: String): String = fs.resolve(root, relative)

    /** Writes [text] at [relative] under cwd (or an absolute path), creating parents. Returns the absolute path. */
    fun write(relative: String, text: String): String {
        val file = fs.resolve(cwd, relative)
        fs.parent(file)?.let { fs.createDirectories(it) }
        fs.writeText(file, text)
        return file
    }

    fun read(absolute: String): String = fs.readText(absolute)

    fun close() = deleteRecursively(root)
}

/** Runs [block] in a fresh [TestWorld], deleting it afterwards. */
internal inline fun <T> withWorld(block: TestWorld.() -> T): T {
    val world = TestWorld()
    try {
        return world.block()
    } finally {
        world.close()
    }
}
