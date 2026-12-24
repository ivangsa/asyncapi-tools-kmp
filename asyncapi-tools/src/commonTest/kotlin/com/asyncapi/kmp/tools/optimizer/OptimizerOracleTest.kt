package com.asyncapi.kmp.tools.optimizer

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Optimizer vs `testing/oracle/cli/goldens/optimize` (D31): the optimized document equals the golden as a value,
 * key order included. Cases run with the CLI defaults (all four rules, schemas optimized).
 */
class OptimizerOracleTest {
    @Test
    fun `optimize oracle cases equal their goldens as a value including key order`() = runTest {
        val cases = listFiles("${TestPaths.CLI_ORACLE}/cases/optimize").filter { it.endsWith(".json") }
        assertTrue(cases.isNotEmpty(), "no optimize oracle cases")
        for (name in cases) {
            val case = Json.parseToJsonElement(readTextFile("${TestPaths.CLI_ORACLE}/cases/optimize/$name")).jsonObject
            val args = case["args"]!!.jsonArray.map { it.jsonPrimitive.content }
            val flags = args.filter { it.startsWith("-") }.toSet()
            assertTrue(flags.all { it == "--no-tty" || it == "--json" }, "$name: unsupported flags $flags")
            val fixture = case["fixtures"]!!.jsonArray.first().jsonPrimitive.content
            val golden = Json.parseToJsonElement(readTextFile("${TestPaths.CLI_ORACLE}/goldens/optimize/$name")).jsonObject
            assertEquals(0, golden["exitCode"]!!.jsonPrimitive.content.toInt(), name)

            val expected: Map<String, Any?> = if (golden["json"] != null) {
                @Suppress("UNCHECKED_CAST")
                golden["json"]!!.jsonObject["data"]!!.jsonObject["document"]!!.toPlain() as Map<String, Any?>
            } else {
                val stdout = golden["stdout"]!!.jsonPrimitive.content
                parseDocument(stdout.substringAfter("\n\n"))
            }

            val optimizer = Optimizer(readTextFile("${TestPaths.ORACLE_ROOT}/$fixture"))
            optimizer.getReport()
            val actual = optimizer.getOptimizedDocumentMap(
                OptimizerOptions(rules = OptimizerRules(moveDuplicatesToComponents = true)),
            )
            assertValueEquals(expected, actual, "$name:$")
        }
    }
}

private fun JsonElement.toPlain(): Any? = when (this) {
    JsonNull -> null
    is JsonObject -> LinkedHashMap<String, Any?>().also { m -> forEach { (k, v) -> m[k] = v.toPlain() } }
    is JsonArray -> map { it.toPlain() }
    is JsonPrimitive -> when {
        isString -> content
        booleanOrNull != null -> booleanOrNull
        content.none { it == '.' || it == 'e' || it == 'E' } -> content.toLongOrNull() ?: content.toDouble()
        else -> content.toDouble()
    }
}
