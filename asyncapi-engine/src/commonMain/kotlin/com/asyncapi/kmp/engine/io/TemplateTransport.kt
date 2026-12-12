package com.asyncapi.kmp.engine.io

import com.asyncapi.kmp.engine.InternalEngineApi
import com.asyncapi.kmp.engine.input.ProxyChoice

/** One HTTP response. [location] is the redirect target when [status] is 3xx (redirects are not followed here). */
@InternalEngineApi
public class TransportResponse(val status: Int, val body: ByteArray, val location: String? = null)

/**
 * One binary GET for template-set downloads (D36). Does not follow redirects and does not apply auth.
 * [proxy] is the CLI choice for this URL (`null` = direct). Network failures throw.
 */
@InternalEngineApi
public fun interface TemplateTransport {
    suspend fun get(url: String, headers: Map<String, String>, proxy: ProxyChoice?): TransportResponse
}

@InternalEngineApi
public expect fun platformTemplateTransport(): TemplateTransport
