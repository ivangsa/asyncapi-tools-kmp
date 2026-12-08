package com.asyncapi.kmp.cli.input

import com.asyncapi.kmp.cli.io.ProxyRouting
import io.zenwave360.jsonrefparser.io.DocumentLoader
import io.zenwave360.jsonrefparser.model.AuthenticationValue

/** Builds the JSRP loader chain for the given auth values (default: platform `defaultLoaders(auth)`; tests: fakes). */
internal fun interface LoaderFactory {
    fun create(auth: List<AuthenticationValue>): List<DocumentLoader>
}

/**
 * The http(s) loader of one run (D30): every fetch, main document and remote `$ref`s, goes through it.
 * Auth values are read from the auth store on the first fetch only (a broken `config.json` does not break
 * local-only runs, like upstream); the proxy for each URL is routed by [routing] before the fetch.
 */
internal class RemoteLoader(
    private val factory: LoaderFactory,
    private val auth: () -> List<AuthenticationValue>,
    private val proxy: ProxySettings,
    private val routing: ProxyRouting,
) : DocumentLoader {
    private val delegates: List<DocumentLoader> by lazy { factory.create(auth()) }

    override fun canLoad(uri: String): Boolean = isHttpUrl(uri)

    override suspend fun load(uri: String): String {
        proxy.proxyFor(uri)?.let { routing.route(uri, it, proxy) }
        val loader = delegates.firstOrNull { it.canLoad(uri) }
            ?: throw IllegalStateException("No HTTP loader available for $uri")
        return loader.load(uri)
    }

    companion object {
        fun isHttpUrl(uri: String): Boolean = HttpUrl.parse(uri) != null
    }
}
