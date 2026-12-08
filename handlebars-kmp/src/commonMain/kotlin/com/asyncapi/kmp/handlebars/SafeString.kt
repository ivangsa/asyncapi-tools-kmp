package com.asyncapi.kmp.handlebars

/**
 * A string that must be written as-is. Mustache escaping leaves it alone.
 *
 * Upstream: `lib/handlebars/safe-string.js`
 */
public class SafeString(public val string: String) {
    public fun toHTML(): String = string

    override fun toString(): String = string
}
