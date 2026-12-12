package com.asyncapi.kmp.generator.loader

import com.asyncapi.kmp.generator.TemplateSetManifest
import com.asyncapi.kmp.parser.AsyncApiDiagnostic
import com.asyncapi.kmp.parser.AsyncApiDiagnosticSeverity
import kotlin.coroutines.cancellation.CancellationException
import kotlin.jvm.JvmOverloads

/**
 * Loads **Template sets** (D36) from a source string:
 *
 * | spec | origin |
 * |---|---|
 * | registered built-in name (`markdown`, `html`: G.010/G.011) | [TemplateSetOrigin.BUILT_IN] |
 * | local directory | [TemplateSetOrigin.DIRECTORY] |
 * | local `*.zip` | [TemplateSetOrigin.ZIP] |
 * | `https://...` zip | [TemplateSetOrigin.HTTPS] |
 * | `git+https://host/org/repo.git#ref[:subdir]` | [TemplateSetOrigin.GIT]: archive download for github.com, gitlab.com, bitbucket.org; other hosts or a failed download: `git clone --depth 1` through [GitClient] |
 * | spec accepted by one of [locations] (e.g. the CLI's JVM `classpath:` / `jar:` sets) | [TemplateSetOrigin.LOCATION] (trusted) |
 *
 * Remote sets (https, git) are cached in `<home>/.asyncapi/templates/<sha256 of spec>` (extracted files + `.complete`
 * marker, written only after a valid load). Entries never expire: [LoadOptions.noCache] skips the cached entry, downloads
 * again and replaces it (explicit refresh of floating refs such as `HEAD` or a branch, OQ28). Helper scripts of
 * remote sets are untrusted unless [LoadOptions.trustTemplateScripts] (D38); local and built-in ones are trusted.
 * Files, partials, helpers and diagnostics are in deterministic (sorted) order. Problems are diagnostics, never exceptions.
 *
 * Upstream: none (D36; ZenWave `TemplateSetLoader` idea).
 */
public class TemplateSetLoader @JvmOverloads constructor(
    private val fs: TemplateFileSystem = platformTemplateFileSystem(),
    private val http: TemplateHttp = platformTemplateHttp(),
    private val git: GitClient? = platformGitClient(),
    private val builtIns: BuiltInTemplateSets = BuiltInTemplateSets.DEFAULT,
    /** Cache directory; default `<home>/.asyncapi/templates`. */
    public val cacheRoot: String = fs.home.trimEnd('/', '\\') + "/.asyncapi/templates",
    /** Extra location kinds ([TemplateSetLocation]), tried after built-in names and before URLs and paths. */
    private val locations: List<TemplateSetLocation> = emptyList(),
) {
    /** Cache directory of a remote [spec] (`<cacheRoot>/<sha256(spec)>`). */
    public fun cacheDirectory(spec: String): String = "$cacheRoot/${Sha256.hex(spec)}"

    public suspend fun load(spec: String, options: LoadOptions = LoadOptions()): LoadResult {
        val diagnostics = mutableListOf<AsyncApiDiagnostic>()
        val set = try {
            loadSet(spec, options, diagnostics)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            diagnostics += loadError(FAILED, "cannot load template set '$spec': ${e.message ?: e}")
            null
        }
        return LoadResult(set.takeIf { diagnostics.none { it.severity == AsyncApiDiagnosticSeverity.ERROR } }, diagnostics)
    }

    private suspend fun loadSet(spec: String, options: LoadOptions, diagnostics: MutableList<AsyncApiDiagnostic>): TemplateSet? {
        if (spec.isBlank()) {
            diagnostics += loadError(NOT_FOUND, "template set not specified")
            return null
        }
        builtIns.files(spec)?.let { return build(spec, TemplateSetOrigin.BUILT_IN, it, trusted = true, fromCache = false, diagnostics) }
        locations.firstOrNull { it.accepts(spec) }?.let { location ->
            val files = location.files(spec)
            if (files == null) {
                diagnostics += loadError(NOT_FOUND, "template set '$spec' not found")
                return null
            }
            return build(spec, TemplateSetOrigin.LOCATION, normalizeRoot(files, null, stripTop = true), true, false, diagnostics)
        }
        return when {
            spec.startsWith("git+") -> loadRemote(spec, TemplateSetOrigin.GIT, options, diagnostics)
            spec.startsWith("https://") -> loadRemote(spec, TemplateSetOrigin.HTTPS, options, diagnostics)
            spec.startsWith("http://") -> {
                diagnostics += loadError(INSECURE_URL, "template set '$spec': only https:// URLs are supported")
                null
            }
            fs.isDirectory(spec) -> build(spec, TemplateSetOrigin.DIRECTORY, readDirectory(spec), true, false, diagnostics)
            fs.exists(spec) && spec.lowercase().endsWith(".zip") -> {
                val files = unzip(spec, fs.readBytes(spec), diagnostics) ?: return null
                build(spec, TemplateSetOrigin.ZIP, normalizeRoot(files, null, stripTop = true), true, false, diagnostics)
            }
            else -> {
                val hint = if (spec in BuiltInTemplateSets.RESERVED) " (built-in set '$spec' is not registered)" else ""
                diagnostics += loadError(NOT_FOUND, "template set '$spec' not found: not a built-in set, directory or .zip file$hint")
                null
            }
        }
    }

    private fun readDirectory(dir: String): Map<String, ByteArray> {
        val files = LinkedHashMap<String, ByteArray>()
        for (rel in fs.listFiles(dir).sorted()) {
            if (rel == ".git" || rel.startsWith(".git/")) continue
            files[rel] = fs.readBytes(dir.trimEnd('/', '\\') + "/" + rel)
        }
        return files
    }

    private fun unzip(spec: String, bytes: ByteArray, diagnostics: MutableList<AsyncApiDiagnostic>): Map<String, ByteArray>? =
        try {
            val files = LinkedHashMap<String, ByteArray>()
            for (e in ZipArchive.read(bytes)) files[e.path] = e.bytes
            files
        } catch (e: ZipFormatException) {
            diagnostics += loadError(INVALID_ARCHIVE, "template set '$spec': invalid zip archive: ${e.message}")
            null
        }

    private suspend fun loadRemote(
        spec: String,
        origin: TemplateSetOrigin,
        options: LoadOptions,
        diagnostics: MutableList<AsyncApiDiagnostic>,
    ): TemplateSet? {
        val cacheDir = cacheDirectory(spec)
        val trusted = options.trustTemplateScripts
        if (!options.noCache && fs.exists("$cacheDir/$COMPLETE")) {
            val cached = mutableListOf<AsyncApiDiagnostic>()
            val files = try {
                readDirectory(cacheDir).filterKeys { it != COMPLETE }
            } catch (e: Exception) {
                null
            }
            val set = files?.let { build(spec, origin, it, trusted, true, cached) }
            if (set != null && cached.none { it.severity == AsyncApiDiagnosticSeverity.ERROR }) {
                diagnostics += cached
                return set
            }
            // unreadable or invalid cache entry: refetch
        }
        val files = (if (origin == TemplateSetOrigin.GIT) fetchGit(spec, options, cacheDir, diagnostics) else fetchZip(spec, spec, options, diagnostics))
            ?: return null
        val set = build(spec, origin, files, trusted, false, diagnostics) ?: return null
        if (diagnostics.none { it.severity == AsyncApiDiagnosticSeverity.ERROR }) {
            try {
                fs.deleteRecursively(cacheDir)
                for ((path, bytes) in files) fs.writeBytes("$cacheDir/$path", bytes)
                fs.writeBytes("$cacheDir/$COMPLETE", ByteArray(0))
            } catch (e: Exception) {
                diagnostics += AsyncApiDiagnostic(
                    CACHE_WRITE_FAILED, AsyncApiDiagnosticSeverity.WARNING, "cannot write template cache '$cacheDir': ${e.message ?: e}",
                )
            }
        }
        return set
    }

    /** Downloads [url] and unzips it; the set files (single top-level directory stripped, then [subdir]). */
    private suspend fun fetchZip(
        spec: String,
        url: String,
        options: LoadOptions,
        diagnostics: MutableList<AsyncApiDiagnostic>,
        subdir: String? = null,
    ): Map<String, ByteArray>? {
        val response = try {
            http.get(url, options.headers(url))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            diagnostics += loadError(FETCH_FAILED, "cannot download template set '$url': ${e.message ?: e}")
            return null
        }
        if (response.status !in 200..299) {
            diagnostics += loadError(HTTP_STATUS, "cannot download template set '$url': HTTP ${response.status}")
            return null
        }
        val files = unzip(spec, response.body, diagnostics) ?: return null
        return normalizeRoot(files, subdir, stripTop = true)
    }

    private suspend fun fetchGit(
        spec: String,
        options: LoadOptions,
        cacheDir: String,
        diagnostics: MutableList<AsyncApiDiagnostic>,
    ): Map<String, ByteArray>? {
        val ref = GitSpec.parse(spec)
        if (ref == null) {
            diagnostics += loadError(INVALID_GIT_SPEC, "invalid git template set '$spec': expected git+https://host/org/repo.git[#ref[:subdir]]")
            return null
        }
        val archive = ref.archiveUrl()
        val tried = mutableListOf<AsyncApiDiagnostic>()
        if (archive != null) {
            fetchZip(spec, archive, options, tried, ref.subdir)?.let { return it }
        }
        val client = git
        if (client == null) {
            diagnostics += tried
            diagnostics += loadError(GIT_UNAVAILABLE, "cannot load '$spec': ${if (archive == null) "host '${ref.host}' has no archive download and" else "archive download failed and"} no git client is available")
            return null
        }
        val tmp = "$cacheDir.clone"
        try {
            fs.deleteRecursively(tmp)
            val error = client.clone(ref.httpsUrl, ref.ref, tmp)
            if (error != null) {
                diagnostics += tried
                diagnostics += loadError(GIT_FAILED, "git clone of '${ref.httpsUrl}' failed: $error")
                return null
            }
            return normalizeRoot(readDirectory(tmp), ref.subdir, stripTop = false)
        } finally {
            try {
                fs.deleteRecursively(tmp)
            } catch (_: Exception) {
            }
        }
    }

    private suspend fun build(
        spec: String,
        origin: TemplateSetOrigin,
        files: Map<String, ByteArray>,
        trusted: Boolean,
        fromCache: Boolean,
        diagnostics: MutableList<AsyncApiDiagnostic>,
    ): TemplateSet? {
        val sorted = LinkedHashMap<String, ByteArray>()
        for (k in files.keys.sorted()) sorted[k] = files.getValue(k)
        val manifestBytes = sorted[TemplateSetManifest.FILE_NAME]
        if (manifestBytes == null) {
            diagnostics += loadError(MANIFEST_MISSING, "template set '$spec' has no ${TemplateSetManifest.FILE_NAME}", TemplateSetManifest.FILE_NAME)
            return null
        }
        val result = TemplateSetManifest.parse(text(manifestBytes))
        diagnostics += result.diagnostics
        val manifest = result.manifest ?: return null
        var ok = true
        for ((i, entry) in manifest.templates.withIndex()) {
            // expression paths (`{{binder}}`) are resolved and checked per run (TemplateGenerator)
            if ("{{" !in entry.template && entry.template !in sorted) {
                ok = false
                diagnostics += loadError(
                    FILE_MISSING, "template file '${entry.template}' not found in set '${manifest.name}'", TemplateSetManifest.FILE_NAME,
                ).let { AsyncApiDiagnostic(it.code, it.severity, it.message, "/templates/$i/template", source = it.source) }
            }
        }
        if (!ok) return null
        val partials = LinkedHashMap<String, String>()
        for ((path, bytes) in sorted) {
            if (!path.startsWith("partials/") || path.endsWith("/")) continue
            val name = path.removePrefix("partials/").removeSuffix(".hbs").removeSuffix(".handlebars")
            if (name.isNotEmpty()) partials[name] = text(bytes)
        }
        val scriptTrust = trusted || !origin.remote
        val helpers = sorted.keys.filter { it.startsWith("helpers/") && it.endsWith(".js") && '/' !in it.removePrefix("helpers/") }
            .map { HelperScript(it, text(sorted.getValue(it)), scriptTrust) }
        if (helpers.isNotEmpty() && !scriptTrust) {
            diagnostics += AsyncApiDiagnostic(
                SCRIPTS_UNTRUSTED, AsyncApiDiagnosticSeverity.WARNING,
                "template set '${manifest.name}' is remote: its ${helpers.size} helper script(s) are not trusted (use --trust-template-scripts)",
            )
        }
        return TemplateSet(spec, origin, manifest, sorted, partials.entries.sortedBy { it.key }.associate { it.key to it.value }, helpers, fromCache)
    }

    public companion object {
        /** Diagnostic code: set not found. */
        public const val NOT_FOUND: String = "TEMPLATE_SET_NOT_FOUND"
        /** Diagnostic code: unexpected failure while loading. */
        public const val FAILED: String = "TEMPLATE_SET_LOAD_FAILED"
        /** Diagnostic code: `http://` URL. */
        public const val INSECURE_URL: String = "TEMPLATE_SET_INSECURE_URL"
        /** Diagnostic code: download failed (network error). */
        public const val FETCH_FAILED: String = "TEMPLATE_SET_FETCH_FAILED"
        /** Diagnostic code: download answered with a non-2xx HTTP status. */
        public const val HTTP_STATUS: String = "TEMPLATE_SET_HTTP_STATUS"
        /** Diagnostic code: malformed or unsafe zip. */
        public const val INVALID_ARCHIVE: String = "TEMPLATE_SET_INVALID_ARCHIVE"
        /** Diagnostic code: malformed `git+https://` spec. */
        public const val INVALID_GIT_SPEC: String = "TEMPLATE_SET_INVALID_GIT_SPEC"
        /** Diagnostic code: no archive download and no git client. */
        public const val GIT_UNAVAILABLE: String = "TEMPLATE_SET_GIT_UNAVAILABLE"
        /** Diagnostic code: `git clone` failed. */
        public const val GIT_FAILED: String = "TEMPLATE_SET_GIT_FAILED"
        /** Diagnostic code: no `asyncapi-template.yaml` at the set root. */
        public const val MANIFEST_MISSING: String = "TEMPLATE_SET_MANIFEST_MISSING"
        /** Diagnostic code: a `templates[].template` file is not in the set (pointer `/templates/<i>/template`). */
        public const val FILE_MISSING: String = "TEMPLATE_SET_FILE_MISSING"
        /**
         * Diagnostic code: remote helper scripts not trusted (D38). A warning from the loader; an error from
         * [com.asyncapi.kmp.generator.TemplateGenerator], which does not run such a set.
         */
        public const val SCRIPTS_UNTRUSTED: String = "TEMPLATE_SCRIPTS_UNTRUSTED"
        /** Diagnostic code (warning): cache entry not written. */
        public const val CACHE_WRITE_FAILED: String = "TEMPLATE_CACHE_WRITE_FAILED"

        private const val COMPLETE = ".complete"
    }
}

/**
 * Strips a single top-level directory (GitHub/GitLab archives) when the manifest is not at the root, then keeps only
 * files below [subdir] (relative to it).
 */
internal fun normalizeRoot(files: Map<String, ByteArray>, subdir: String?, stripTop: Boolean): Map<String, ByteArray> {
    var current = files
    if (stripTop && (TemplateSetManifest.FILE_NAME !in current || subdir != null)) {
        val tops = current.keys.map { it.substringBefore('/') }.toSet()
        if (tops.size == 1 && current.keys.all { '/' in it }) {
            val top = tops.single() + "/"
            current = current.entries.associate { it.key.removePrefix(top) to it.value }
        }
    }
    if (subdir != null) {
        val prefix = subdir.trim('/') + "/"
        current = current.entries.filter { it.key.startsWith(prefix) }.associate { it.key.removePrefix(prefix) to it.value }
    }
    return current
}

/** `git+https://host/org/repo.git#ref[:subdir]`. */
internal class GitSpec(val host: String, val path: String, val ref: String?, val subdir: String?) {
    val httpsUrl: String get() = "https://$host/$path.git"

    /** Archive (zip) download URL for hosts that offer one, `null` otherwise. */
    fun archiveUrl(): String? {
        val r = ref ?: "HEAD"
        val repo = path.substringAfterLast('/')
        return when (host) {
            "github.com" -> "https://github.com/$path/archive/$r.zip"
            "gitlab.com" -> "https://gitlab.com/$path/-/archive/$r/$repo-${r.replace('/', '-')}.zip"
            "bitbucket.org" -> "https://bitbucket.org/$path/get/$r.zip"
            else -> null
        }
    }

    companion object {
        private val HOST = Regex("^[A-Za-z0-9][A-Za-z0-9.-]*(:[0-9]{1,5})?$")
        private val SEGMENT = Regex("^[A-Za-z0-9_.~][A-Za-z0-9_.~-]*$")
        private val REF = Regex("^[A-Za-z0-9_.][A-Za-z0-9_./-]*$")

        fun parse(spec: String): GitSpec? {
            val rest = spec.removePrefix("git+").removePrefix("https://")
            if (rest == spec.removePrefix("git+")) return null
            val frag = rest.substringAfter('#', "")
            val location = rest.substringBefore('#')
            val host = location.substringBefore('/')
            val path = location.substringAfter('/', "").trim('/').removeSuffix(".git")
            if (host.isEmpty() || path.isEmpty() || '/' !in path) return null
            val ref = frag.substringBefore(':').ifEmpty { null }
            val subdir = frag.substringAfter(':', "").trim('/').ifEmpty { null }
            if (subdir != null && subdir.split('/').any { it == ".." }) return null
            // Values reach `git clone` arguments and archive URLs: no option-like (`-…`) or exotic values.
            if (!HOST.matches(host) || path.split('/').any { !SEGMENT.matches(it) }) return null
            if (ref != null && (!REF.matches(ref) || ".." in ref)) return null
            return GitSpec(host, path, ref, subdir)
        }
    }
}
