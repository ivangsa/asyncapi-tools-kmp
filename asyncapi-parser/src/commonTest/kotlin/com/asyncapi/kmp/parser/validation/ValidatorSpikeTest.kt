package com.asyncapi.kmp.parser.validation

import com.asyncapi.kmp.parser.AsyncApiParser
import com.asyncapi.kmp.parser.AsyncApiParserOptions
import com.asyncapi.kmp.parser.testing.TestPaths
import com.asyncapi.kmp.parser.testing.listFiles
import com.asyncapi.kmp.parser.testing.readTextFile
import io.zenwave360.jsonrefparser.io.DocumentLoader
import io.zenwave360.jsonrefparser.io.InMemoryLoader
import io.zenwave360.jsonrefparser.model.MissingRefException
import io.zenwave360.jsonrefparser.model.OnMissing
import io.zenwave360.jsonrefparser.model.ParsedDocument
import io.zenwave360.jsonrefparser.model.RefParserOptions
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.TimeSource
import kotlin.time.measureTime

/**
 * C.009 spike (OQ19): validates every `oracle/parser/validate-goldens` document with json-schema-validator
 * against the vendored `@asyncapi/specs` 6.11.1 schemas and compares (source, pointer) sets of the
 * `asyncapi-document-resolved`/`-unresolved` diagnostics with parser-js 3.6.0. Prints a report; asserts the
 * match rate measured by the spike so regressions show.
 */
class ValidatorSpikeTest {
    private val structureCodes = setOf("asyncapi-document-resolved", "asyncapi-document-unresolved")

    private class Outcome(val name: String, val expected: Set<String>, val actual: Set<String>, val note: String = "") {
        val matched get() = expected.intersect(actual)
        val missing get() = expected - actual
        val extra get() = actual - expected
        val exact get() = missing.isEmpty() && extra.isEmpty()
    }

    @Test
    fun `json-schema-validator vs parser-js structure pointers`() = runTest(timeout = kotlin.time.Duration.parse("10m")) {
        val dir = "${TestPaths.PARSER_ORACLE}/validate-goldens"
        val outcomes = mutableListOf<Outcome>()
        var validateTime = Duration.ZERO
        val detailedDiffers = mutableListOf<String>()
        for (file in listFiles(dir).filter { it.endsWith(".json") }) {
            val golden = Json.parseToJsonElement(readTextFile("$dir/$file")).jsonObject
            val diagnostics = golden["diagnostics"]!!.jsonArray.map { it.jsonObject }
            val expected = diagnostics.filter { it["code"]!!.jsonPrimitive.content in structureCodes }
                .mapTo(LinkedHashSet()) { key(it["source"]?.jsonPrimitive?.content, it["pointer"]!!.jsonPrimitive.content, it["severity"]!!.jsonPrimitive.int) }
            val input = golden["input"]?.jsonPrimitive?.content
            val (text, uri) = if (input != null) {
                readTextFile("${TestPaths.REPO}/$input").replace("\r\n", "\n") to fileUri("${TestPaths.REPO}/$input")
            } else {
                golden["document"]!!.toString() to "memory://anonymous"
            }
            val outcome = try {
                val mark = TimeSource.Monotonic.markNow()
                val actual = structurePointers(text, uri)
                validateTime += mark.elapsedNow()
                if (actual != null && structurePointers(text, uri, detailed = true) != actual) detailedDiffers += file
                Outcome(file, expected, actual ?: emptySet(), if (actual == null) "no schema/version" else lastRaw.joinToString("") { "\n     raw $it" })
            } catch (e: Throwable) {
                Outcome(file, expected, emptySet(), "load failed: ${e::class.simpleName}: ${e.message?.take(80)}")
            }
            outcomes += outcome
        }

        val withErrors = outcomes.filter { it.expected.isNotEmpty() || it.actual.isNotEmpty() }
        val exact = outcomes.count { it.exact }
        val expectedTotal = outcomes.sumOf { it.expected.size }
        val matchedTotal = outcomes.sumOf { it.matched.size }
        val extraTotal = outcomes.sumOf { it.extra.size }
        println("== C.009 validator spike: ${outcomes.size} documents, $exact exact pointer-set matches; " +
            "pointers: expected $expectedTotal, matched $matchedTotal, missing ${expectedTotal - matchedTotal}, extra $extraTotal; " +
            "parse + validate time $validateTime; detailed-output collector differs on $detailedDiffers")
        for (o in withErrors.filterNot { it.exact }) {
            println("-- ${o.name} ${o.note}: matched ${o.matched.size}/${o.expected.size}")
            o.missing.forEach { println("   missing $it") }
            o.extra.forEach { println("   extra   $it") }
        }
        withErrors.filter { it.exact }.forEach { println("ok ${it.name}: ${it.expected.size}") }
        assertTrue(outcomes.size > 200, "corpus size ${outcomes.size}")
        assertTrue(exact >= MIN_EXACT, "exact matches $exact < $MIN_EXACT")
    }

    @Test
    fun `large document timing`() = runTest(timeout = kotlin.time.Duration.parse("10m")) {
        val schema = SpecSchemaValidator.schema("3.0.0", resolved = true)
        for (channels in listOf(100, 1000)) {
            val doc = largeV3(channels, invalid = false)
            val bad = largeV3(channels, invalid = true)
            SpecSchemaValidator.isValid(schema, doc) // warm-up
            val flag = measureTime { assertTrue(SpecSchemaValidator.isValid(schema, doc)) }
            val errors = measureTime { assertEquals(0, SpecSchemaValidator.validate(schema, doc).size) }
            var count = 0
            val invalidErrors = measureTime { count = SpecSchemaValidator.validate(schema, bad).size }
            val detailed = if (channels <= 100) measureTime { SpecSchemaValidator.validate(schema, bad, detailed = true) }.toString() else "skipped"
            println("== large v3 doc ($channels channels/messages/operations, ${2 * channels} schemas): valid: flag $flag, errors $errors; " +
                "invalid ($count raw errors): errors $invalidErrors, detailed output $detailed")
        }
        val load = measureTime { SpecSchemaValidator.schema("2.6.0", resolved = false) }
        println("== schema load 2.6.0: $load")
    }

    private suspend fun structurePointers(text: String, uri: String, detailed: Boolean = false): Set<String>? {
        val options = AsyncApiParserOptions(refParserOptions = RefParserOptions(onMissing = OnMissing.SKIP))
        // files from disk only, no network: http refs = missing (offline parser-js goldens)
        val unresolvedParser = AsyncApiParser.fromText(text, uri, options).withLoaders(InMemoryLoader(uri, text), FileLoader).parse()
        val source = unresolvedParser.getDocument().source.root
        val version = SpecSchemaValidator.schemaVersion((source as? Map<*, *>)?.get("asyncapi")) ?: return null
        val unresolved = SpecSchemaValidator.unresolvedPointers(
            SpecSchemaValidator.validate(SpecSchemaValidator.schema(version, resolved = false), source, detailed),
        ).mapTo(LinkedHashSet()) { key(null, it, 0) }

        val resolvedParser = AsyncApiParser.fromText(text, uri, options).withLoaders(InMemoryLoader(uri, text), FileLoader).dereference()
        val effective = resolvedParser.getDocument().effective
        // Spectral maps resolved paths through $refs only for documents with a source (file input)
        val refs = if (uri.startsWith("file:")) RefIndex(effective, uri) else null
        val raw = SpecSchemaValidator.validate(SpecSchemaValidator.schema(version, resolved = true), effective.root, detailed)
        lastRaw = raw
        val resolved = SpecSchemaValidator.resolvedPointers(raw).mapTo(LinkedHashSet()) { pointer ->
            val (file, mapped) = refs?.map(pointer) ?: (null to pointer)
            key(file, mapped, 0)
        }
        return unresolved + resolved
    }

    /** Spectral `findAssociatedItemForPath`: a resolved path → location where the value is defined (through `$ref`s). */
    private var lastRaw: List<SpecSchemaValidator.RawError> = emptyList()

    private class RefIndex(document: ParsedDocument, private val mainUri: String) {
        private val refs = HashMap<String, Pair<String, String>>()

        init {
            for (r in document.resolvedRefs) {
                val from = (r.sourceUri ?: mainUri) to (r.sourcePointer ?: continue)
                val fragment = r.refString.substringAfter('#', "")
                refs["${norm(from.first)}#${from.second}"] = (r.targetUri ?: from.first) to decode(fragment)
            }
        }

        fun map(pointer: String): Pair<String?, String> {
            var uri = mainUri
            var current = ""
            val segments = if (pointer.isEmpty()) emptyList() else pointer.substring(1).split('/')
            for (segment in segments) {
                current = "$current/$segment"
                var guard = 0
                while (guard++ < 50) {
                    val target = refs["${norm(uri)}#$current"] ?: break
                    uri = target.first
                    current = target.second
                }
            }
            return (if (norm(uri) == norm(mainUri)) null else relativePath(uri)) to current
        }

        private fun norm(uri: String) = uri.lowercase().replace('\\', '/')
        private fun decode(s: String) = s.replace("%7B", "{").replace("%7D", "}").replace("%20", " ")
        private fun relativePath(uri: String): String {
            val path = uri.removePrefix("file://").removePrefix("/").let { if (Regex("^[A-Za-z]:").containsMatchIn(it)) it else "/$it" }
            val repo = TestPaths.REPO
            return if (path.lowercase().startsWith(repo.lowercase() + "/")) path.substring(repo.length + 1) else path
        }
    }

    private fun key(source: String?, pointer: String, severity: Int) = "${source ?: ""}|$pointer|$severity"

    private fun fileUri(path: String): String = if (path.startsWith("/")) "file://$path" else "file:///$path"

    private object FileLoader : DocumentLoader {
        override fun canLoad(uri: String): Boolean = uri.startsWith("file:") || uri.startsWith("http")
        override suspend fun load(uri: String): String {
            if (uri.startsWith("http")) throw MissingRefException("no network in tests: $uri")
            val path = uri.removePrefix("file://").let { if (Regex("^/[A-Za-z]:").containsMatchIn(it)) it.substring(1) else it }
            return readTextFile(path).replace("\r\n", "\n")
        }
    }

    private fun largeV3(channels: Int, invalid: Boolean): Map<String, Any?> {
        val schemas = LinkedHashMap<String, Any?>()
        val channelMap = LinkedHashMap<String, Any?>()
        val operations = LinkedHashMap<String, Any?>()
        repeat(channels) { i ->
            val item = mapOf("type" to "object", "properties" to mapOf("id" to mapOf("type" to "string"), "n" to mapOf("type" to "integer", "minimum" to 0L)))
            val payload = mapOf(
                "type" to "object",
                "required" to listOf("id"),
                "properties" to mapOf("id" to mapOf("type" to "string", "format" to "uuid"), "items" to mapOf("type" to "array", "items" to item)),
                "maxItems" to if (invalid && i % 10 == 0) "ten" else 10L,
            )
            schemas["Payload$i"] = payload
            schemas["Item$i"] = item
            val message = mapOf("name" to "m$i", "contentType" to "application/json", "payload" to payload)
            val channel = mapOf("address" to "things/$i/{id}", "messages" to mapOf("m$i" to message), "parameters" to mapOf("id" to mapOf("description" to "id")))
            channelMap["ch$i"] = channel
            operations["op$i"] = mapOf("action" to if (i % 2 == 0) "send" else "receive", "channel" to channel, "messages" to listOf(message))
        }
        return mapOf(
            "asyncapi" to "3.0.0",
            "info" to mapOf("title" to "Large", "version" to "1.0.0"),
            "servers" to mapOf("prod" to mapOf("host" to "example.com", "protocol" to "kafka")),
            "channels" to channelMap,
            "operations" to operations,
            "components" to mapOf("schemas" to schemas),
        )
    }

    private companion object {
        const val MIN_EXACT = 248 // all but file-own-invalid-yaml (YAML error recovery, load error in KMP)
    }
}
