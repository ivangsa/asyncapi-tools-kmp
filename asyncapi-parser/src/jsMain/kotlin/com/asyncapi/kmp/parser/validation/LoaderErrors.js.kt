package com.asyncapi.kmp.parser.validation

import kotlin.coroutines.cancellation.CancellationException

internal actual suspend fun <T> completing(block: suspend () -> T): T =
    try {
        block()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (failed: Throwable) {
        throw failed
    } catch (error: dynamic) {
        val message = errorMessage(error)
        throw RuntimeException(message)
    }

private fun errorMessage(error: dynamic): String {
    val message = error?.message
    return if (message is String && message.isNotBlank()) message else "failed to load document"
}
