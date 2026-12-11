package com.asyncapi.kmp.cli.io

import com.asyncapi.kmp.generator.loader.TemplateSetLocation

/**
 * `classpath:` / `jar:` template sets (JVM: read from the class path or the archive without extracting; other
 * platforms: a location that fails with an "only on the JVM" diagnostic).
 */
internal expect fun platformTemplateSetLocations(): List<TemplateSetLocation>

/** `jar:file:<relative>!/…` made absolute against [cwd]; other URIs unchanged. */
internal expect fun absoluteArchiveUri(uri: String, cwd: String): String

internal const val ARCHIVE_JVM_ONLY = "classpath: and jar: locations are supported on the JVM only"
