package com.asyncapi.kmp.cli.io

import com.asyncapi.kmp.cli.errors.ApplicationError
import com.asyncapi.kmp.cli.errors.CliErrorCode
import com.asyncapi.kmp.cli.input.ProxyChoice
import java.io.IOException
import java.net.ConnectException
import java.net.InetSocketAddress
import java.net.NoRouteToHostException
import java.net.Proxy
import java.net.ProxySelector
import java.net.SocketAddress
import java.net.SocketTimeoutException
import java.net.URI
import java.net.UnknownHostException
import java.net.http.HttpTimeoutException
import java.nio.file.AccessDeniedException
import java.nio.file.Files
import java.nio.file.NoSuchFileException
import java.nio.file.NotDirectoryException
import java.nio.file.Paths
import com.asyncapi.kmp.cli.input.ProxySettings

private object PlatformFileSystem : FileSystem {
    override fun resolve(base: String, path: String): String =
        io(path) { Paths.get(base).resolve(path).toAbsolutePath().normalize().toString() }

    override fun parent(path: String): String? = Paths.get(path).parent?.toString()

    override fun isFile(path: String): Boolean = Files.isRegularFile(Paths.get(path))

    override fun isDirectory(path: String): Boolean = Files.isDirectory(Paths.get(path))

    override fun readText(path: String): String = io(path) {
        val p = Paths.get(path)
        if (Files.isDirectory(p)) throw FileSystemException(FileFailure.IS_DIRECTORY, path, "$path is a directory")
        Files.readString(p, Charsets.UTF_8)
    }

    override fun writeText(path: String, text: String) = io(path) {
        Files.writeString(Paths.get(path), text, Charsets.UTF_8)
        Unit
    }

    override fun writeBytes(path: String, bytes: ByteArray) = io(path) {
        Files.write(Paths.get(path), bytes)
        Unit
    }

    override fun createDirectories(path: String) = io(path) {
        Files.createDirectories(Paths.get(path))
        Unit
    }

    override fun children(path: String): List<String> = try {
        val p = Paths.get(path)
        if (!Files.isDirectory(p)) emptyList()
        else Files.list(p).use { stream -> stream.map { it.fileName.toString() }.toList() }
    } catch (_: Exception) {
        emptyList()
    }

    private inline fun <T> io(path: String, block: () -> T): T =
        try {
            block()
        } catch (e: FileSystemException) {
            throw e
        } catch (e: NoSuchFileException) {
            throw FileSystemException(FileFailure.NOT_FOUND, path, "ENOENT: no such file or directory, '$path'", e)
        } catch (e: NotDirectoryException) {
            throw FileSystemException(FileFailure.NOT_FOUND, path, "ENOTDIR: not a directory, '$path'", e)
        } catch (e: AccessDeniedException) {
            throw FileSystemException(FileFailure.PERMISSION_DENIED, path, "EACCES: permission denied, '$path'", e)
        } catch (e: IOException) {
            throw FileSystemException(FileFailure.OTHER, path, e.message ?: e.toString(), e)
        } catch (e: java.nio.file.InvalidPathException) {
            throw FileSystemException(FileFailure.NOT_FOUND, path, e.message ?: e.toString(), e)
        }
}

private object PlatformEnvironment : CliEnvironment {
    override val cwd: String get() = Paths.get("").toAbsolutePath().toString()
    override val home: String get() = System.getProperty("user.home")
    override fun variable(name: String): String? = System.getenv(name)
    override fun readStdin(): String = System.`in`.readBytes().toString(Charsets.UTF_8)
}

/**
 * JSRP `HttpLoader` uses `HttpURLConnection` with no proxy parameter (OQ22), so the proxy is routed through the
 * JVM-wide default [ProxySelector]: installed on the first proxied fetch, it asks the run's [ProxySettings] for
 * every URL (redirects included) and delegates direct ones to the previous default (`-Dhttps.proxyHost`, `java.net.useSystemProxies`).
 * Proxy credentials (`user:pass@`) are refused: they would need a JVM-wide `Authenticator`.
 */
private object JvmProxyRouting : ProxyRouting {
    @Volatile
    private var settings: ProxySettings = ProxySettings.NONE

    private val selector: ProxySelector by lazy {
        val fallback: ProxySelector? = ProxySelector.getDefault()
        object : ProxySelector() {
            override fun select(uri: URI): List<Proxy> =
                settings.proxyFor(uri.toString())
                    ?.let { listOf(Proxy(Proxy.Type.HTTP, InetSocketAddress.createUnresolved(it.host, it.port))) }
                    ?: fallback?.select(uri) ?: listOf(Proxy.NO_PROXY)

            override fun connectFailed(uri: URI, sa: SocketAddress, ioe: IOException) {
                fallback?.connectFailed(uri, sa, ioe)
            }
        }.also { ProxySelector.setDefault(it) }
    }

    override fun route(url: String, choice: ProxyChoice, settings: ProxySettings) {
        if (choice.userInfo != null) {
            throw ApplicationError(
                CliErrorCode.PROXY_CONFIGURATION_INVALID,
                "Proxy credentials are not supported (proxy ${choice.host}:${choice.port}); see OQ22.",
                details = linkedMapOf("url" to url),
            )
        }
        this.settings = settings
        selector
    }
}

internal actual fun platformFileSystem(): FileSystem = PlatformFileSystem

internal actual fun platformEnvironment(): CliEnvironment = PlatformEnvironment

internal actual fun platformProxyRouting(): ProxyRouting = JvmProxyRouting

internal actual fun classifyFetchError(error: Throwable): CliErrorCode {
    val chain = generateSequence(error) { it.cause }.take(16).toList()
    return when {
        chain.any { it is SocketTimeoutException || it is HttpTimeoutException } -> CliErrorCode.NETWORK_TIMEOUT
        chain.any { it is ConnectException || it is UnknownHostException || it is NoRouteToHostException } ->
            CliErrorCode.CONNECTION_FAILED
        else -> CliErrorCode.URL_FETCH_FAILED
    }
}
