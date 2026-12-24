package com.asyncapi.kmp.parser.validation

import com.asyncapi.kmp.parser.AsyncApiDiagnostic
import com.asyncapi.kmp.parser.AsyncApiDiagnosticSeverity
import com.asyncapi.kmp.parser.AsyncApiParser
import com.asyncapi.kmp.parser.testing.TestPaths
import com.asyncapi.kmp.parser.testing.listFiles
import com.asyncapi.kmp.parser.testing.readTextFile
import io.zenwave360.jsonrefparser.io.DocumentLoader
import io.zenwave360.jsonrefparser.io.InMemoryLoader
import io.zenwave360.jsonrefparser.model.MissingRefException
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.fail
import kotlin.time.Duration
import kotlin.time.measureTime

/**
 * C.010: [AsyncApiParser.validate] vs `testing/oracle/parser/validate-goldens` on (source, pointer, severity).
 * `own/invalid-yaml` is asserted on its own: parser-js recovers and still validates; KMP reports a load error (D28, deviation row Q312).
 */
class ValidateParityTest {
    @Test
    fun `validate matches parser-js source pointer severity`() = runTest(timeout = Duration.parse("10m")) {
        val dir = "${TestPaths.PARSER_ORACLE}/validate-goldens"
        val files = listFiles(dir).filter { it.endsWith(".json") }.sorted()
        assertEquals(CORPUS, files.size, "validate golden count")
        var passed = 0
        val failures = mutableListOf<String>()
        for (file in files) {
            val golden = Json.parseToJsonElement(readTextFile("$dir/$file")).jsonObject
            val origin = golden["origin"]?.jsonPrimitive?.content.orEmpty()
            val input = golden["input"]?.jsonPrimitive?.content
            val (text, uri) = if (input != null) {
                readTextFile("${TestPaths.ORACLE_ROOT}/$input").replace("\r\n", "\n") to fileUri("${TestPaths.ORACLE_ROOT}/$input")
            } else {
                golden["document"]!!.toString() to "memory://anonymous"
            }
            val diagnostics = try {
                AsyncApiParser.fromText(text, uri)
                    .withLoaders(InMemoryLoader(uri, text), FileLoader)
                    .validate()
                    .getDocument()
                    .parserDiagnostics
            } catch (error: Throwable) {
                failures += "$file threw ${error::class.simpleName}: ${error.message?.take(160)}"
                continue
            }
            val validation = diagnostics.filter { it.code in DocumentValidation.CODES }
            if (origin.endsWith("own/invalid-yaml.yaml") || file == "file-own-invalid-yaml-yaml.json") {
                val load = validation.singleOrNull()
                val ok = load != null &&
                    load.code == "parser" &&
                    (load.pointer ?: "") == "" &&
                    load.source == null &&
                    load.severity == AsyncApiDiagnosticSeverity.ERROR
                if (ok) passed++ else failures += "$file invalid-yaml: expected one parser load error at \"\", got ${validation.describe()}"
                continue
            }
            val expected = golden["diagnostics"]!!.jsonArray.map { it.jsonObject }.mapTo(linkedSetOf()) { row ->
                key(row["source"]?.jsonPrimitive?.content, row["pointer"]!!.jsonPrimitive.content, row["severity"]!!.jsonPrimitive.int)
            }
            val actual = validation.mapTo(linkedSetOf()) { diagnostic ->
                key(normalizeSource(diagnostic.source), diagnostic.pointer ?: "", severityNumber(diagnostic))
            }
            if (actual == expected) {
                passed++
            } else {
                val missing = (expected - actual).take(8)
                val extra = (actual - expected).take(8)
                failures += "$file missing=$missing extra=$extra"
            }
        }
        println("validate parity $passed/${files.size}")
        if (failures.isNotEmpty()) fail(failures.take(25).joinToString("\n"))
        assertEquals(files.size, passed)
    }

    @Test
    fun `large document timing`() = runTest(timeout = Duration.parse("10m")) {
        val schema = SpecSchemaValidator.schema("3.0.0", resolved = true)
        for (channels in listOf(100, 1000)) {
            val doc = largeV3(channels, invalid = false)
            val bad = largeV3(channels, invalid = true)
            SpecSchemaValidator.isValid(schema, doc)
            val flag = measureTime { assertTrue(SpecSchemaValidator.isValid(schema, doc)) }
            val errors = measureTime { assertEquals(0, SpecSchemaValidator.validate(schema, doc).size) }
            var count = 0
            val invalidErrors = measureTime { count = SpecSchemaValidator.validate(schema, bad).size }
            val detailed = if (channels <= 100) {
                measureTime { SpecSchemaValidator.validate(schema, bad, detailed = true) }.toString()
            } else {
                "skipped"
            }
            println("== large v3 doc ($channels channels): flag $flag, errors $errors; invalid ($count): $invalidErrors, detailed $detailed")
        }
        val load = measureTime { SpecSchemaValidator.schema("2.6.0", resolved = false) }
        println("== schema load 2.6.0: $load")
    }

    private fun List<AsyncApiDiagnostic>.describe(): String =
        joinToString(prefix = "[", postfix = "]", limit = 8) { "${it.code}@${it.pointer}" }

    private fun severityNumber(diagnostic: AsyncApiDiagnostic): Int = when (diagnostic.severity) {
        AsyncApiDiagnosticSeverity.ERROR -> 0
        AsyncApiDiagnosticSeverity.WARNING -> 1
    }

    private fun key(source: String?, pointer: String, severity: Int) = "${normalizeSource(source)}|$pointer|$severity"

    private fun normalizeSource(source: String?): String {
        if (source.isNullOrEmpty()) return ""
        val repo = TestPaths.ORACLE_ROOT.replace('\\', '/')
        val path = source.replace('\\', '/')
        val prefix = if (repo.endsWith("/")) repo else "$repo/"
        return if (path.startsWith(prefix, ignoreCase = true)) path.substring(prefix.length) else path
    }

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
        const val CORPUS = 249
    }
}
