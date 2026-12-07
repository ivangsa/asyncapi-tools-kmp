package com.asyncapi.kmp.cli.io

import com.asyncapi.kmp.cli.input.ProxyChoice
import com.asyncapi.kmp.cli.input.ProxySettings

/**
 * Makes the platform HTTP loader use [choice] (= `settings.proxyFor(url)`) for one fetch, or refuses (throws `ApplicationError`
 * PROXY_ERROR / PROXY_CONFIGURATION_INVALID) when the platform cannot route it: never fetches directly instead.
 *
 * json-schema-ref-parser-kmp loaders take no proxy (OQ22): JVM routes through a JVM-wide `ProxySelector`;
 * Node only through its own env proxy support (`NODE_USE_ENV_PROXY=1`, env sources only).
 */
internal fun interface ProxyRouting {
    fun route(url: String, choice: ProxyChoice, settings: ProxySettings)
}
