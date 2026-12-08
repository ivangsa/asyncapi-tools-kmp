package com.asyncapi.kmp.tools.diff.internal

import com.asyncapi.kmp.tools.diff.DiffOptions
import com.asyncapi.kmp.tools.diff.DiffOutputFormat
import com.asyncapi.kmp.tools.diff.MarkdownSubtype
import com.asyncapi.kmp.tools.optimizer.internal.IdentitySet
import com.asyncapi.kmp.tools.optimizer.internal.JsonText

/**
 * JSON (`JSON.stringify`), YAML (`yaml.dump`), and Markdown (json2md 1.12 + the dropdown template).
 *
 * Upstream: packages/diff/src/helpers/output/toProperFormat.ts, convertToMarkdown.ts, markdownHelpers.ts.
 */
internal fun formatValue(data: Any?, options: DiffOptions): String = when (options.output) {
    DiffOutputFormat.JSON -> jsonString(data)
    DiffOutputFormat.YAML -> DiffYaml.emit(data)
    DiffOutputFormat.MARKDOWN -> markdownOf(unwrapChanges(data), options.markdownSubtype)
}

private fun unwrapChanges(data: Any?): List<Map<String, Any?>> {
    val raw = if (data is Map<*, *> && data.containsKey("changes")) data["changes"] else data
    if (raw !is List<*>) return emptyList()
    return raw.map { item ->
        @Suppress("UNCHECKED_CAST")
        (item as? Map<String, Any?>) ?: emptyMap()
    }
}

internal fun jsonString(value: Any?): String {
    if (!hasCycle(value, IdentitySet())) return JsonText.stringify(value)
    return StringBuilder().also { writeJson(it, value, "", "", IdentitySet()) }.toString()
}

private fun hasCycle(value: Any?, stack: IdentitySet): Boolean = when (value) {
    is Map<*, *> -> {
        if (stack.contains(value)) {
            true
        } else {
            stack.add(value)
            try {
                value.values.any { hasCycle(it, stack) }
            } finally {
                stack.remove(value)
            }
        }
    }
    is List<*> -> {
        if (stack.contains(value)) {
            true
        } else {
            stack.add(value)
            try {
                value.any { hasCycle(it, stack) }
            } finally {
                stack.remove(value)
            }
        }
    }
    else -> false
}

/** Cycle back-edge is null (Q407). Completed nodes are written again, matching `JSON.stringify`. */
private fun writeJson(sb: StringBuilder, value: Any?, indent: String, current: String, stack: IdentitySet) {
    when (value) {
        is Map<*, *> -> {
            if (stack.contains(value)) {
                sb.append("null")
                return
            }
            stack.add(value)
            try {
                sb.append('{')
                val entries = value.entries.toList()
                if (entries.isNotEmpty()) {
                    val inner = current + indent
                    entries.forEachIndexed { i, e ->
                        if (i > 0) sb.append(',')
                        if (indent.isNotEmpty()) sb.append('\n').append(inner)
                        JsonText.stringify(e.key.toString()).let { sb.append(it) }
                        sb.append(if (indent.isEmpty()) ":" else ": ")
                        writeJson(sb, e.value, indent, inner, stack)
                    }
                    if (indent.isNotEmpty()) sb.append('\n').append(current)
                }
                sb.append('}')
            } finally {
                stack.remove(value)
            }
        }
        is List<*> -> {
            if (stack.contains(value)) {
                sb.append("null")
                return
            }
            stack.add(value)
            try {
                sb.append('[')
                if (value.isNotEmpty()) {
                    val inner = current + indent
                    value.forEachIndexed { i, e ->
                        if (i > 0) sb.append(',')
                        if (indent.isNotEmpty()) sb.append('\n').append(inner)
                        writeJson(sb, e, indent, inner, stack)
                    }
                    if (indent.isNotEmpty()) sb.append('\n').append(current)
                }
                sb.append(']')
            } finally {
                stack.remove(value)
            }
        }
        else -> sb.append(JsonText.stringify(value))
    }
}

private fun jsonPretty(value: Any?): String {
    if (!hasCycle(value, IdentitySet())) return JsonText.stringify(value, indent = "  ")
    return StringBuilder().also { writeJson(it, value, "  ", "", IdentitySet()) }.toString()
}

private fun markdownOf(changes: List<Map<String, Any?>>, subtype: MarkdownSubtype): String {
    val groups = LinkedHashMap<String, MutableList<Map<String, Any?>>>()
    for (change in changes) {
        val type = change["type"]?.toString() ?: "unclassified"
        groups.getOrPut(type) { mutableListOf() }.add(change)
    }
    val blocks = mutableListOf<Md>()
    for ((type, grouped) in groups) {
        blocks.add(Md.H2(capitalise(type)))
        val outer = mutableListOf<Md>()
        for (change in grouped) {
            outer.add(Md.Text("**Path**: `${change["path"]}`"))
            val inner = mutableListOf<Md>()
            for ((label, value) in change) {
                if (label == "path" || label == "type") continue
                val title = capitalise(label)
                // QUIRK Q412 (fixed): `typeof null === 'object'` rendered null as an empty dropdown.
                if (value is Map<*, *> || value is List<*>) {
                    inner.add(Md.Text(dropdownText(title, value, subtype)))
                } else {
                    inner.add(Md.Text("**$title**: ${scalarText(value)}"))
                }
            }
            outer.add(Md.Ul(inner))
        }
        blocks.add(Md.Ul(outer))
    }
    return render(Md.Arr(blocks), "")
}

private fun capitalise(s: String): String = if (s.isEmpty()) s else s[0].uppercaseChar() + s.substring(1)

private fun scalarText(value: Any?): String = when (value) {
    null -> "null"
    is Boolean -> value.toString()
    is String -> value
    is Number -> JsonText.stringify(value)
    else -> value.toString()
}

/**
 * json2md dropdown. The closing fence is backticks plus 12 spaces. `</details>` is followed by two spaces.
 * `yaml.dump` ends with a newline, so together with the template newline there is a blank line before the fence.
 * `JSON.stringify` does not, so the fence sits on the next line.
 */
private fun dropdownText(label: String, data: Any?, subtype: MarkdownSubtype): String {
    val display = if (subtype == MarkdownSubtype.JSON) {
        jsonPretty(data)
    } else {
        DiffYaml.emit(data).removeSuffix("\n") + "\n"
    }
    return "<details>\n" +
        "    <summary> $label </summary>\n" +
        "    \n" +
        "```${subtype.wire}\n" +
        display +
        "\n" +
        "```            \n" +
        "</details>  \n"
}

private sealed class Md {
    class H2(val text: String) : Md()
    class Ul(val items: List<Md>) : Md()
    class Text(val text: String) : Md()
    class Arr(val items: List<Md>) : Md()
}

/** json2md 1.12: empty prefix stays empty (`typeof char === "string"`), so the top level is not indented. */
private fun render(data: Md, prefix: String): String = when (data) {
    is Md.Text -> indento(data.text, 1, prefix)
    is Md.Arr -> data.items.joinToString("\n") { indento(render(it, ""), 1, prefix) }
    is Md.H2 -> indento("## " + indento(data.text, 1, ""), 1, prefix) + "\n"
    is Md.Ul -> indento(ulBody(data.items), 1, prefix) + "\n"
}

private fun ulBody(items: List<Md>): String {
    val out = StringBuilder()
    for (item in items) {
        val marker = if (item is Md.Ul) "" else "\n - "
        out.append(marker).append(parseTextFormat(indentLines(render(item, ""), 4, ignoreFirst = true)))
    }
    return out.toString()
}

private fun indentLines(content: String, spaces: Int, ignoreFirst: Boolean): String {
    val lines = content.split('\n')
    if (ignoreFirst) {
        if (lines.size <= 1) return lines.joinToString("\n")
        return lines[0] + "\n" + indentLines(lines.drop(1).joinToString("\n"), spaces, false)
    }
    val pad = " ".repeat(spaces)
    return lines.joinToString("\n") { pad + it }
}

private fun indento(input: String, width: Int, char: String): String {
    val pad = char.repeat(width)
    if (pad.isEmpty()) return input
    return input.replace(Regex("^", RegexOption.MULTILINE), pad)
}

private fun parseTextFormat(text: String): String = text
    .replace(Regex("</?strong>", RegexOption.IGNORE_CASE), "**")
    .replace(Regex("</?bold>", RegexOption.IGNORE_CASE), "**")
    .replace(Regex("</?em>", RegexOption.IGNORE_CASE), "*")
    .replace(Regex("</?italic>", RegexOption.IGNORE_CASE), "*")
    .replace(Regex("</?u>", RegexOption.IGNORE_CASE), "_")
    .replace(Regex("</?strike>", RegexOption.IGNORE_CASE), "~~")
