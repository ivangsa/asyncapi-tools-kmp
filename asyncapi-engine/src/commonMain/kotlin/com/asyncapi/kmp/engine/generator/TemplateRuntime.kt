package com.asyncapi.kmp.engine.generator

import com.asyncapi.kmp.engine.InternalEngineApi
import com.asyncapi.kmp.engine.CliServices
import com.asyncapi.kmp.engine.errors.ApplicationError
import com.asyncapi.kmp.engine.errors.CliErrorCode
import com.asyncapi.kmp.engine.errors.CliSignal
import com.asyncapi.kmp.engine.absolute
import com.asyncapi.kmp.engine.io.FileSystemException
import com.asyncapi.kmp.engine.io.absoluteArchiveUri
import com.asyncapi.kmp.engine.io.platformTemplateSetLocations
import com.asyncapi.kmp.parser.isArchiveUri
import com.asyncapi.kmp.generator.loader.LoadResult
import com.asyncapi.kmp.engine.redactUrl
import com.asyncapi.kmp.engine.input.ProxySettings
import com.asyncapi.kmp.generator.HelperLibrary
import com.asyncapi.kmp.generator.html.HtmlTemplateSet
import com.asyncapi.kmp.generator.loader.BuiltInTemplateSets
import com.asyncapi.kmp.generator.loader.HeaderProvider
import com.asyncapi.kmp.generator.loader.HttpResponse
import com.asyncapi.kmp.generator.loader.LoadOptions
import com.asyncapi.kmp.generator.loader.TemplateHttp
import com.asyncapi.kmp.generator.loader.TemplateSetLoader
import com.asyncapi.kmp.generator.loader.platformGitClient
import com.asyncapi.kmp.generator.loader.platformTemplateFileSystem
import com.asyncapi.kmp.parser.AsyncApiDiagnostic
import com.asyncapi.kmp.parser.AsyncApiDiagnosticSeverity

/**
 * CLI side of a template-set load (OQ28): auth headers from [com.asyncapi.kmp.engine.config.AuthStore] (D30) and a
 * [TemplateHttp] that applies [ProxySettings] on every hop, including redirects. Cache lives under the run's home
 * (`<home>/.asyncapi/templates`), so tests do not write the real `~`.
 *
 * [helperLibraries] is the single place where helper libraries reach [com.asyncapi.kmp.generator.TemplateGenerator].
 */
@InternalEngineApi
public class TemplateRuntime(private val services: CliServices) {
    /**
     * Helper libraries registered on every run besides the generator's own `AsyncApiHelpers`: the `html` set's embed
     * helpers. Script helpers (G.012) come per set from its `helpers/` scripts (`.js`), not from here.
     */
    fun helperLibraries(): List<HelperLibrary> = listOf(HtmlTemplateSet.HELPERS)

    fun loader(proxy: ProxySettings, noCache: Boolean, trustScripts: Boolean): Pair<TemplateSetLoader, LoadOptions> {
        val options = LoadOptions(
            noCache = noCache,
            trustTemplateScripts = trustScripts,
            headers = HeaderProvider { url ->
                try {
                    services.auth.forUrl(url)?.requestHeaders(services.env::variable) ?: emptyMap()
                } catch (e: ApplicationError) {
                    throw CliSignal(e)
                }
            },
        )
        val loader = TemplateSetLoader(
            fs = platformTemplateFileSystem(),
            http = templateHttp(proxy),
            git = platformGitClient(),
            builtIns = BUILT_IN_SETS,
            cacheRoot = services.fs.resolve(services.env.home, ".asyncapi/templates"),
            locations = platformTemplateSetLocations(),
        )
        return loader to options
    }

    /**
     * Binary GET used by [TemplateSetLoader]. Redirects (max 10) are followed here so each hop is proxied and
     * authenticated for its own URL (auth of one host is never sent to another). Proxy/auth errors keep their codes;
     * more than 10 redirects or an https → non-https redirect abort with `HTTP_RESPONSE_ERROR` (43); all leave as
     * [CliSignal]. Status and network failures are the loader's diagnostics (a git set then falls back to `git`).
     */
    fun templateHttp(proxy: ProxySettings): TemplateHttp = TemplateHttp { url, headers -> download(proxy, url, headers) }

    private suspend fun download(proxy: ProxySettings, url: String, headers: Map<String, String>): HttpResponse {
        var current = url
        var hopHeaders = headers
        var redirects = 0
        while (true) {
            proxy.proxyFor(current)?.let { choice ->
                try {
                    services.proxyRouting.route(current, choice, proxy)
                } catch (e: ApplicationError) {
                    throw CliSignal(e)
                }
            }
            val response = services.templateTransport.get(current, hopHeaders, proxy.proxyFor(current))
            val location = response.location
            if (response.status in 300..399 && response.status != 304 && !location.isNullOrBlank()) {
                if (++redirects > MAX_REDIRECTS) {
                    throw httpFailure(CliErrorCode.HTTP_RESPONSE_ERROR, "Too many redirects (more than $MAX_REDIRECTS) downloading template set ${redactUrl(url)}.", url)
                }
                val next = resolveRedirect(current, location)
                if (current.startsWith("https://") && !next.startsWith("https://")) {
                    throw httpFailure(CliErrorCode.HTTP_RESPONSE_ERROR, "Refusing redirect from https to non-https: ${redactUrl(next)}.", next)
                }
                current = next
                hopHeaders = try {
                    services.auth.forUrl(current)?.requestHeaders(services.env::variable) ?: emptyMap()
                } catch (e: ApplicationError) {
                    throw CliSignal(e)
                }
                continue
            }
            return HttpResponse(response.status, response.body)
        }
    }

    private fun httpFailure(code: CliErrorCode, message: String, url: String) =
        CliSignal(ApplicationError(code, message, linkedMapOf("url" to redactUrl(url))))

    /**
     * Loads [spec] (built-in name, directory, zip, https, git, `classpath:` / `jar:` on the JVM); a relative local path
     * or `jar:file:` archive resolves against the run's cwd. Failure → [loadError]; the result has a set.
     */
    suspend fun load(spec: String, proxy: ProxySettings, noCache: Boolean, trustScripts: Boolean): LoadResult {
        val (loader, options) = loader(proxy, noCache, trustScripts)
        val loaded = try {
            loader.load(localSpec(spec), options)
        } catch (e: CliSignal) {
            throw e.error
        }
        if (loaded.set == null) throw loadError(loaded.diagnostics)
        return loaded
    }

    /** A local directory or zip is resolved against the run's cwd (the loader uses the process cwd). */
    private fun localSpec(spec: String): String {
        if (spec.startsWith("git+") || spec.startsWith("https://") || spec.startsWith("http://")) return spec
        if (isArchiveUri(spec)) return absoluteArchiveUri(spec, services.env.cwd)
        val absolute = try {
            services.absolute(spec)
        } catch (e: FileSystemException) {
            return spec
        }
        return if (services.fs.isDirectory(absolute) || services.fs.isFile(absolute)) absolute else spec
    }

    /** Load failure → CLI error. Callers unwrap [CliSignal] around [TemplateSetLoader.load]. */
    fun loadError(diagnostics: List<AsyncApiDiagnostic>): ApplicationError {
        val errors = diagnostics.filter { it.severity == AsyncApiDiagnosticSeverity.ERROR }
        val first = errors.firstOrNull()
        val code = when (first?.code) {
            TemplateSetLoader.NOT_FOUND -> CliErrorCode.TEMPLATE_NOT_FOUND
            TemplateSetLoader.HTTP_STATUS -> CliErrorCode.HTTP_RESPONSE_ERROR
            TemplateSetLoader.FETCH_FAILED, TemplateSetLoader.INSECURE_URL -> CliErrorCode.URL_FETCH_FAILED
            else -> CliErrorCode.GENERATION_FAILED
        }
        return ApplicationError(
            code,
            errors.joinToString("\n") { it.message }.ifEmpty { "Cannot load the template set." },
            details = linkedMapOf("diagnostics" to diagnostics.map { it.toPlain() }),
        )
    }
}

@InternalEngineApi
public fun AsyncApiDiagnostic.toPlain(): Map<String, Any?> = linkedMapOf(
    "code" to code,
    "message" to message,
    "severity" to severity.name.lowercase(),
    "pointer" to pointer,
    "source" to source,
)

/** Absolute http(s) location, or a path resolved against [base]. */
@InternalEngineApi
public fun resolveRedirect(base: String, location: String): String {
    val target = location.trim()
    if (target.startsWith("https://") || target.startsWith("http://")) return target
    val root = base.substringBefore('#').substringBefore('?')
    if (target.startsWith("/")) {
        val scheme = root.substringBefore("://", missingDelimiterValue = "")
        val after = if ("://" in root) root.substringAfter("://") else root
        val host = after.substringBefore('/')
        return if (scheme.isEmpty()) target else "$scheme://$host$target"
    }
    val slash = root.lastIndexOf('/')
    val dir = if (slash >= 0) root.substring(0, slash + 1) else "$root/"
    return dir + target
}

private const val MAX_REDIRECTS = 10

/** Built-in sets of the CLI: the generator's own plus `html` (module `asyncapi-generator-html`). */
private val BUILT_IN_SETS: BuiltInTemplateSets = HtmlTemplateSet.register(BuiltInTemplateSets.DEFAULT)
