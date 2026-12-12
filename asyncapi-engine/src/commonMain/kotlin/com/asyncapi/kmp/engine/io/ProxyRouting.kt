package com.asyncapi.kmp.engine.io

import com.asyncapi.kmp.engine.InternalEngineApi
import com.asyncapi.kmp.engine.input.ProxyChoice
import com.asyncapi.kmp.engine.input.ProxySettings

/**
 * Template downloads (`TemplateTransport`): refuses (throws `ApplicationError` PROXY_ERROR / PROXY_CONFIGURATION_INVALID)
 * a proxy [choice] (= `settings.proxyFor(url)`) the platform transport cannot apply: never fetches directly instead.
 *
 * Not used for JSRP loaders (document and `$ref` fetches): they take the proxy through `HttpLoader.withProxy` /
 * `FetchLoader.withDispatcher` (`platformLoaders`, OQ22).
 */
@InternalEngineApi
public fun interface ProxyRouting {
    fun route(url: String, choice: ProxyChoice, settings: ProxySettings)
}
