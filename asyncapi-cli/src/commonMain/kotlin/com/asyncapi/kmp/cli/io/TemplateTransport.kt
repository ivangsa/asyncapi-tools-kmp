package com.asyncapi.kmp.cli.io

import com.asyncapi.kmp.cli.input.ProxyChoice

/** One HTTP response. [location] is the redirect target when [status] is 3xx (redirects are not followed here). */
internal class TransportResponse(val status: Int, val body: ByteArray, val location: String? = null)

/**
 * One binary GET for template-set downloads (D36). Does not follow redirects and does not apply auth.
 * [proxy] is the CLI choice for this URL (`null` = direct). Network failures throw.
 */
internal fun interface TemplateTransport {
    suspend fun get(url: String, headers: Map<String, String>, proxy: ProxyChoice?): TransportResponse
}

internal expect fun platformTemplateTransport(): TemplateTransport
