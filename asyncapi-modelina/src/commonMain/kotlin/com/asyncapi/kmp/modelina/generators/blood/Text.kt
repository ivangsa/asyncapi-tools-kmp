package com.asyncapi.kmp.modelina.generators.blood

import com.asyncapi.kmp.modelina.jscompat.jsonStringify

/** [text] as a Blood string literal. `$` starts an interpolation, so it is written `$$`. */
internal fun bloodString(text: String): String {
    val out = StringBuilder("\"")
    for (c in text) {
        when {
            c == '\\' -> out.append("\\\\")
            c == '"' -> out.append("\\\"")
            c == '$' -> out.append("$$")
            c == '\n' -> out.append("\\n")
            c == '\r' -> out.append("\\r")
            c == '\t' -> out.append("\\t")
            c < ' ' || c == '\u007f' || c == '\u2028' || c == '\u2029' -> out.append("\\u{${c.code.toString(16)}}")
            else -> out.append(c)
        }
    }
    return out.append('"').toString()
}

/** [value] as JSON text. A `Long` keeps all its digits. */
internal fun jsonText(value: Any?): String = if (value is Long) value.toString() else jsonStringify(value)

/** [text] as `///` lines; an empty line keeps its `///`. */
internal fun docComment(text: String): String = text
    .replace("\r\n", "\n").replace('\r', '\n').replace('\u2028', '\n').replace('\u2029', '\n')
    .split('\n')
    .joinToString("\n") { line ->
        val clean = line.filter { it >= ' ' || it == '\t' }.trimEnd()
        if (clean.isEmpty()) "///" else "/// $clean"
    }

/** Lines indented by [size] spaces; empty lines stay empty. */
internal fun List<String>.indented(size: Int = 4): List<String> = map { if (it.isEmpty()) it else " ".repeat(size) + it }
