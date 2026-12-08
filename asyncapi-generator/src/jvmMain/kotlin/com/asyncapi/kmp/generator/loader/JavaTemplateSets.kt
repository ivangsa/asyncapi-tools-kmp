package com.asyncapi.kmp.generator.loader

import com.asyncapi.kmp.generator.ManifestResult
import com.asyncapi.kmp.generator.TemplateSetManifest
import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic
import kotlinx.coroutines.runBlocking

/** Blocking Java form of [TemplateHttp] (D9: Java cannot implement `suspend` interfaces). Network failures throw. */
public fun interface BlockingTemplateHttp {
    @Throws(Exception::class)
    public fun get(url: String, headers: Map<String, String>): HttpResponse

    /** Adapter to the suspend [TemplateHttp] the loader takes. */
    public fun toTemplateHttp(): TemplateHttp = TemplateHttp { url, headers -> get(url, headers) }
}

/** Blocking Java form of [GitClient]: returns an error message, `null` on success. */
public fun interface BlockingGitClient {
    @Throws(Exception::class)
    public fun clone(url: String, ref: String?, dir: String): String?

    /** Adapter to the suspend [GitClient] the loader takes. */
    public fun toGitClient(): GitClient = GitClient { url, ref, dir -> clone(url, ref, dir) }
}

/**
 * Blocking Java facade of [TemplateSetLoader] (D9), same pattern as `JavaOptimizer`. Problems are diagnostics in the
 * [LoadResult], never exceptions.
 */
public class JavaTemplateSetLoader @JvmOverloads public constructor(
    private val loader: TemplateSetLoader = TemplateSetLoader(),
) {
    /** Custom collaborators: any may be `null` to keep the platform default (`git`: `null` = platform git client). */
    public constructor(
        fs: TemplateFileSystem?,
        http: BlockingTemplateHttp?,
        git: BlockingGitClient?,
        cacheRoot: String?,
    ) : this(
        run {
            val f = fs ?: platformTemplateFileSystem()
            TemplateSetLoader(
                f,
                http?.toTemplateHttp() ?: platformTemplateHttp(),
                git?.toGitClient() ?: platformGitClient(),
                BuiltInTemplateSets.DEFAULT,
                cacheRoot ?: (f.home.trimEnd('/', '\\') + "/.asyncapi/templates"),
            )
        },
    )

    /** Blocking [TemplateSetLoader.load]. */
    @JvmOverloads
    public fun load(spec: String, options: LoadOptions = LoadOptions()): LoadResult = runBlocking { loader.load(spec, options) }

    /** See [TemplateSetLoader.cacheDirectory]. */
    public fun cacheDirectory(spec: String): String = loader.cacheDirectory(spec)
}

/** Blocking Java facade of [TemplateSetManifest.parse]. */
public object JavaTemplateSetManifest {
    /** Blocking [TemplateSetManifest.parse]. */
    @JvmStatic
    @JvmOverloads
    public fun parse(text: String, source: String = TemplateSetManifest.FILE_NAME): ManifestResult =
        runBlocking { TemplateSetManifest.parse(text, source) }
}
