package com.asyncapi.kmp.generator.html

import com.asyncapi.kmp.generator.AsyncApiSemantics
import com.asyncapi.kmp.generator.HelperLibrary
import com.asyncapi.kmp.generator.loader.TemplateSet
import com.asyncapi.kmp.handlebars.Handlebars
import com.asyncapi.kmp.handlebars.Helper
import com.asyncapi.kmp.handlebars.HelperOptions

/**
 * Helpers that embed assets and the document into text output (G.011, the `html` set, D39). Registered through the
 * [HelperLibrary] hook ([HtmlTemplateSet.HELPERS]). All results are meant for `{{{ }}}` (raw).
 *
 * - `includeFile "path"`: text of a set file, verbatim. Missing file = render error.
 * - `inlineScript "path"` / `inlineStyle "path"`: same, escaped so it cannot close or alter the surrounding
 *   `<script>` / `<style>` ([escapeScript], [escapeStyle]).
 * - `documentJson doc [version=..]`: the document as compact JSON for a `<script>` tag or a JS expression: `<`, `>`,
 *   `&`, U+2028/9 as `\uXXXX` (no `</script>` break-out). A cycle becomes `{"$ref":"#/<pointer of the ancestor>"}`.
 *   Numbers as JS `JSON.stringify` writes them, on every platform. `version=` (non-blank) replaces `info.version`
 *   (html-template `version` param).
 * - `documentVersion doc [version=..]`: `version=` when non-blank, else `info.version`.
 * - `reactConfig [config=..] [sidebarOrganization=..]`: JSON config of `@asyncapi/react-component` (html-template
 *   `prepareConfiguration`): defaults `{show:{sidebar:true},sidebar:{showOperations:"byDefault"}}`, then the `config`
 *   JSON text merged (JSON Merge Patch, objects deep-merged, other values replaced), then `sidebarOrganization`
 *   `byTags` / `byTagsNoRoot`. A `config` that is not a JSON object is a render error (no file reads here).
 *
 * Registered without a set (two-argument [register]), the file helpers fail at render time.
 */
internal object EmbedHelpers : HelperLibrary {
    /** Every helper name this library installs. */
    val NAMES: Set<String> = linkedSetOf("includeFile", "inlineScript", "inlineStyle", "documentJson", "documentVersion", "reactConfig")

    override val helperNames: Set<String> get() = NAMES

    override fun register(handlebars: Handlebars, semantics: AsyncApiSemantics) {
        handlebars.registerHelpers(Embed(null).helpers)
    }

    override fun register(handlebars: Handlebars, semantics: AsyncApiSemantics, set: TemplateSet) {
        handlebars.registerHelpers(Embed(set).helpers)
    }

    private val SCRIPT_CLOSE = Regex("</(script)", RegexOption.IGNORE_CASE)
    private val STYLE_CLOSE = Regex("</(style)", RegexOption.IGNORE_CASE)

    /**
     * JS text for an inline `<script>`: `</script` (any case, kept) → `<\/script`, `<!--` → `<\x21--`. Both escapes
     * denote the original characters in JS strings, template literals and regexes, including `u`-flag regexes (where
     * `\!` is a syntax error) and character classes. `<` itself is never escaped, so a `\` before it keeps its meaning.
     * In code position neither sequence can occur in working code (HTML parsing would end or comment the script).
     */
    fun escapeScript(text: String): String =
        text.replace(SCRIPT_CLOSE) { "<\\/" + it.groupValues[1] }.replace("<!--", "<\\x21--")

    /** CSS text for an inline `<style>`: `</style` (any case, kept) → `<\/style` (a CSS escape of `/`). */
    fun escapeStyle(text: String): String = text.replace(STYLE_CLOSE) { "<\\/" + it.groupValues[1] }
}

private class Embed(private val set: TemplateSet?) {
    val helpers: Map<String, Helper> = linkedMapOf(
        "includeFile" to Helper { _, o -> file(o) },
        "inlineScript" to Helper { _, o -> EmbedHelpers.escapeScript(file(o)) },
        "inlineStyle" to Helper { _, o -> EmbedHelpers.escapeStyle(file(o)) },
        "documentJson" to Helper { _, o -> documentJson(o) },
        "documentVersion" to Helper { _, o -> version(o) ?: "" },
        "reactConfig" to Helper { _, o -> reactConfig(o) },
    )

    private fun file(o: HelperOptions): String {
        val path = textArg(o.params.firstOrNull()) ?: throw IllegalArgumentException("${o.name}: file path expected")
        val set = set ?: throw IllegalArgumentException("${o.name}: no template set (register the library with the run's set)")
        return set.readText(path) ?: throw IllegalArgumentException("${o.name}: file '$path' not found in set '${set.manifest.name}'")
    }

    private fun version(o: HelperOptions): String? {
        textArg(o.hash["version"])?.takeIf { it.isNotBlank() }?.let { return it }
        val info = asNode(asNode(o.params.firstOrNull())?.get("info"))
        return textArg(info?.get("version"))
    }

    private fun documentJson(o: HelperOptions): String {
        val doc = asNode(o.params.firstOrNull()) ?: throw IllegalArgumentException("documentJson: document expected")
        val override = textArg(o.hash["version"])?.takeIf { it.isNotBlank() }
        val sb = StringBuilder()
        MiniJson.write(sb, doc, override?.let { v -> { path: List<String>, key: String -> if (path == listOf("info") && key == "version") v else null } })
        return sb.toString()
    }

    @Suppress("UNCHECKED_CAST")
    private fun reactConfig(o: HelperOptions): String {
        val config = linkedMapOf<String, Any?>(
            "show" to linkedMapOf<String, Any?>("sidebar" to true),
            "sidebar" to linkedMapOf<String, Any?>("showOperations" to "byDefault"),
        )
        val override = textArg(o.hash["config"])?.takeIf { it.isNotBlank() }
        if (override != null) {
            val parsed = try {
                MiniJson.parse(override)
            } catch (e: IllegalArgumentException) {
                throw IllegalArgumentException("reactConfig: option 'config' is not valid JSON (${e.message})")
            }
            val patch = asNode(parsed) ?: throw IllegalArgumentException("reactConfig: option 'config' must be a JSON object")
            merge(patch, config)
        }
        val sidebar = config["sidebar"] as? MutableMap<String, Any?> ?: linkedMapOf<String, Any?>().also { config["sidebar"] = it }
        when (textArg(o.hash["sidebarOrganization"])) {
            "byTags" -> sidebar["showOperations"] = "bySpecTags"
            "byTagsNoRoot" -> sidebar["showOperations"] = "byOperationsTags"
        }
        val sb = StringBuilder()
        MiniJson.write(sb, config, null)
        return sb.toString()
    }

    @Suppress("UNCHECKED_CAST")
    private fun merge(from: Map<String, Any?>, to: MutableMap<String, Any?>) {
        for ((key, value) in from) {
            if (value is Map<*, *>) {
                val target = to[key] as? MutableMap<String, Any?> ?: linkedMapOf<String, Any?>().also { to[key] = it }
                merge(value as Map<String, Any?>, target)
            } else {
                to[key] = value
            }
        }
    }
}

/** Small cycle-safe JSON writer and strict reader for embedding (no dependencies, same output on JVM and JS). */
internal object MiniJson {
    /**
     * Writes [value] as `<`/`>`/`&`/U+2028/9-escaped JSON. [override] (path of keys to the parent, key) may replace a value.
     * A map or list already on the current path is written as `{"$ref":"#/<pointer>"}`.
     */
    fun write(sb: StringBuilder, value: Any?, override: ((List<String>, String) -> String?)?) {
        Writer(sb, override).value(value, emptyList())
    }

    private class Writer(val sb: StringBuilder, val override: ((List<String>, String) -> String?)?) {
        // ancestors by identity, with their path
        val stack = ArrayList<Pair<Any, List<String>>>()

        fun value(v: Any?, path: List<String>) {
            when (v) {
                null -> sb.append("null")
                is String -> string(v)
                is Boolean -> sb.append(v)
                // Long: exact digits; other numbers (also Int: on JS any number, NaN included, is an Int) via JS rules
                is Long -> sb.append(v.toString())
                is Number -> number(v.toDouble())
                is Map<*, *> -> container(v, path) {
                    sb.append('{')
                    var first = true
                    for ((k, x) in v) {
                        if (!first) sb.append(',')
                        first = false
                        val key = k.toString()
                        string(key)
                        sb.append(':')
                        val replaced = override?.invoke(path, key)
                        if (replaced != null) string(replaced) else value(x, path + key)
                    }
                    sb.append('}')
                }
                is List<*> -> container(v, path) {
                    sb.append('[')
                    v.forEachIndexed { i, x ->
                        if (i > 0) sb.append(',')
                        value(x, path + i.toString())
                    }
                    sb.append(']')
                }
                else -> string(v.toString())
            }
        }

        inline fun container(v: Any, path: List<String>, body: () -> Unit) {
            val ancestor = stack.firstOrNull { it.first === v }
            if (ancestor != null) {
                sb.append("{\"\$ref\":")
                string("#" + ancestor.second.joinToString("") { "/" + it.replace("~", "~0").replace("/", "~1") })
                sb.append('}')
                return
            }
            stack.add(v to path)
            body()
            stack.removeAt(stack.size - 1)
        }

        fun number(d: Double) {
            when {
                d.isNaN() || d.isInfinite() -> sb.append("null")
                else -> sb.append(jsNumberText(d))
            }
        }

        fun string(s: String) {
            sb.append('"')
            for (c in s) {
                when (c) {
                    '"' -> sb.append("\\\"")
                    '\\' -> sb.append("\\\\")
                    '\n' -> sb.append("\\n")
                    '\r' -> sb.append("\\r")
                    '\t' -> sb.append("\\t")
                    '\b' -> sb.append("\\b")
                    '\u000C' -> sb.append("\\f")
                    '<', '>', '&', '\u2028', '\u2029' -> sb.append("\\u").append(c.code.toString(16).padStart(4, '0'))
                    else -> if (c.code < 0x20) sb.append("\\u").append(c.code.toString(16).padStart(4, '0')) else sb.append(c)
                }
            }
            sb.append('"')
        }
    }

    /** Strict JSON: objects → `LinkedHashMap`, arrays → `List`, integers → `Long`, others `Double`. */
    fun parse(text: String): Any? {
        val r = Reader(text)
        val v = r.value()
        r.ws()
        if (r.i != text.length) throw IllegalArgumentException("trailing text at ${r.i}")
        return v
    }

    private class Reader(val s: String) {
        var i = 0

        fun ws() {
            while (i < s.length && (s[i] == ' ' || s[i] == '\n' || s[i] == '\r' || s[i] == '\t')) i++
        }

        fun fail(what: String): Nothing = throw IllegalArgumentException("$what at $i")

        fun value(): Any? {
            ws()
            if (i >= s.length) fail("unexpected end")
            return when (val c = s[i]) {
                '{' -> obj()
                '[' -> arr()
                '"' -> str()
                't' -> lit("true", true)
                'f' -> lit("false", false)
                'n' -> lit("null", null)
                else -> if (c == '-' || c in '0'..'9') num() else fail("unexpected '$c'")
            }
        }

        fun lit(word: String, v: Any?): Any? {
            if (!s.startsWith(word, i)) fail("bad literal")
            i += word.length
            return v
        }

        fun num(): Any {
            val start = i
            if (s[i] == '-') i++
            while (i < s.length && (s[i] in '0'..'9' || s[i] in ".eE+-")) i++
            val t = s.substring(start, i)
            return t.toLongOrNull() ?: t.toDoubleOrNull() ?: fail("bad number")
        }

        fun str(): String {
            i++
            val sb = StringBuilder()
            while (true) {
                if (i >= s.length) fail("unterminated string")
                val c = s[i++]
                when (c) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (i >= s.length) fail("bad escape")
                        when (val e = s[i++]) {
                            'n' -> sb.append('\n')
                            't' -> sb.append('\t')
                            'r' -> sb.append('\r')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            '/', '\\', '"' -> sb.append(e)
                            'u' -> {
                                val hex = s.substring(i, minOf(i + 4, s.length))
                                sb.append((hex.takeIf { it.length == 4 }?.toIntOrNull(16) ?: fail("bad \\u escape")).toChar())
                                i += 4
                            }
                            else -> fail("bad escape")
                        }
                    }
                    else -> sb.append(c)
                }
            }
        }

        fun arr(): List<Any?> {
            i++
            val out = ArrayList<Any?>()
            ws()
            if (i < s.length && s[i] == ']') { i++; return out }
            while (true) {
                out += value()
                ws()
                if (i >= s.length) fail("unterminated array")
                when (s[i++]) {
                    ',' -> {}
                    ']' -> return out
                    else -> fail("expected ',' or ']'")
                }
            }
        }

        fun obj(): Map<String, Any?> {
            i++
            val out = LinkedHashMap<String, Any?>()
            ws()
            if (i < s.length && s[i] == '}') { i++; return out }
            while (true) {
                ws()
                if (i >= s.length || s[i] != '"') fail("expected string key")
                val k = str()
                ws()
                if (i >= s.length || s[i++] != ':') fail("expected ':'")
                out[k] = value()
                ws()
                if (i >= s.length) fail("unterminated object")
                when (s[i++]) {
                    ',' -> {}
                    '}' -> return out
                    else -> fail("expected ',' or '}'")
                }
            }
        }
    }
}

/** Text argument: a string, or a number/boolean as text; else `null`. */
private fun textArg(value: Any?): String? = when (value) {
    is String -> value
    is Number, is Boolean -> value.toString()
    else -> null
}

@Suppress("UNCHECKED_CAST")
private fun asNode(value: Any?): Map<String, Any?>? = value as? Map<String, Any?>
