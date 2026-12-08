package com.asyncapi.kmp.cli.document

import com.asyncapi.kmp.cli.output.JsonText
import io.zenwave360.jsonrefparser.RefParser
import kotlinx.serialization.json.Json
import kotlin.coroutines.cancellation.CancellationException

/** Syntax of a document text (upstream `fileFormat` of `retrieveFileFormat`: `json` | `yaml`). */
internal enum class TextFormat(val id: String) { JSON("json"), YAML("yaml") }

/**
 * JSON/YAML text conversions on the map contract (plain `Map`/`List`/scalars, key order kept) for
 * `format` and `pretty`. Reading goes through the JSON reference parser's YAML reader (the one the AsyncAPI
 * parser uses); writing JSON = `JSON.stringify(v, null, 2)`, writing YAML = [YamlEmitter]
 * (style differs from js-yaml/`yaml`; the value is identical, D31).
 *
 * Upstream: src/domains/models/SpecificationFile.ts (`retrieveFileFormat`, `convertToYaml`, `convertToJSON`)
 */
internal object DocumentText {
    /** Upstream `retrieveFileFormat`: `{`-prefixed text must be valid JSON; anything else must load as YAML. */
    suspend fun detect(text: String): TextFormat? =
        if (text.trimStart().startsWith("{")) {
            if (isStrictJson(text)) TextFormat.JSON else null
        } else if (parseOrNull(text) != null) {
            TextFormat.YAML
        } else {
            null
        }

    /** The document as plain values (`yaml.load`); JSON is parsed with the YAML reader (JSON subset). */
    suspend fun load(text: String): Any? = parse(text)

    /** `JSON.stringify(load(text), null, 2)`. */
    fun toJson(value: Any?): String = JsonText.stringify(value, "  ")

    /** Block-style YAML of [value] (`yaml.dump`). */
    fun toYaml(value: Any?): String = YamlEmitter.emit(value)

    /** True when [text] is blank: `yaml.load` yields `undefined` and upstream's conversion is a silent no-op. */
    fun isBlank(text: String): Boolean = text.isBlank()

    private fun isStrictJson(text: String): Boolean =
        try {
            Json.parseToJsonElement(text)
            true
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }

    private class Parsed(val value: Any?)

    private suspend fun parseOrNull(text: String): Parsed? =
        try {
            Parsed(parse(text))
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }

    private suspend fun parse(text: String): Any? =
        RefParser.fromText(text, URI).also { it.parse() }.getParsedDocument().root

    private const val URI = "memory://document"
}
