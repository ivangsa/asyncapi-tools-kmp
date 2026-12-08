package com.asyncapi.kmp.handlebars

import com.asyncapi.kmp.handlebars.parser.Node
import com.asyncapi.kmp.handlebars.parser.SourceLocation

/**
 * Render or parse failure. The message gains ` - line:column` when a location is known.
 *
 * Upstream: `lib/handlebars/exception.js`
 */
public class HandlebarsException : RuntimeException {
    public val lineNumber: Int?
    public val column: Int?
    public val endLineNumber: Int?
    public val endColumn: Int?

    public constructor(message: String) : super(message) {
        lineNumber = null
        column = null
        endLineNumber = null
        endColumn = null
    }

    internal constructor(message: String, loc: SourceLocation?) : super(withLoc(message, loc)) {
        val start = loc?.start
        lineNumber = start?.line
        column = start?.column
        endLineNumber = loc?.end?.line
        endColumn = loc?.end?.column
    }

    internal constructor(message: String, node: Node?) : this(message, node?.loc)
}

private fun withLoc(message: String, loc: SourceLocation?): String {
    val start = loc?.start ?: return message
    return message + " - " + start.line + ":" + start.column
}
