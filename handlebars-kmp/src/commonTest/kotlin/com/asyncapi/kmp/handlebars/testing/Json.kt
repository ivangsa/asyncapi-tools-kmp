package com.asyncapi.kmp.handlebars.testing

/**
 * Minimal JSON reader for spec fixtures (no dependencies). Objects -> `LinkedHashMap<String, Any?>` (key order kept),
 * arrays -> `List`, integral numbers -> `Long`, others -> `Double`, plus `String`/`Boolean`/`null`.
 * The `{"$js": ...}`, `{"$fn": ...}`, `{"$regex": ...}` markers of tools/extract-specs.mjs stay plain maps.
 */
internal fun parseJson(text: String): Any? {
    val p = JsonReader(text)
    val v = p.value()
    p.ws()
    check(p.i == text.length) { "trailing JSON at ${p.i}" }
    return v
}

private class JsonReader(val s: String) {
    var i = 0

    fun ws() {
        while (i < s.length && s[i].isWhitespace()) i++
    }

    fun value(): Any? {
        ws()
        return when (val c = s[i]) {
            '{' -> obj()
            '[' -> arr()
            '"' -> str()
            't' -> lit("true", true)
            'f' -> lit("false", false)
            'n' -> lit("null", null)
            else -> if (c == '-' || c.isDigit()) num() else error("bad JSON at $i: '$c'")
        }
    }

    private fun lit(word: String, v: Any?): Any? {
        check(s.startsWith(word, i)) { "bad JSON literal at $i" }
        i += word.length
        return v
    }

    private fun num(): Any {
        val start = i
        while (i < s.length && (s[i].isDigit() || s[i] in "+-.eE")) i++
        val t = s.substring(start, i)
        return if (t.any { it in ".eE" }) t.toDouble() else t.toLongOrNull() ?: t.toDouble()
    }

    private fun str(): String {
        i++
        val sb = StringBuilder()
        while (true) {
            val c = s[i++]
            when (c) {
                '"' -> return sb.toString()
                '\\' -> when (val e = s[i++]) {
                    'n' -> sb.append('\n')
                    't' -> sb.append('\t')
                    'r' -> sb.append('\r')
                    'b' -> sb.append('\b')
                    'f' -> sb.append('\u000C')
                    'u' -> {
                        sb.append(s.substring(i, i + 4).toInt(16).toChar())
                        i += 4
                    }
                    else -> sb.append(e) // " \ /
                }
                else -> sb.append(c)
            }
        }
    }

    private fun arr(): List<Any?> {
        i++
        val out = mutableListOf<Any?>()
        ws()
        if (s[i] == ']') { i++; return out }
        while (true) {
            out += value()
            ws()
            when (s[i++]) {
                ',' -> continue
                ']' -> return out
                else -> error("bad JSON array at $i")
            }
        }
    }

    private fun obj(): Map<String, Any?> {
        i++
        val out = LinkedHashMap<String, Any?>()
        ws()
        if (s[i] == '}') { i++; return out }
        while (true) {
            ws()
            val k = str()
            ws()
            check(s[i++] == ':') { "bad JSON object at $i" }
            out[k] = value()
            ws()
            when (s[i++]) {
                ',' -> continue
                '}' -> return out
                else -> error("bad JSON object at $i")
            }
        }
    }
}
