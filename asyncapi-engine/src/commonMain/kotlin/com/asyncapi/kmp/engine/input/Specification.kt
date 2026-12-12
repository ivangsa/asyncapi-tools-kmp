package com.asyncapi.kmp.engine.input

import com.asyncapi.kmp.engine.InternalEngineApi
/** Where an input document came from. */
@InternalEngineApi
public sealed class SpecSource {
    /** A local file; [path] as given (messages), [absolutePath] resolved against cwd. */
    class File(val path: String, val absolutePath: String) : SpecSource()

    class Url(val url: String) : SpecSource()

    /** `-` (D30); relative `$ref`s resolve against cwd. */
    object Stdin : SpecSource()
}

/**
 * A loaded input document: raw [text] + [source]. [baseUri] = the JSRP root URI relative `$ref`s resolve against
 * (`file:///abs/path`, the URL, or `file:///<cwd>/-` for stdin).
 *
 * Upstream: src/domains/models/SpecificationFile.ts (`Specification`)
 */
@InternalEngineApi
public class Specification(val text: String, val source: SpecSource, val baseUri: String) {
    /** Upstream `getSource()`: file path or URL; null for stdin. */
    val location: String?
        get() = when (source) {
            is SpecSource.File -> source.path
            is SpecSource.Url -> source.url
            SpecSource.Stdin -> null
        }

    /** Upstream `toSourceString()`. */
    fun describe(): String = when (source) {
        is SpecSource.File -> "File ${source.path}"
        is SpecSource.Url -> "URL ${source.url}"
        SpecSource.Stdin -> "stdin"
    }
}
