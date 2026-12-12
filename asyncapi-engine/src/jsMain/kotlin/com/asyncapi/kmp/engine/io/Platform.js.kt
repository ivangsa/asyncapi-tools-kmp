package com.asyncapi.kmp.engine.io

import com.asyncapi.kmp.engine.InternalEngineApi
import com.asyncapi.kmp.engine.errors.ApplicationError
import com.asyncapi.kmp.engine.errors.CliErrorCode
import com.asyncapi.kmp.engine.input.ProxyChoice
import com.asyncapi.kmp.engine.input.ProxySettings
import com.asyncapi.kmp.engine.input.ProxySource
import io.zenwave360.jsonrefparser.io.DocumentLoader
import io.zenwave360.jsonrefparser.io.FetchLoader
import io.zenwave360.jsonrefparser.io.defaultLoaders
import io.zenwave360.jsonrefparser.model.AuthenticationValue
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.suspendCoroutine

@JsModule("node:fs")
private external object NodeFs {
    fun readFileSync(path: dynamic, encoding: String): String
    fun writeFileSync(path: String, data: String, encoding: String)
    fun writeFileSync(path: String, data: dynamic)
    fun mkdirSync(path: String, options: dynamic)
    fun statSync(path: String, options: dynamic): dynamic
    fun readdirSync(path: String): Array<String>
}

@JsModule("node:path")
private external object NodePath {
    fun resolve(vararg paths: String): String
    fun dirname(path: String): String
}

@JsModule("node:os")
private external object NodeOs {
    fun homedir(): String
}

private external val process: dynamic

private fun stat(path: String): dynamic = try {
    NodeFs.statSync(path, js("({throwIfNoEntry: false})"))
} catch (_: Throwable) {
    null
}

private fun failureOf(code: String?): FileFailure = when (code) {
    "ENOENT", "ENOTDIR" -> FileFailure.NOT_FOUND
    "EACCES", "EPERM" -> FileFailure.PERMISSION_DENIED
    "EISDIR" -> FileFailure.IS_DIRECTORY
    else -> FileFailure.OTHER
}

private inline fun <T> io(path: String, block: () -> T): T =
    try {
        block()
    } catch (e: Throwable) {
        val code = e.asDynamic().code as? String
        throw FileSystemException(failureOf(code), path, e.message ?: e.toString(), e)
    }

private object PlatformFileSystem : FileSystem {
    override fun resolve(base: String, path: String): String = NodePath.resolve(base, path)

    override fun parent(path: String): String? = NodePath.dirname(path).takeIf { it != path }

    override fun isFile(path: String): Boolean = stat(path)?.isFile() == true

    override fun isDirectory(path: String): Boolean = stat(path)?.isDirectory() == true

    override fun readText(path: String): String = io(path) { NodeFs.readFileSync(path, "utf8") }

    override fun writeText(path: String, text: String) = io(path) { NodeFs.writeFileSync(path, text, "utf8") }

    override fun writeBytes(path: String, bytes: ByteArray) = io(path) {
        val data = bytes.unsafeCast<org.khronos.webgl.Int8Array>()
        NodeFs.writeFileSync(path, org.khronos.webgl.Uint8Array(data.buffer, data.byteOffset, data.length))
    }

    override fun createDirectories(path: String) = io(path) { NodeFs.mkdirSync(path, js("({recursive: true})")) }

    override fun children(path: String): List<String> = try {
        if (!isDirectory(path)) emptyList() else NodeFs.readdirSync(path).toList()
    } catch (_: Throwable) {
        emptyList()
    }
}

private object PlatformEnvironment : CliEnvironment {
    override val cwd: String get() = process.cwd() as String
    override val home: String get() = NodeOs.homedir()
    override fun variable(name: String): String? = process.env[name] as? String
    override fun readStdin(): String = NodeFs.readFileSync(0, "utf8")
}

/**
 * Template downloads use global `fetch` without dispatcher: a proxy can only be honoured by Node itself, for env
 * proxies with `NODE_USE_ENV_PROXY=1` (Node >= 24.5, reads the same `HTTPS_PROXY`/`HTTP_PROXY`/`NO_PROXY`).
 * Anything else is refused (exit 42) instead of silently fetching directly.
 */
private val NodeProxyRouting = ProxyRouting { url, choice: ProxyChoice, _: ProxySettings ->
    if (nodeEnvProxy(choice)) return@ProxyRouting
    throw proxyRefused(url, choice)
}

private fun nodeEnvProxy(choice: ProxyChoice): Boolean =
    choice.source == ProxySource.ENV && (process.env["NODE_USE_ENV_PROXY"] as? String) == "1"

private fun proxyRefused(url: String?, choice: ProxyChoice, cause: Throwable? = null): ApplicationError {
    val hint = if (choice.source == ProxySource.ENV) {
        "set NODE_USE_ENV_PROXY=1 (Node >= 24.5) to let Node use HTTPS_PROXY/HTTP_PROXY, install the `undici` package, or use the JVM build"
    } else {
        "install the `undici` package (ProxyAgent), use HTTPS_PROXY/HTTP_PROXY with NODE_USE_ENV_PROXY=1 (Node >= 24.5), or the JVM build"
    }
    return ApplicationError(
        CliErrorCode.PROXY_ERROR,
        "Proxy ${choice.host}:${choice.port} cannot be applied on Node.js${url?.let { " to $it" } ?: ""}: $hint.",
        details = linkedMapOf("url" to url, "proxy" to "${choice.host}:${choice.port}"),
        cause = cause,
    )
}

/**
 * [FetchLoader] with an undici `ProxyAgent` dispatcher (OQ22). `undici` is loaded on first fetch (optional peer: Node does
 * not expose its bundled one); missing -> `NODE_USE_ENV_PROXY=1` env proxy if applicable, else PROXY_ERROR (never direct).
 */
private class ProxiedFetchLoader(private val auth: List<AuthenticationValue>, private val choice: ProxyChoice) : DocumentLoader {
    private var delegate: FetchLoader? = null

    override fun canLoad(uri: String): Boolean = FetchLoader(auth).canLoad(uri)

    override suspend fun load(uri: String): String {
        val loader = delegate ?: createLoader(uri).also { delegate = it }
        return loader.load(uri)
    }

    private suspend fun createLoader(uri: String): FetchLoader {
        val agent = try {
            val undici: dynamic = awaitPromise(js("import('undici')"))
            val create = js("(function(u, url) { return new u.ProxyAgent(url); })")
            create(undici, choice.url)
        } catch (e: Throwable) {
            if (nodeEnvProxy(choice)) return FetchLoader(auth)
            throw proxyRefused(uri, choice, e)
        }
        return FetchLoader(auth).withDispatcher(agent)
    }
}

@InternalEngineApi
public actual fun platformFileSystem(): FileSystem = PlatformFileSystem

@InternalEngineApi
public actual fun platformEnvironment(): CliEnvironment = PlatformEnvironment

@InternalEngineApi
public actual fun platformProxyRouting(): ProxyRouting = NodeProxyRouting

@InternalEngineApi
public actual fun platformLoaders(auth: List<AuthenticationValue>, proxy: ProxyChoice?): List<DocumentLoader> {
    val loaders = defaultLoaders(auth)
    if (proxy == null) return loaders
    return loaders.map { if (it is FetchLoader) ProxiedFetchLoader(auth, proxy) else it }
}

private suspend fun awaitPromise(promise: dynamic): dynamic = suspendCoroutine { continuation ->
    promise.then(
        { value: dynamic -> continuation.resume(value) },
        { error: dynamic -> continuation.resumeWithException(Exception(error?.message?.toString() ?: error.toString())) },
    )
}

private val TIMEOUT_CODES = setOf(
    "ETIMEDOUT", "ESOCKETTIMEDOUT", "UND_ERR_CONNECT_TIMEOUT", "UND_ERR_HEADERS_TIMEOUT", "UND_ERR_BODY_TIMEOUT",
)
private val CONNECTION_CODES = setOf(
    "ECONNREFUSED", "ECONNRESET", "ENOTFOUND", "EAI_AGAIN", "EHOSTUNREACH", "ENETUNREACH", "EPIPE", "UND_ERR_SOCKET",
)

/** Upstream `classifyFetchError`: `name`/`code` over the error, its `cause` chain and aggregated `errors`. */
@InternalEngineApi
public actual fun classifyFetchError(error: Throwable): CliErrorCode {
    val names = mutableListOf<String>()
    val codes = mutableListOf<String>()
    val seen = mutableListOf<dynamic>()
    fun collect(e: dynamic) {
        if (e == null || e == undefined || jsTypeOf(e) != "object" || seen.any { it === e } || seen.size > 32) return
        seen.add(e)
        (e.name as? String)?.let { names += it }
        (e.code as? String)?.let { codes += it }
        collect(e.cause)
        val errors = e.errors
        if (js("Array").isArray(errors) as Boolean) (errors as Array<dynamic>).forEach { collect(it) }
    }
    collect(error)
    return when {
        names.any { it == "TimeoutError" || it == "AbortError" } || codes.any { it in TIMEOUT_CODES } -> CliErrorCode.NETWORK_TIMEOUT
        "ERR_INVALID_URL" in codes -> CliErrorCode.URL_FETCH_FAILED
        codes.any { it in CONNECTION_CODES } || (error.asDynamic().name == "TypeError" && error.message == "fetch failed") -> CliErrorCode.CONNECTION_FAILED
        else -> CliErrorCode.URL_FETCH_FAILED
    }
}
