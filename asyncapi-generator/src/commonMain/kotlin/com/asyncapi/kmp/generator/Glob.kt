package com.asyncapi.kmp.generator

/**
 * `--no-overwrite` glob (minimatch subset) over output-relative `/` paths: `*` and `?` stay inside a segment, a
 * double star spans segments, `[abc]`/`[!a-z]` classes, `{a,b}` alternatives (not nested). Case-sensitive;
 * dot files are matched like any file (no minimatch `dot` rule). A pattern without `/` still matches the whole path,
 * as upstream `minimatch(relativePath, glob)` (no `matchBase`).
 *
 * Upstream: generator `lib/generator.js` `shouldOverwriteFile`.
 */
internal class Glob(val pattern: String) {
    private val regex = Regex("^" + translate(pattern) + "$")

    fun matches(path: String): Boolean = regex.matches(path)

    private companion object {
        fun translate(glob: String): String {
            val out = StringBuilder()
            var i = 0
            var inBraces = false
            while (i < glob.length) {
                val c = glob[i]
                when {
                    c == '*' && glob.startsWith("**", i) -> {
                        val atStart = i == 0 || glob[i - 1] == '/'
                        val slashAfter = i + 2 < glob.length && glob[i + 2] == '/'
                        if (atStart && slashAfter) {
                            out.append("(?:[^/]*/)*")
                            i += 3
                        } else {
                            out.append(".*")
                            i += 2
                        }
                        continue
                    }
                    c == '*' -> out.append("[^/]*")
                    c == '?' -> out.append("[^/]")
                    c == '[' -> {
                        val end = glob.indexOf(']', i + 2)
                        if (end < 0) {
                            out.append("\\[")
                        } else {
                            var body = glob.substring(i + 1, end)
                            val negate = body.startsWith("!") || body.startsWith("^")
                            if (negate) body = body.substring(1)
                            out.append('[').append(if (negate) "^" else "")
                            for (ch in body) out.append(if (ch == '-') "-" else classChar(ch))
                            out.append(']')
                            i = end
                        }
                    }
                    c == '{' && !inBraces && glob.indexOf('}', i) > 0 -> {
                        inBraces = true
                        out.append("(?:")
                    }
                    c == ',' && inBraces -> out.append('|')
                    c == '}' && inBraces -> {
                        inBraces = false
                        out.append(')')
                    }
                    else -> out.append(literal(c))
                }
                i++
            }
            return out.toString()
        }

        fun literal(c: Char): String = if (c.isLetterOrDigit() || c == '/' || c == '_') c.toString() else "\\" + escapeHex(c)

        fun classChar(c: Char): String = if (c.isLetterOrDigit()) c.toString() else "\\" + escapeHex(c)

        // \uXXXX escapes mean the same on java.util.regex and JS RegExp (D15).
        fun escapeHex(c: Char): String = "u" + c.code.toString(16).padStart(4, '0')
    }
}
