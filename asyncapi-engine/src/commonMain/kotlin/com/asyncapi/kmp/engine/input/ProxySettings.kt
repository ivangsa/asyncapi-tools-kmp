package com.asyncapi.kmp.engine.input

import com.asyncapi.kmp.engine.InternalEngineApi
import com.asyncapi.kmp.engine.errors.ApplicationError
import com.asyncapi.kmp.engine.errors.CliErrorCode
import com.asyncapi.kmp.engine.io.CliEnvironment

/** Where a proxy came from: `--proxyHost/--proxyPort` or `HTTPS_PROXY`/`HTTP_PROXY`. */
@InternalEngineApi
public enum class ProxySource { FLAGS, ENV }

/** The proxy for one URL. [url] = `http://host:port` (may carry `user:pass@`). */
@InternalEngineApi
public class ProxyChoice(val url: String, val host: String, val port: Int, val userInfo: String?, val source: ProxySource)

/**
 * Proxy configuration of one run (D30): `--proxyHost/--proxyPort` (all http(s) URLs) else `HTTPS_PROXY` (https)
 * / `HTTP_PROXY` (http) env; `NO_PROXY` excludes hosts from either. Applies to every fetch: main document and
 * remote `$ref`s (upstream: flags only, main document only, via `<url>+<proxy>` path suffix; QUIRK Q300 (fixed)).
 *
 * Upstream: src/utils/proxy.ts (`buildProxyUrl`)
 */
@InternalEngineApi
public class ProxySettings(
    private val flagProxy: String?,
    private val httpsProxy: String?,
    private val httpProxy: String?,
    noProxy: String?,
) {
    private val noProxy: List<String> =
        noProxy.orEmpty().split(',', ' ').map { it.trim().lowercase() }.filter { it.isNotEmpty() }

    val isEmpty: Boolean get() = flagProxy == null && httpsProxy == null && httpProxy == null

    /** The proxy to use for [url], or null (direct): not http(s), no proxy configured, or `NO_PROXY` match. */
    fun proxyFor(url: String): ProxyChoice? {
        val target = HttpUrl.parse(url) ?: return null
        val (raw, source) = when {
            flagProxy != null -> flagProxy to ProxySource.FLAGS
            target.scheme == "https" && httpsProxy != null -> httpsProxy to ProxySource.ENV
            target.scheme == "http" && httpProxy != null -> httpProxy to ProxySource.ENV
            else -> return null
        }
        if (bypass(target)) return null
        val proxy = HttpUrl.parse(if ("://" in raw) raw else "http://$raw")
            ?: throw ApplicationError(
                CliErrorCode.PROXY_CONFIGURATION_INVALID,
                "Invalid proxy URL: $raw",
                details = linkedMapOf("proxy" to raw),
            )
        return ProxyChoice(raw, proxy.host, proxy.port, proxy.userInfo, source)
    }

    /** `NO_PROXY` (curl/undici semantics): `*`, `host`, `.domain` / `*.domain` (suffix), optional `:port`. */
    private fun bypass(target: HttpUrl): Boolean = noProxy.any { entry ->
        if (entry == "*") return@any true
        val (hostPart, port) = splitHostPort(entry)
        if (port != null && port != target.port) return@any false
        val host = hostPart.removePrefix("*")
        when {
            host.isEmpty() -> false
            host.startsWith(".") -> target.host.endsWith(host) || target.host == host.drop(1)
            else -> target.host == host || target.host.endsWith(".$host")
        }
    }

    private fun splitHostPort(entry: String): Pair<String, Int?> {
        if (entry.startsWith("[")) {
            val end = entry.indexOf(']')
            if (end < 0) return entry to null
            return entry.substring(0, end + 1) to entry.substring(end + 1).removePrefix(":").toIntOrNull()
        }
        val colon = entry.lastIndexOf(':')
        return if (colon > 0 && entry.indexOf(':') == colon) entry.substring(0, colon) to entry.substring(colon + 1).toIntOrNull()
        else entry to null
    }

    companion object {
        val NONE = ProxySettings(null, null, null, null)

        /** Flags + env; [proxyHost]/[proxyPort] both or neither (checked by [ProxyOptions]). */
        fun resolve(proxyHost: String?, proxyPort: String?, env: CliEnvironment): ProxySettings {
            fun variable(name: String) = (env.variable(name) ?: env.variable(name.lowercase()))?.takeIf { it.isNotBlank() }
            return ProxySettings(
                flagProxy = buildProxyUrl(proxyHost, proxyPort),
                httpsProxy = variable("HTTPS_PROXY"),
                httpProxy = variable("HTTP_PROXY"),
                noProxy = variable("NO_PROXY"),
            )
        }

        /** `http://<host>:<port>` when both are given (upstream `buildProxyUrl`). */
        fun buildProxyUrl(proxyHost: String?, proxyPort: String?): String? =
            if (!proxyHost.isNullOrEmpty() && !proxyPort.isNullOrEmpty()) "http://$proxyHost:$proxyPort" else null
    }
}

/** Minimal http(s) URL view: scheme, lower-case host (IPv6 in brackets), effective port, user info. */
@InternalEngineApi
public class HttpUrl(val scheme: String, val host: String, val port: Int, val userInfo: String?) {
    companion object {
        private val URL = Regex("""^(https?)://(?:([^@/?#]*)@)?(\[[^\]]+\]|[^:/?#]+)(?::(\d+))?(?:[/?#].*)?$""", RegexOption.IGNORE_CASE)

        fun parse(url: String): HttpUrl? {
            val m = URL.find(url) ?: return null
            val scheme = m.groupValues[1].lowercase()
            val port = m.groupValues[4].takeIf { it.isNotEmpty() }?.toIntOrNull()
                ?: if (scheme == "https") 443 else 80
            if (port !in 1..65535) return null
            return HttpUrl(scheme, m.groupValues[3].lowercase(), port, m.groupValues[2].takeIf { it.isNotEmpty() })
        }
    }
}
