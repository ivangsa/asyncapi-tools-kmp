package com.asyncapi.kmp.engine.io

import com.asyncapi.kmp.engine.InternalEngineApi
import com.asyncapi.kmp.engine.errors.ApplicationError
import com.asyncapi.kmp.engine.errors.CliSignal
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.suspendCoroutine
import org.khronos.webgl.ArrayBuffer
import org.khronos.webgl.Int8Array

/**
 * Node template download (`fetch`, redirect `manual`). Proxy is not applied here: the CLI calls [ProxyRouting]
 * first, which refuses a proxy Node cannot honor (OQ22) or lets Node use `NODE_USE_ENV_PROXY` (OQ28).
 */
@InternalEngineApi
public actual fun platformTemplateTransport(): TemplateTransport = TemplateTransport { url, headers, _ ->
    try {
        val init = js("({})")
        val headerBag = js("({})")
        headers.forEach { (key, value) -> headerBag[key] = value }
        init.headers = headerBag
        init.redirect = "manual"
        val response: dynamic = awaitPromise(js("fetch")(url, init))
        val status = (response.status as Number).toInt()
        val location = response.headers.get("location") as? String
        val buffer: dynamic = awaitPromise(response.arrayBuffer())
        val body = Int8Array(buffer.unsafeCast<ArrayBuffer>()).unsafeCast<ByteArray>()
        TransportResponse(status, body, location)
    } catch (e: CliSignal) {
        throw e
    } catch (e: Throwable) {
        throw CliSignal(
            ApplicationError(
                classifyFetchError(e),
                "Failed to download $url.",
                details = linkedMapOf("url" to url),
                displayName = "error loading template set",
                cause = e,
            ),
        )
    }
}

private suspend fun awaitPromise(promise: dynamic): dynamic = suspendCoroutine { continuation ->
    promise.then(
        { value: dynamic -> continuation.resume(value) },
        { error: dynamic ->
            val message = error?.message?.toString() ?: error.toString()
            continuation.resumeWithException(Exception(message))
        },
    )
}
