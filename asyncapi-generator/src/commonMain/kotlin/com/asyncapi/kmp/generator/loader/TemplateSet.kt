package com.asyncapi.kmp.generator.loader

import com.asyncapi.kmp.generator.TemplateSetManifest
import com.asyncapi.kmp.parser.AsyncApiDiagnostic
import com.asyncapi.kmp.parser.AsyncApiDiagnosticSeverity

/** Where a [TemplateSet] came from. Remote origins ([HTTPS], [GIT]) are untrusted for scripts (D38). */
public enum class TemplateSetOrigin(public val remote: Boolean) {
    BUILT_IN(false), DIRECTORY(false), ZIP(false), HTTPS(true), GIT(true),

    /** A [TemplateSetLocation] plugged into the loader; trusted like a local set. */
    LOCATION(false),
}

/**
 * Extension hook of [TemplateSetLoader]: an extra location kind (e.g. JVM `classpath:` / `jar:` sets, asyncapi-cli).
 * Its sets are trusted like local ones (D38).
 */
public interface TemplateSetLocation {
    /** `true` when [spec] belongs to this location kind. */
    public fun accepts(spec: String): Boolean

    /** Every file of the set (`/`-separated path relative to the set root → bytes); `null` = not found. Failures throw. */
    public suspend fun files(spec: String): Map<String, ByteArray>?
}

/**
 * A `.js` script in `helpers/` (D38). [trusted] = local/built-in set, or remote with `--trust-template-scripts`;
 * [com.asyncapi.kmp.generator.TemplateGenerator] refuses to run a set with an untrusted script (G.012).
 */
public class HelperScript(public val path: String, public val source: String, public val trusted: Boolean) {
    override fun toString(): String = "HelperScript($path, trusted=$trusted)"
}

/**
 * A loaded **Template set** (D36): [manifest] + files. Everything is in memory, so rendering needs no I/O.
 *
 * @property spec the source string as given (`markdown`, `./sdk`, `sdk.zip`, `https://...`, `git+https://...`)
 * @property origin kind of source
 * @property manifest parsed `asyncapi-template.yaml`
 * @property filePaths every file of the set (manifest included), sorted, `/`-separated, relative to the set root
 * @property partials `partials/` files: name (path below `partials/` without `.hbs`/`.handlebars`) → text, sorted by name
 * @property helpers `helpers/` scripts (`.js`) sorted by path
 * @property fromCache loaded from `~/.asyncapi/templates/<hash>` instead of the network
 */
public class TemplateSet internal constructor(
    public val spec: String,
    public val origin: TemplateSetOrigin,
    public val manifest: TemplateSetManifest,
    private val contents: Map<String, ByteArray>,
    public val partials: Map<String, String>,
    public val helpers: List<HelperScript>,
    public val fromCache: Boolean,
) {
    public val filePaths: List<String> get() = contents.keys.toList()

    public fun hasFile(path: String): Boolean = path in contents

    /** File bytes (non-`.hbs` files are copied as-is, D36), `null` if absent. */
    public fun readBytes(path: String): ByteArray? = contents[path]?.copyOf()

    /** File as UTF-8 text with LF line ends, `null` if absent. */
    public fun readText(path: String): String? = contents[path]?.let { text(it) }

    override fun toString(): String = "TemplateSet(${manifest.name}, $origin)"
}

/** Options of a load. */
public class LoadOptions @kotlin.jvm.JvmOverloads constructor(
    /** `--no-cache`: skip the cache entry of remote sets, download again and replace it (OQ28). */
    public val noCache: Boolean = false,
    /** `--trust-template-scripts` (D38): trust helper scripts of remote sets. */
    public val trustTemplateScripts: Boolean = false,
    /** Extra HTTP headers per URL (auth, D30), e.g. `Authorization`. */
    public val headers: HeaderProvider = HeaderProvider { emptyMap() },
)

/** Extra HTTP headers for a URL (D30). A `fun interface`, so Java can pass a lambda (D9). */
public fun interface HeaderProvider {
    public fun headersFor(url: String): Map<String, String>

    /** `provider(url)` = [headersFor]. */
    public operator fun invoke(url: String): Map<String, String> = headersFor(url)
}

/** Outcome of a load: [set] is `null` when [diagnostics] has an error. */
public class LoadResult internal constructor(public val set: TemplateSet?, public val diagnostics: List<AsyncApiDiagnostic>) {
    public val isValid: Boolean get() = set != null
}

internal fun text(bytes: ByteArray): String = bytes.decodeToString().removePrefix("\uFEFF").replace("\r\n", "\n")

internal fun loadError(code: String, message: String, source: String? = null) =
    AsyncApiDiagnostic(code, AsyncApiDiagnosticSeverity.ERROR, message, source = source)
