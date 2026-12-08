package com.asyncapi.kmp.handlebars.spec

import com.asyncapi.kmp.handlebars.testing.TestPaths
import com.asyncapi.kmp.handlebars.testing.listFiles
import com.asyncapi.kmp.handlebars.testing.parseJson
import com.asyncapi.kmp.handlebars.testing.readTextFile
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * handlebars.js spec JS files as JSON fixtures (`spec-fixtures/`, regenerate with
 * `node handlebars-kmp/tools/extract-specs.mjs`). Off by default until H.005:
 * `./gradlew :handlebars-kmp:jvmTest -Phandlebars.spec [-Phandlebars.spec.filter=basic.js] [-Phandlebars.spec.strict] --tests '*HandlebarsSpecTest*'`
 * (`jsNodeTest` for JS). Report: `handlebars-kmp/build/handlebars-spec/handlebars-js-<platform>.txt`.
 */
class HandlebarsSpecTest {
    @Test
    fun fixturesAreWellFormed() {
        val files = listFiles(TestPaths.SPEC_FIXTURES).filter { it.endsWith(".json") && it != "stats.json" }
        assertTrue(files.isNotEmpty(), "no fixtures in ${TestPaths.SPEC_FIXTURES}")
        val cases = loadCases()
        assertTrue(cases.size > 100, "too few cases: ${cases.size}")
        assertTrue(cases.map { it.id }.toSet().size == cases.size, "duplicate case ids")
    }

    @Test
    fun handlebarsJsSpecs() {
        if (!TestPaths.SPEC_ENABLED) {
            println("handlebars.js specs skipped (enable with -Phandlebars.spec, see HandlebarsSpecTest KDoc)")
            return
        }
        SpecRunner.runSuite("handlebars-js", loadCases())
    }

    @Suppress("UNCHECKED_CAST")
    private fun loadCases(): List<SpecCase> =
        listFiles(TestPaths.SPEC_FIXTURES).filter { it.endsWith(".json") && it != "stats.json" }.flatMap { name ->
            val doc = parseJson(readTextFile("${TestPaths.SPEC_FIXTURES}/$name")) as Map<String, Any?>
            (doc["cases"] as List<Map<String, Any?>>).map { c ->
                val expect = c["expect"] as Map<String, Any?>
                val thrown = expect["throws"] as Map<String, Any?>?
                SpecCase(
                    id = c["id"] as String,
                    template = c["template"] as String,
                    input = c["input"],
                    helpers = c["helpers"] as Map<String, Any?>,
                    partials = (c["partials"] as Map<String, Any?>).mapValues { it.value as? String ?: "" },
                    compileOptions = c["compileOptions"] as? Map<String, Any?> ?: emptyMap(),
                    runtimeOptions = c["runtimeOptions"] as? Map<String, Any?> ?: emptyMap(),
                    expectedOutput = expect["output"] as String?,
                    expectedThrow = thrown?.let { matcher(it["message"]) },
                    needsJs = c["needsJs"] as? List<String> ?: emptyList(),
                )
            }
        }

    @Suppress("UNCHECKED_CAST")
    private fun matcher(m: Any?): Any = when (m) {
        null -> Unit
        is String -> m
        is Map<*, *> -> Regex((m as Map<String, Any?>)["\$regex"] as String)
        else -> Unit
    }
}
