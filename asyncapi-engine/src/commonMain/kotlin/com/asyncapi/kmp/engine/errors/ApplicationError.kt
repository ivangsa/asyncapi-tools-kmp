package com.asyncapi.kmp.engine.errors

import com.asyncapi.kmp.engine.InternalEngineApi
/**
 * The only error type commands throw (D24). [exitCode] comes from [code].
 *
 * @property details structured data for the `--json` envelope `data` (upstream `details`), plain values.
 * @property displayName prefix of the human-readable stderr line `<displayName>: <message>` (upstream `err.name`).
 *
 * Upstream: src/errors/application-error.ts
 */
@InternalEngineApi
public class ApplicationError(
    val code: CliErrorCode,
    override val message: String,
    val details: Map<String, Any?>? = null,
    val displayName: String = "ApplicationError",
    cause: Throwable? = null,
) : Exception(message, cause) {
    val exitCode: Int get() = code.exitCode
}
