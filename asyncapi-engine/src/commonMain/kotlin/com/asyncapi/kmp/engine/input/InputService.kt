package com.asyncapi.kmp.engine.input

import com.asyncapi.kmp.engine.InternalEngineApi
import com.asyncapi.kmp.engine.CliServices
import com.asyncapi.kmp.engine.config.NO_CONTEXTS_SAVED
import com.asyncapi.kmp.engine.errors.ApplicationError
import com.asyncapi.kmp.engine.errors.CliErrorCode
import com.asyncapi.kmp.engine.io.FileFailure
import com.asyncapi.kmp.engine.io.FileSystemException
import com.asyncapi.kmp.engine.io.classifyFetchError
import com.asyncapi.kmp.engine.io.ARCHIVE_JVM_ONLY
import com.asyncapi.kmp.engine.io.absoluteArchiveUri
import com.asyncapi.kmp.parser.AsyncApiParser
import com.asyncapi.kmp.parser.archiveDocumentLoaders
import com.asyncapi.kmp.parser.isArchiveUri
import com.asyncapi.kmp.parser.AsyncApiParserOptions
import io.zenwave360.jsonrefparser.RefParser
import io.zenwave360.jsonrefparser.io.DocumentLoader
import io.zenwave360.jsonrefparser.io.HttpStatusException
import io.zenwave360.jsonrefparser.io.InMemoryLoader
import kotlin.coroutines.cancellation.CancellationException

/**
 * The input-resolution service (D30) shared by every command reading an AsyncAPI document
 * (`generate models`, `format`, `pretty`, `validate`, `bundle`, `optimize`, `diff`, `generate fromTemplate`).
 *
 * [load] resolution order (upstream `load()` + `-`):
 * 0. `-` → stdin; `classpath:` / `jar:` URI → class path resource / archive entry (JVM only);
 * 1. `.`-prefixed path or existing file → file (missing → 30 SPEC_FILE_NOT_FOUND);
 * 2. http(s) URL → fetch with auth + proxy (40/41/42);
 * 3. anything else → context name (no context file → 30 "error locating AsyncAPI document"; unknown → 55);
 * 4. no input → current context (none set → 56; unknown → 55; no context file → step 5);
 * 5. no input and step 4 failed → `asyncapi.json`, `asyncapi.yml`, `asyncapi.yaml` in cwd, else step 4's error.
 *
 * QUIRK Q302 (fixed): upstream also falls back to step 5 when an *explicit* input fails (missing file, unknown
 * context, failed download), silently using another document. Here step 5 applies only without input.
 *
 * Upstream: src/domains/models/SpecificationFile.ts (`load`, `nameType`, `isURL`, `fileExists`, `detectSpecFile`,
 * `Specification.fromFile`/`fromURL`)
 */
@InternalEngineApi
public class InputService(private val services: CliServices) {
    private val env get() = services.env
    private val fs get() = services.fs

    /** Resolves and reads [input] (null = not given). Failures are `ApplicationError`s with upstream codes. */
    suspend fun load(input: String?, proxy: ProxySettings = ProxySettings.NONE): Specification {
        if (input == STDIN) return readStdin()
        if (input.isNullOrEmpty()) return loadDefault()
        if (isArchiveUri(input)) return readArchive(absoluteArchiveUri(input, env.cwd))
        return when {
            input.startsWith(".") || isFile(input) -> {
                if (!isFile(input)) throw fileNotFound(input)
                readFile(input)
            }
            RemoteLoader.isHttpUrl(input) -> fetch(input, proxy)
            else -> readFile(contextPath(input))
        }
    }

    /**
     * The JSRP loader chain for [spec]: the document itself, then the run's http(s) loader (auth + proxy, D30),
     * then the platform file loaders. Remote `$ref`s are on by default (D30).
     */
    fun loaders(spec: Specification, proxy: ProxySettings = ProxySettings.NONE): List<DocumentLoader> =
        listOf(InMemoryLoader(spec.baseUri, spec.text)) + documentLoaders(proxy)

    /**
     * Auth + proxy HTTP loader plus platform file loaders (no in-memory document). Used when the parser
     * loads paths itself (`bundle --baseDir`).
     */
    fun documentLoaders(proxy: ProxySettings = ProxySettings.NONE): List<DocumentLoader> = networkLoaders(proxy)

    /** An [AsyncApiParser] over [spec] whose every fetch uses the run's auth + proxy. */
    fun parser(
        spec: Specification,
        proxy: ProxySettings = ProxySettings.NONE,
        options: AsyncApiParserOptions = AsyncApiParserOptions(),
    ): AsyncApiParser = AsyncApiParser.fromText(spec.text, spec.baseUri, options).withLoaders(loaders(spec, proxy))

    /** An [AsyncApiParser] that loads [uri] itself (file / URL / `--baseDir` relative path). */
    fun parserForUri(
        uri: String,
        proxy: ProxySettings = ProxySettings.NONE,
        options: AsyncApiParserOptions = AsyncApiParserOptions(),
    ): AsyncApiParser = AsyncApiParser(uri, options).withLoaders(documentLoaders(proxy))

    private fun networkLoaders(proxy: ProxySettings): List<DocumentLoader> =
        listOf(RemoteLoader(services.loaderFactory, { services.auth.authenticationValues() }, proxy)) +
            services.loaderFactory.create(emptyList(), null).filterNot { it.canLoad("https://example.com/") }

    /** Upstream `fileExists` (lstat + isFile), relative to cwd; invalid paths (e.g. URLs on Windows) are not files. */
    private fun isFile(path: String): Boolean =
        try {
            fs.isFile(fs.resolve(env.cwd, path))
        } catch (_: FileSystemException) {
            false
        }

    private fun loadDefault(): Specification {
        val failure = try {
            return readFile(services.contexts.contextPath())
        } catch (e: ApplicationError) {
            e
        }
        AUTO_DETECTED.firstOrNull { isFile(it) }?.let { return readFile(it) }
        throw if (failure.code == CliErrorCode.CONTEXT_FILE_NOT_FOUND) noInput(failure) else failure
    }

    private fun contextPath(name: String): String =
        try {
            services.contexts.contextPath(name)
        } catch (e: ApplicationError) {
            throw if (e.code == CliErrorCode.CONTEXT_FILE_NOT_FOUND) noInput(e) else e
        }

    private fun readFile(path: String): Specification {
        val absolute: String
        val text = try {
            absolute = fs.resolve(env.cwd, path)
            fs.readText(absolute)
        } catch (e: FileSystemException) {
            throw fileReadError(path, e)
        }
        return Specification(text, SpecSource.File(path, absolute), RefParser.normalizeUri(absolute))
    }

    /** `classpath:` / `jar:` input: relative `$ref`s resolve against the URI (OQ17). */
    private suspend fun readArchive(uri: String): Specification {
        val loader = archiveDocumentLoaders().firstOrNull { it.canLoad(uri) }
            ?: throw ApplicationError(CliErrorCode.SPEC_FILE_NOT_FOUND, "$uri: $ARCHIVE_JVM_ONLY.", displayName = FILE_ERROR)
        val text = try {
            loader.load(uri)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            val notFound = e::class.simpleName == "FileNotFoundException"
            throw ApplicationError(
                if (notFound) CliErrorCode.SPEC_FILE_NOT_FOUND else CliErrorCode.FILE_READ_FAILED,
                "$uri could not be read: ${e.message}",
                details = linkedMapOf("path" to uri), displayName = FILE_ERROR, cause = e,
            )
        }
        return Specification(text, SpecSource.Url(uri), uri)
    }

    private fun readStdin(): Specification {
        val text = try {
            env.readStdin()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw ApplicationError(
                CliErrorCode.FILE_READ_FAILED, "stdin could not be read: ${e.message}",
                displayName = FILE_ERROR, cause = e,
            )
        }
        return Specification(text, SpecSource.Stdin, RefParser.normalizeUri(fs.resolve(env.cwd, STDIN)))
    }

    private suspend fun fetch(url: String, proxy: ProxySettings): Specification {
        val text = try {
            networkLoaders(proxy).first { it.canLoad(url) }.load(url)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            e.httpStatusCause()?.let { status ->
                throw ApplicationError(
                    CliErrorCode.HTTP_RESPONSE_ERROR, "Failed to download $url.",
                    details = linkedMapOf("url" to url, "status" to status.status, "statusText" to status.statusText),
                    displayName = URL_ERROR, cause = e,
                )
            }
            throw e.applicationErrorCause() ?: ApplicationError(
                classifyFetchError(e), "Failed to download $url.",
                details = linkedMapOf("url" to url), displayName = URL_ERROR, cause = e,
            )
        }
        return Specification(text, SpecSource.Url(url), url)
    }

    /** JSRP [HttpStatusException] in the cause chain: upstream `HTTP_RESPONSE_ERROR` (43, OQ22). */
    private fun Throwable.httpStatusCause(): HttpStatusException? =
        generateSequence(this) { it.cause.takeIf { c -> c !== it } }.take(16).filterIsInstance<HttpStatusException>().firstOrNull()

    private fun fileNotFound(path: String, cause: Throwable? = null) =
        ApplicationError(CliErrorCode.SPEC_FILE_NOT_FOUND, "$path file does not exist.", displayName = FILE_ERROR, cause = cause)

    private fun noInput(cause: Throwable) =
        ApplicationError(CliErrorCode.SPEC_FILE_NOT_FOUND, NO_CONTEXTS_SAVED, displayName = "error locating AsyncAPI document", cause = cause)

    /** Upstream `fileReadError`. */
    private fun fileReadError(path: String, e: FileSystemException): ApplicationError = when (e.failure) {
        FileFailure.NOT_FOUND -> fileNotFound(path, e)
        FileFailure.PERMISSION_DENIED -> ApplicationError(
            CliErrorCode.FILE_PERMISSION_DENIED, "$path file could not be read: permission denied.",
            details = linkedMapOf("path" to path, "systemCode" to "EACCES"), displayName = FILE_ERROR, cause = e,
        )
        FileFailure.IS_DIRECTORY -> ApplicationError(
            CliErrorCode.FILE_READ_FAILED, "$path is a directory, not a file.",
            details = linkedMapOf("path" to path, "systemCode" to "EISDIR"), displayName = FILE_ERROR, cause = e,
        )
        FileFailure.OTHER -> ApplicationError(
            CliErrorCode.FILE_READ_FAILED, "$path file could not be read: ${e.message}",
            details = linkedMapOf("path" to path, "systemCode" to null), displayName = FILE_ERROR, cause = e,
        )
    }

    companion object {
        const val STDIN = "-"
        val AUTO_DETECTED = listOf("asyncapi.json", "asyncapi.yml", "asyncapi.yaml")
        private const val FILE_ERROR = "error loading AsyncAPI document from file"
        private const val URL_ERROR = "error loading AsyncAPI document from url"
    }
}

/**
 * The first [ApplicationError] in this cause chain: proxy refusals and auth-config errors raised inside a loader,
 * possibly wrapped by JSRP (`MissingRefException`) when they happen on a remote `$ref`.
 */
@InternalEngineApi
public fun Throwable.applicationErrorCause(): ApplicationError? =
    generateSequence(this) { it.cause }.take(16).filterIsInstance<ApplicationError>().firstOrNull()
