package com.asyncapi.kmp.engine.input

import com.asyncapi.kmp.engine.InternalEngineApi
import io.zenwave360.jsonrefparser.io.DocumentLoader
import io.zenwave360.jsonrefparser.model.AuthenticationValue

/**
 * Builds the JSRP loader chain for the given auth values and, for http(s) loaders, the [proxy] of the fetch (null = direct).
 * Default: platform `defaultLoaders(auth)` with proxied HTTP loader (JSRP `withProxy` / `withDispatcher`, OQ22); tests: fakes.
 * May throw `ApplicationError` (PROXY_ERROR) when the platform cannot route the proxy: never fetches directly instead.
 */
@InternalEngineApi
public fun interface LoaderFactory {
    fun create(auth: List<AuthenticationValue>, proxy: ProxyChoice?): List<DocumentLoader>
}

/**
 * The http(s) loader of one run (D30): every fetch, main document and remote `$ref`s, goes through it.
 * Auth values are read from the auth store on the first fetch only (a broken `config.json` does not break
 * local-only runs, like upstream); the proxy for each URL comes from [proxy]; one loader chain per distinct proxy.
 */
@InternalEngineApi
public class RemoteLoader(
    private val factory: LoaderFactory,
    private val auth: () -> List<AuthenticationValue>,
    private val proxy: ProxySettings,
) : DocumentLoader {
    private val authValues: List<AuthenticationValue> by lazy { auth() }
    private val chains = HashMap<String?, List<DocumentLoader>>()

    override fun canLoad(uri: String): Boolean = isHttpUrl(uri)

    override suspend fun load(uri: String): String {
        val choice = proxy.proxyFor(uri)
        val loader = chains.getOrPut(choice?.url) { factory.create(authValues, choice) }.firstOrNull { it.canLoad(uri) }
            ?: throw IllegalStateException("No HTTP loader available for $uri")
        return loader.load(uri)
    }

    companion object {
        fun isHttpUrl(uri: String): Boolean = HttpUrl.parse(uri) != null
    }
}
