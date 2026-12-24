package com.asyncapi.kmp.handlebars.spec

import com.asyncapi.kmp.handlebars.testing.TestPaths
import com.asyncapi.kmp.handlebars.testing.fileExists
import com.asyncapi.kmp.handlebars.testing.listFiles
import com.asyncapi.kmp.handlebars.testing.parseJson
import com.asyncapi.kmp.handlebars.testing.readTextFile
import kotlin.test.Test

/**
 * Mustache spec (JSON files under `specs`), run like handlebars.js `spec/spec.js`: `compat: true`.
 * Out-of-scope cases are listed in [exclusionReason] (lambdas, `{{=`, `{{>*`, `{{$`, two partials).
 * On by default (H.005). If the checkout is missing, this test skips: CI does not need `.upstream`.
 * `sh docs/porting/tools/fetch-upstream.sh` or `UPSTREAM_DIR=<checkout>/.upstream`.
 * Report: `handlebars-kmp/build/handlebars-spec/mustache-<platform>.txt`.
 */
class MustacheSpecTest {
    @Test
    fun mustacheSpec() {
        if (!TestPaths.SPEC_ENABLED) {
            println("mustache spec skipped (-Phandlebars.spec=false)")
            return
        }
        val spec = "${TestPaths.MUSTACHE_DIR}/specs/interpolation.json"
        if (!fileExists(spec)) {
            println(
                "mustache spec skipped: checkout missing at ${TestPaths.MUSTACHE_DIR} " +
                    "(sh docs/porting/tools/fetch-upstream.sh, or set UPSTREAM_DIR)",
            )
            return
        }
        SpecRunner.runSuite("mustache", loadCases())
    }

    @Suppress("UNCHECKED_CAST")
    private fun loadCases(): List<SpecCase> =
        listFiles("${TestPaths.MUSTACHE_DIR}/specs").filter { it.endsWith(".json") }.flatMap { file ->
            val doc = parseJson(readTextFile("${TestPaths.MUSTACHE_DIR}/specs/$file")) as Map<String, Any?>
            (doc["tests"] as List<Map<String, Any?>>).map { t ->
                val name = t["name"] as String
                val template = t["template"] as String
                val rawPartials = t["partials"] as? Map<*, *> ?: emptyMap<String, Any?>()
                val partials = LinkedHashMap<String, Any?>()
                for ((key, value) in rawPartials) if (key is String) partials[key] = value
                SpecCase(
                    id = "$file - $name",
                    template = template,
                    input = t["data"],
                    partials = partials,
                    compileOptions = mapOf("compat" to true),
                    expectedOutput = t["expected"] as String,
                )
            }
        }
}
