package com.asyncapi.kmp.engine.io

import com.asyncapi.kmp.engine.InternalEngineApi
import com.asyncapi.kmp.engine.errors.ApplicationError
import com.asyncapi.kmp.engine.errors.CliErrorCode
import com.asyncapi.kmp.engine.input.ProxyChoice
import java.io.IOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.URLDecoder
import java.net.UnknownHostException
import java.net.http.HttpTimeoutException
import java.nio.file.AccessDeniedException
import java.nio.file.Files
import java.nio.file.NoSuchFileException
import java.nio.file.NotDirectoryException
import java.nio.file.Paths
import com.asyncapi.kmp.engine.input.ProxySettings
import io.zenwave360.jsonrefparser.io.HttpLoader
import io.zenwave360.jsonrefparser.io.HttpProxy
import io.zenwave360.jsonrefparser.io.defaultLoaders
import io.zenwave360.jsonrefparser.io.DocumentLoader
import io.zenwave360.jsonrefparser.model.AuthenticationValue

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
 * Template downloads use an explicit per-request proxy but send no proxy credentials: refuse `user:pass@` proxies.
 * (JSRP document loaders take credentials through `HttpProxy`, see [platformLoaders].)
 */
private object JvmProxyRouting : ProxyRouting {
    override fun route(url: String, choice: ProxyChoice, settings: ProxySettings) {
        if (choice.userInfo != null) {
            throw ApplicationError(
                CliErrorCode.PROXY_CONFIGURATION_INVALID,
                "Proxy credentials are not supported for template downloads (proxy ${choice.host}:${choice.port}).",
                details = linkedMapOf("url" to url),
            )
        }
    }
}

@InternalEngineApi
public actual fun platformFileSystem(): FileSystem = PlatformFileSystem

@InternalEngineApi
public actual fun platformEnvironment(): CliEnvironment = PlatformEnvironment

@InternalEngineApi
public actual fun platformProxyRouting(): ProxyRouting = JvmProxyRouting

@InternalEngineApi
public actual fun platformLoaders(auth: List<AuthenticationValue>, proxy: ProxyChoice?): List<DocumentLoader> {
    val loaders = defaultLoaders(auth)
    if (proxy == null) return loaders
    val credentials = proxy.userInfo?.split(':', limit = 2)
    val httpProxy = HttpProxy(
        proxy.host, proxy.port,
        credentials?.getOrNull(0)?.let { URLDecoder.decode(it, "UTF-8") },
        credentials?.getOrNull(1)?.let { URLDecoder.decode(it, "UTF-8") },
    )
    return loaders.map { if (it is HttpLoader) it.withProxy(httpProxy) else it }
}

@InternalEngineApi
public actual fun classifyFetchError(error: Throwable): CliErrorCode {
    val chain = generateSequence(error) { it.cause }.take(16).toList()
    return when {
        chain.any { it is SocketTimeoutException || it is HttpTimeoutException } -> CliErrorCode.NETWORK_TIMEOUT
        chain.any { it is ConnectException || it is UnknownHostException || it is NoRouteToHostException } ->
            CliErrorCode.CONNECTION_FAILED
        else -> CliErrorCode.URL_FETCH_FAILED
    }
}
