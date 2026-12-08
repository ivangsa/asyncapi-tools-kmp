package com.asyncapi.kmp.parser.bundle

import com.asyncapi.kmp.parser.IdentitySet
import com.asyncapi.kmp.parser.JsonGraphCopier
import com.asyncapi.kmp.parser.asMutableStringMap
import com.asyncapi.kmp.parser.asStringMap

/**
 * Upstream: packages/bundler/src/util.ts (`isExternalReference`, `orderPropsAccToAsyncAPISpec`,
 * `getSpecVersion`) and lodash `merge`.
 */

internal fun isExternalReference(ref: String): Boolean = !ref.startsWith("#")

internal fun specMajorVersion(root: Any?): Int {
    val raw = root.asStringMap()?.get("asyncapi") as? String ?: return -1
    val major = raw.substringBefore('.').toIntOrNull()
    return major ?: -1
}

internal fun splitRef(ref: String): Pair<String, String> {
    val hash = ref.indexOf('#')
    return if (hash < 0) ref to "" else ref.substring(0, hash) to ref.substring(hash)
}

internal fun hasUriScheme(value: String): Boolean {
    val scheme = value.indexOf("://")
    if (scheme <= 0) return false
    return value.substring(0, scheme).all { it.isLetterOrDigit() || it == '+' || it == '.' || it == '-' }
}

internal fun isAbsolutePath(path: String): Boolean {
    if (path.startsWith("/")) return true
    return path.length >= 2 && path[0].isLetter() && path[1] == ':'
}

internal fun toFileUri(path: String): String {
    if (hasUriScheme(path)) return path
    val normalized = path.replace('\\', '/')
    return if (normalized.startsWith("/")) "file://$normalized" else "file:///$normalized"
}

internal fun resolveBundlePath(path: String, baseDir: String?): String {
    if (hasUriScheme(path)) return normalizeUri(path)
    if (baseDir != null && !isAbsolutePath(path)) {
        val base = if (hasUriScheme(baseDir)) baseDir.trimEnd('/') else toFileUri(baseDir).trimEnd('/')
        val rel = path.replace('\\', '/').trimStart('/')
        return normalizeUri("$base/$rel")
    }
    return toFileUri(path)
}

internal fun resolveUri(baseUri: String, relative: String): String {
    if (relative.isEmpty()) return baseUri
    if (hasUriScheme(relative)) return normalizeUri(relative)
    val slash = baseUri.lastIndexOf('/')
    val dir = if (slash >= 0) baseUri.substring(0, slash + 1) else ""
    return normalizeUri(dir + relative)
}

internal fun normalizeUri(uri: String): String {
    val idx = uri.indexOf("://")
    val prefix = if (idx >= 0) uri.substring(0, idx + 3) else ""
    var path = if (idx >= 0) uri.substring(idx + 3) else uri
    val absolute = path.startsWith("/")
    if (absolute) path = path.substring(1)
    val segments = mutableListOf<String>()
    for (seg in path.split('/')) {
        when (seg) {
            "", "." -> {}
            ".." -> if (segments.isNotEmpty()) segments.removeAt(segments.lastIndex)
            else -> segments += seg
        }
    }
    val body = segments.joinToString("/")
    return prefix + if (absolute) "/$body" else body
}

private val SPEC_ROOT_ORDER = listOf(
    "asyncapi",
    "id",
    "info",
    "tags",
    "externalDocs",
    "defaultContentType",
    "servers",
    "channels",
    "operations",
    "components",
)

/**
 * Reorders AsyncAPI root keys into the familiar spec order, inserting unknown keys
 * (typically `x-*`) at their original index. Upstream drops falsy root values.
 */
internal fun orderPropsAccToAsyncAPISpec(input: Map<String, Any?>): Map<String, Any?> {
    val order = SPEC_ROOT_ORDER.toMutableList()
    var i = 0
    for (key in input.keys) {
        if (key !in order) {
            order.add(i, key)
        }
        i++
    }
    val output = linkedMapOf<String, Any?>()
    for (prop in order) {
        if (!input.containsKey(prop)) continue
        val value = input[prop]
        if (isJsTruthy(value)) output[prop] = value
    }
    return output
}

internal fun isJsTruthy(value: Any?): Boolean = when (value) {
    null -> false
    false -> false
    "" -> false
    is Byte -> value != 0.toByte()
    is Short -> value != 0.toShort()
    is Int -> value != 0
    is Long -> value != 0L
    is Float -> value != 0.0f && !value.isNaN()
    is Double -> value != 0.0 && !value.isNaN()
    else -> true
}

/** Lodash `merge`: deep-merge maps and array indices; later source wins. Identity-safe on cycles. */
internal fun mergeInto(dest: Any?, src: Any?): Any? = mergeInto(dest, src, IdentitySet())

private fun mergeInto(dest: Any?, src: Any?, seen: IdentitySet): Any? {
    if (src == null) return dest
    if (dest === src) return dest
    val destMap = dest.asMutableStringMap()
    val srcMap = src.asStringMap()
    if (destMap != null && srcMap != null) {
        if (!seen.add(destMap)) return destMap
        for ((key, value) in srcMap) {
            if (destMap.containsKey(key)) {
                destMap[key] = mergeInto(destMap[key], value, seen)
            } else {
                destMap[key] = JsonGraphCopier().copy(value)
            }
        }
        return destMap
    }
    val destList = dest as? MutableList<*>
    val srcList = src as? List<*>
    if (destList != null && srcList != null) {
        @Suppress("UNCHECKED_CAST")
        val list = destList as MutableList<Any?>
        if (!seen.add(list)) return list
        for (i in srcList.indices) {
            if (i < list.size) {
                list[i] = mergeInto(list[i], srcList[i], seen)
            } else {
                list.add(JsonGraphCopier().copy(srcList[i]))
            }
        }
        return list
    }
    return JsonGraphCopier().copy(src)
}

private val V3_EXCLUDED = listOf(
    Regex("""#/channels/.*/servers"""),
    Regex("""#/operations/.*/channel"""),
    Regex("""#/operations/.*/messages"""),
    Regex("""#/operations/.*/reply/channel"""),
    Regex("""#/operations/.*/reply/messages"""),
    Regex("""#/components/channels/.*/servers"""),
    Regex("""#/components/operations/.*/channel"""),
    Regex("""#/components/operations/.*/messages"""),
    Regex("""#/components/operations/.*/reply/channel"""),
    Regex("""#/components/operations/.*/reply/messages"""),
)

internal fun isExcludedRefPath(pointer: String, majorVersion: Int): Boolean {
    if (majorVersion != 3) return false
    val path = if (pointer.startsWith("#")) pointer else "#$pointer"
    return V3_EXCLUDED.any { it.containsMatchIn(path) }
}
