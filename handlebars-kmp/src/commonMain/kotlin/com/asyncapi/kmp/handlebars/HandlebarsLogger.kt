package com.asyncapi.kmp.handlebars

import kotlin.jvm.JvmOverloads

/**
 * Sink for the `log` helper. Called with the raw level and the helper arguments.
 * No filtering: a replacement logger sees every call.
 *
 * Upstream: `Handlebars.logger.log` / `lib/handlebars/logger.js` `log`.
 */
public fun interface HandlebarsLogger {
    public fun log(level: Any?, messages: List<Any?>)
}

/** Where [FilteringHandlebarsLogger] writes after the level check. Default does nothing. */
public fun interface HandlebarsLogSink {
    public fun write(method: String, messages: List<Any?>)
}

/**
 * Level filter matching `lib/handlebars/logger.js`: `debug` `info` `warn` `error`,
 * default threshold `info`. String levels are the method name or a `parseInt` prefix.
 * A method listed in [missingMethods] is written as `log` (the `console[method]` fallback).
 *
 * The default [sink] is a no-op. Nothing is written to stdout.
 */
public class FilteringHandlebarsLogger @JvmOverloads constructor(
    public var level: String = "info",
    public var sink: HandlebarsLogSink = HandlebarsLogSink { _, _ -> },
    public var missingMethods: Set<String> = emptySet(),
) : HandlebarsLogger {
    public override fun log(level: Any?, messages: List<Any?>) {
        val resolved = lookupLevel(level) ?: return
        val threshold = lookupLevel(this.level) ?: return
        if (threshold <= resolved) {
            val asInt = resolved.toInt()
            var method = if (resolved == asInt.toDouble() && asInt in METHOD_MAP.indices) METHOD_MAP[asInt] else "log"
            if (method in missingMethods) method = "log"
            sink.write(method, messages)
        }
    }

    private fun lookupLevel(level: Any?): Double? = when (level) {
        null -> null
        is String -> {
            val named = METHOD_MAP.indexOf(level.lowercase())
            if (named >= 0) {
                named.toDouble()
            } else {
                val parsed = jsParseInt(level)
                if (parsed.isNaN()) null else parsed
            }
        }
        is Number -> {
            val n = level.toDouble()
            if (n.isNaN()) null else n
        }
        is Boolean -> if (level) 1.0 else 0.0
        else -> null
    }

    public companion object {
        public val METHOD_MAP: List<String> = listOf("debug", "info", "warn", "error")
    }
}

/** JS `parseInt(text, 10)`: optional sign, then digits. Stops at the first non-digit. */
private fun jsParseInt(text: String): Double {
    var i = 0
    while (i < text.length && text[i].isWhitespace()) i++
    if (i >= text.length) return Double.NaN
    var sign = 1.0
    if (text[i] == '+' || text[i] == '-') {
        if (text[i] == '-') sign = -1.0
        i++
    }
    if (i >= text.length || text[i] !in '0'..'9') return Double.NaN
    var n = 0.0
    while (i < text.length && text[i] in '0'..'9') {
        n = n * 10 + (text[i] - '0')
        i++
    }
    return sign * n
}
