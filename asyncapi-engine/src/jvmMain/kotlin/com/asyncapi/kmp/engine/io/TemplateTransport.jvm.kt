package com.asyncapi.kmp.engine.io

import com.asyncapi.kmp.engine.InternalEngineApi
import com.asyncapi.kmp.engine.errors.ApplicationError
import com.asyncapi.kmp.engine.errors.CliSignal
import com.asyncapi.kmp.engine.input.ProxyChoice
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.ProxySelector
import java.net.SocketAddress
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse.BodyHandlers
import java.time.Duration

/**
 * JVM template download. Redirects are not followed (the CLI follows them, so each hop gets its own auth and proxy).
 * An explicit [ProxySelector] is used: the CLI proxy when [proxy] is set, otherwise the process default
 * (`-Dhttps.proxyHost`, `java.net.useSystemProxies`). `platformTemplateHttp()` is not used (OQ28).
 */
@InternalEngineApi
public actual fun platformTemplateTransport(): TemplateTransport = TemplateTransport { url, headers, proxy ->
    try {
        val client = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NEVER)
            .connectTimeout(Duration.ofSeconds(30))
            .proxy(selector(proxy))
            .build()
        val request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(120)).GET()
        headers.forEach { (key, value) -> request.header(key, value) }
        val response = client.send(request.build(), BodyHandlers.ofByteArray())
        TransportResponse(response.statusCode(), response.body(), response.headers().firstValue("location").orElse(null))
    } catch (e: CliSignal) {
        throw e
    } catch (e: Throwable) {
        throw downloadFailed(url, e)
    }
}

private fun selector(proxy: ProxyChoice?): ProxySelector = if (proxy == null) {
    ProxySelector.getDefault() ?: ProxySelector.of(null)
} else {
    object : ProxySelector() {
        override fun select(uri: URI): List<Proxy> =
            listOf(Proxy(Proxy.Type.HTTP, InetSocketAddress.createUnresolved(proxy.host, proxy.port)))

        override fun connectFailed(uri: URI?, sa: SocketAddress?, ioe: java.io.IOException?) {}
    }
}

private fun downloadFailed(url: String, error: Throwable): CliSignal = CliSignal(
    ApplicationError(
        classifyFetchError(error),
        "Failed to download $url.",
        details = linkedMapOf("url" to url),
        displayName = "error loading template set",
        cause = error,
    ),
)
