package com.asyncapi.kmp.tools.diff

/**
 * Stable codes for errors thrown by [diff]. The library does not exit the process.
 *
 * Upstream: packages/diff/src/errors.ts (`DiffErrorCode`)
 */
public enum class DiffErrorCode(public val id: String) {
    /** The two documents use different AsyncAPI major versions, or a version is not a string. */
    DIFF_VERSION_MISMATCH("DIFF_VERSION_MISMATCH"),

    /** `overrides` was provided and is not a map of pointer → classifier. */
    DIFF_OVERRIDE_INVALID("DIFF_OVERRIDE_INVALID"),
}

/**
 * The two documents are different AsyncAPI major versions.
 *
 * Upstream: packages/diff/src/errors.ts (`DiffVersionMismatchError`)
 */
public class DiffVersionMismatchError : Exception(VERSION_MISMATCH_MESSAGE) {
    public val code: DiffErrorCode = DiffErrorCode.DIFF_VERSION_MISMATCH
}

/**
 * Override data is present but is not a map of classifiers.
 *
 * The Kotlin API takes `Map<String, Classifier>`, so a non-object cannot be passed.
 * Thrown when a pointer is blank.
 *
 * Upstream: packages/diff/src/errors.ts (`DiffOverrideInvalidError`)
 */
public class DiffOverrideInvalidError : Exception(OVERRIDE_INVALID_MESSAGE) {
    public val code: DiffErrorCode = DiffErrorCode.DIFF_OVERRIDE_INVALID
}

internal const val VERSION_MISMATCH_MESSAGE: String = "diff between different AsyncAPI version is not allowed"
internal const val OVERRIDE_INVALID_MESSAGE: String = "Override data must be an object"
