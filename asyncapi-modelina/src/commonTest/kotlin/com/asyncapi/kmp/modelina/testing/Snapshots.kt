package com.asyncapi.kmp.modelina.testing

import kotlin.test.assertEquals
import kotlin.test.fail

/**
 * Reader for jest 27 `.snap` files (jest-snapshot `saveSnapshotFile` format):
 * ``exports[`<key>`] = `<data>`;`` with `` ` ``, `\` and `${` backslash-escaped, and data wrapped in
 * extra leading/trailing newlines when multi-line. Values are pretty-format output (see [prettyFormat]).
 * Keys are "<describe blocks> <test name> <n>" exactly as jest writes them.
 */
internal class SnapFile private constructor(val path: String, private val entries: Map<String, String>) {
    val keys: Set<String> get() = entries.keys

    /** pretty-format text of the snapshot entry, or fails listing near keys. */
    operator fun get(key: String): String = entries[key] ?: fail(
        "snapshot '$key' not found in $path. Keys with same prefix:\n" +
            entries.keys.filter { it.startsWith(key.take(20)) }.joinToString("\n"),
    )

    companion object {
        private val cache = mutableMapOf<String, SnapFile>()

        /** @param relPath path relative to the pinned upstream test dir, e.g. `generators/typescript/__snapshots__/TypeScriptGenerator.spec.ts.snap` */
        fun upstream(relPath: String): SnapFile = load("${TestPaths.UPSTREAM_TEST}/$relPath")

        fun load(path: String): SnapFile = cache.getOrPut(path) { SnapFile(path, parse(readTextFileLf(path))) }

        internal fun parse(text: String): Map<String, String> {
            val result = LinkedHashMap<String, String>()
            var i = 0
            val marker = "exports[`"
            while (true) {
                val start = text.indexOf(marker, i)
                if (start < 0) break
                var p = start + marker.length
                val (key, afterKey) = readBacktick(text, p)
                p = afterKey
                val sep = "] = `"
                check(text.startsWith(sep, p)) { "malformed snap entry at $p" }
                p += sep.length
                val (data, afterData) = readBacktick(text, p)
                check(text.startsWith(";", afterData)) { "malformed snap entry end at $afterData" }
                result[key] = removeExtraLineBreaks(data)
                i = afterData + 1
            }
            return result
        }

        /** Reads up to the closing unescaped backtick; returns unescaped content and index after the backtick. */
        private fun readBacktick(text: String, from: Int): Pair<String, Int> {
            val sb = StringBuilder()
            var p = from
            while (p < text.length) {
                val c = text[p]
                when (c) {
                    '\\' -> {
                        sb.append(text[p + 1])
                        p += 2
                    }
                    '`' -> return sb.toString() to p + 1
                    else -> {
                        sb.append(c)
                        p++
                    }
                }
            }
            error("unterminated backtick string starting at $from")
        }

        private fun removeExtraLineBreaks(v: String): String =
            if (v.length > 2 && v.startsWith("\n") && v.endsWith("\n")) v.substring(1, v.length - 1) else v
    }
}

/** jest `expect(value).toMatchSnapshot()` against an upstream `.snap` entry. */
internal fun assertMatchesSnapshot(snap: SnapFile, key: String, value: Any?) {
    assertEquals(snap[key], prettyFormat(value), "snapshot '$key' (${snap.path})")
}
