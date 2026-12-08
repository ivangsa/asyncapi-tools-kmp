package com.asyncapi.kmp.parser.validation

/**
 * Runs [block] and turns a failure that is not a Kotlin [Throwable] (JSRP 0.9.24 `OnMissing.SKIP` on JS:
 * `fetch failed` is not an `Exception`) into a [RuntimeException]. Cancellation is rethrown.
 */
internal expect suspend fun <T> completing(block: suspend () -> T): T
