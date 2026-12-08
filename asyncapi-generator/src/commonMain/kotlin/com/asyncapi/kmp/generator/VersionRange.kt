package com.asyncapi.kmp.generator

/**
 * npm-semver subset for the manifest `asyncapi` range (OQ27): alternatives joined by `||`, each a space-separated AND
 * of comparators `>=`, `>`, `<=`, `<`, `=` or bare, `^`, `~`, with `x`/`X`/`*` wildcards and missing parts
 * (`3`, `3.x`, `3.0.*`). Prerelease/build suffixes are ignored. Hyphen ranges are not supported.
 *
 * Upstream: zenwave-sdk `templating.sets.VersionRange` (comparators), npm `semver` (`^`, `~`, x-ranges, `||`)
 */
internal class VersionRange private constructor(private val alternatives: List<List<Comparator>>) {
    fun matches(version: Version): Boolean = alternatives.any { all -> all.all { it.matches(version) } }

    internal class Version(val major: Int, val minor: Int, val patch: Int) : Comparable<Version> {
        override fun compareTo(other: Version): Int =
            compareValuesBy(this, other, { it.major }, { it.minor }, { it.patch })

        companion object {
            /** `x.y.z` (`-pre`/`+build` ignored); `null` when malformed. */
            fun parse(text: String): Version? {
                val m = VERSION.matchEntire(text.trim()) ?: return null
                return Version(m.groupValues[1].toInt(), m.groupValues[2].toInt(), m.groupValues[3].toInt())
            }
        }
    }

    private class Comparator(val op: String, val bound: Version) {
        fun matches(v: Version): Boolean {
            val c = v.compareTo(bound)
            return when (op) {
                ">=" -> c >= 0
                ">" -> c > 0
                "<=" -> c <= 0
                "<" -> c < 0
                else -> c == 0
            }
        }
    }

    companion object {
        /** Parses [text]; `null` when malformed. */
        fun parse(text: String): VersionRange? {
            val alternatives = text.split("||").map { alt ->
                val tokens = joinOperators(alt.trim().split(WHITESPACE).filter { it.isNotEmpty() })
                if (tokens.isEmpty()) return null
                tokens.flatMap { comparators(it) ?: return null }
            }
            return VersionRange(alternatives)
        }

        /** `>= 3.0.0` → `>=3.0.0`. */
        private fun joinOperators(tokens: List<String>): List<String> {
            val out = mutableListOf<String>()
            var pending = ""
            for (t in tokens) {
                if (OPERATOR_ONLY.matches(t)) {
                    if (pending.isNotEmpty()) return listOf("") // two operators in a row: malformed
                    pending = t
                } else {
                    out += pending + t
                    pending = ""
                }
            }
            return if (pending.isNotEmpty()) listOf("") else out
        }

        private fun comparators(token: String): List<Comparator>? {
            val m = COMPARATOR.matchEntire(token) ?: return null
            val op = m.groupValues[1]
            val parts = listOf(m.groupValues[2], m.groupValues[3], m.groupValues[4]).map { p ->
                if (p.isEmpty() || p == "x" || p == "X" || p == "*") null else p.toIntOrNull() ?: return null
            }
            // a wildcard part must not be followed by a number (`3.x.1`)
            val wild = parts.indexOfFirst { it == null }
            if (wild >= 0 && parts.drop(wild).any { it != null }) return null
            val (major, minor, patch) = parts
            if (major == null) return if (op.isEmpty() || op == "=" || op == ">=" || op == "<=") emptyList() else null
            val low = Version(major, minor ?: 0, patch ?: 0)
            // exclusive upper bound of a partial version (`3` → 4.0.0, `3.1` → 3.2.0)
            val partialUpper = when {
                minor == null -> Version(major + 1, 0, 0)
                patch == null -> Version(major, minor + 1, 0)
                else -> null
            }
            return when (op) {
                "^" -> {
                    val upper = when {
                        major > 0 || minor == null -> Version(major + 1, 0, 0)
                        minor > 0 || patch == null -> Version(0, minor + 1, 0)
                        else -> Version(0, 0, patch + 1)
                    }
                    listOf(Comparator(">=", low), Comparator("<", upper))
                }
                "~" -> listOf(Comparator(">=", low), Comparator("<", if (minor == null) Version(major + 1, 0, 0) else Version(major, minor + 1, 0)))
                "", "=" -> if (partialUpper == null) listOf(Comparator("=", low)) else listOf(Comparator(">=", low), Comparator("<", partialUpper))
                ">" -> listOf(if (partialUpper == null) Comparator(">", low) else Comparator(">=", partialUpper))
                "<=" -> listOf(if (partialUpper == null) Comparator("<=", low) else Comparator("<", partialUpper))
                else -> listOf(Comparator(op, low)) // >=, <
            }
        }

        // Explicit classes, no lookbehind (D15).
        private val WHITESPACE = Regex("[ \t]+")
        private val OPERATOR_ONLY = Regex("(?:>=|<=|>|<|=|\\^|~)")
        private val COMPARATOR =
            Regex("""(>=|<=|>|<|=|\^|~|)v?([0-9]+|[xX*])(?:\.([0-9]+|[xX*]))?(?:\.([0-9]+|[xX*]))?(?:[-+][0-9A-Za-z.+-]*)?""")
        private val VERSION = Regex("""v?([0-9]+)\.([0-9]+)\.([0-9]+)(?:[-+][0-9A-Za-z.+-]*)?""")
    }
}
