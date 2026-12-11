package com.asyncapi.kmp.cli.io

import com.asyncapi.kmp.generator.loader.TemplateSetLocation
import com.asyncapi.kmp.parser.isArchiveUri

internal actual fun platformTemplateSetLocations(): List<TemplateSetLocation> = listOf(
    object : TemplateSetLocation {
        override fun accepts(spec: String): Boolean = isArchiveUri(spec)

        override suspend fun files(spec: String): Map<String, ByteArray>? = throw UnsupportedOperationException(ARCHIVE_JVM_ONLY)
    },
)

internal actual fun absoluteArchiveUri(uri: String, cwd: String): String = uri
