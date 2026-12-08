package com.asyncapi.kmp.tools.optimizer.internal

/**
 * One JSON-pointer segment. Keys keep `.` and `/`; array indexes are [Index].
 *
 * // QUIRK Q400 (fixed): upstream lodash paths split on `.`, so a key such as
 * `user/deleteAccount.subscribe` becomes nested `user/deleteAccount` + `subscribe`.
 */
internal sealed class PathSeg {
    internal data class Key(val name: String) : PathSeg()
    internal data class Index(val index: Int) : PathSeg()
}

internal fun toLodashPath(segments: List<PathSeg>): String =
    segments.joinToString(".") { seg ->
        when (seg) {
            is PathSeg.Key -> if (NUMERIC.matches(seg.name)) "[${seg.name}]" else seg.name
            is PathSeg.Index -> "[${seg.index}]"
        }
    }

internal fun toJsonPointerRef(segments: List<PathSeg>): String =
    "#" + segments.joinToString("") { seg ->
        when (seg) {
            is PathSeg.Key -> "/" + escapePointerToken(seg.name)
            is PathSeg.Index -> "/${seg.index}"
        }
    }

internal fun pointerToSegments(pointer: String): List<PathSeg> {
    val body = pointer.removePrefix("#")
    if (body.isEmpty() || body == "/") return emptyList()
    require(body.startsWith("/")) { "JSON pointer must start with /: $pointer" }
    return body.substring(1).split('/').map { token ->
        val name = unescapePointerToken(token)
        if (NUMERIC.matches(name)) PathSeg.Index(name.toInt()) else PathSeg.Key(name)
    }
}

internal fun child(parent: List<PathSeg>, key: String): List<PathSeg> =
    parent + if (NUMERIC.matches(key)) PathSeg.Index(key.toInt()) else PathSeg.Key(key)

internal fun child(parent: List<PathSeg>, index: Int): List<PathSeg> =
    parent + PathSeg.Index(index)

internal fun escapePointerToken(value: String): String =
    value.replace("~", "~0").replace("/", "~1")

internal fun unescapePointerToken(value: String): String =
    value.replace("~1", "/").replace("~0", "~")

private val NUMERIC = Regex("""^\d+$""")
