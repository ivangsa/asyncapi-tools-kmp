package com.asyncapi.kmp.parser.bundle

import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic

/**
 * Options for [com.asyncapi.kmp.parser.AsyncApiParser.bundle].
 *
 * Upstream: packages/bundler/src/spec-types.ts (`Options`)
 */
data class BundleOptions @JvmOverloads constructor(
    /** Extra documents merged after this parser's document. Resolved against [baseDir] when relative. */
    val files: List<String> = emptyList(),
    /** Base document; its properties win on merge. Resolved against [baseDir] when relative. */
    val base: String? = null,
    /** Directory relative to which [files], [base], and a relative parser URI are resolved. */
    val baseDir: String? = null,
    /** Write `x-origin` on inlined `$ref` targets with the historical `$ref` value. */
    val xOrigin: Boolean = false,
) {
    /** Java: a [Builder] pre-filled with this instance's values. */
    fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    class Builder internal constructor(private var built: BundleOptions) {
        fun files(files: List<String>): Builder = apply { built = built.copy(files = files) }
        fun addFile(file: String): Builder = apply { built = built.copy(files = built.files + file) }
        fun base(base: String?): Builder = apply { built = built.copy(base = base) }
        fun baseDir(baseDir: String?): Builder = apply { built = built.copy(baseDir = baseDir) }
        fun xOrigin(xOrigin: Boolean): Builder = apply { built = built.copy(xOrigin = xOrigin) }
        fun build(): BundleOptions = built
    }

    companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        fun builder(): Builder = Builder(BundleOptions())
    }
}

internal object BundlerErrorCode {
    const val INPUT_INVALID = "BUNDLER_INPUT_INVALID"
    const val DOCUMENT_PARSE_FAILED = "BUNDLER_DOCUMENT_PARSE_FAILED"
    const val VERSION_MISMATCH = "BUNDLER_VERSION_MISMATCH"
    const val REFERENCE_RESOLUTION_FAILED = "BUNDLER_REFERENCE_RESOLUTION_FAILED"
    /** Port-only (Q311): `$ref` cycle through several files. */
    const val CIRCULAR_REFERENCE = "BUNDLER_CIRCULAR_REFERENCE"
}
