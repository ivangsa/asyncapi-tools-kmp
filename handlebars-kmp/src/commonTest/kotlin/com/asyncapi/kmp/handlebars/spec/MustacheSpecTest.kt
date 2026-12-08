package com.asyncapi.kmp.handlebars.spec

import com.asyncapi.kmp.handlebars.testing.TestPaths
import com.asyncapi.kmp.handlebars.testing.fileExists
import com.asyncapi.kmp.handlebars.testing.listFiles
import com.asyncapi.kmp.handlebars.testing.parseJson
import com.asyncapi.kmp.handlebars.testing.readTextFile
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Mustache spec (JSON files under `specs`, data-driven), run like handlebars.js `spec/spec.js`: `compat: true`, same skips
 * (`~lambdas`, partials `Failed Lookup` / `Standalone Indentation`, set-delimiter `{{=` templates).
 * Off by default until H.005: `./gradlew :handlebars-kmp:jvmTest -Phandlebars.spec --tests '*MustacheSpecTest*'`.
 * Needs `sh porting/tools/fetch-upstream.sh` (or `UPSTREAM_DIR=<checkout>/.upstream`).
 * Report: `handlebars-kmp/build/handlebars-spec/mustache-<platform>.txt`.
 */
class MustacheSpecTest {
    @Test
    fun mustacheSpec() {
        if (!TestPaths.SPEC_ENABLED) {
            println("mustache spec skipped (enable with -Phandlebars.spec, see MustacheSpecTest KDoc)")
            return
        }
        assertTrue(fileExists("${TestPaths.MUSTACHE_DIR}/specs/interpolation.json"), "mustache spec missing at ${TestPaths.MUSTACHE_DIR}: run sh porting/tools/fetch-upstream.sh")
        SpecRunner.runSuite("mustache", loadCases())
    }

    @Suppress("UNCHECKED_CAST")
    private fun loadCases(): List<SpecCase> =
        listFiles("${TestPaths.MUSTACHE_DIR}/specs").filter { it.endsWith(".json") }.flatMap { file ->
            val doc = parseJson(readTextFile("${TestPaths.MUSTACHE_DIR}/specs/$file")) as Map<String, Any?>
            (doc["tests"] as List<Map<String, Any?>>).map { t ->
                val name = t["name"] as String
                val template = t["template"] as String
                val partials = (t["partials"] as? Map<String, Any?> ?: emptyMap()).mapValues { it.value as String }
                val skip = when {
                    file == "~lambdas.json" -> "lambdas need JS (upstream skips: deviates from optional lambda spec)"
                    file == "partials.json" && name == "Failed Lookup" -> "upstream throws on missing partials"
                    file == "partials.json" && name == "Standalone Indentation" -> "upstream nests whole partial response"
                    "{{=" in template || partials.values.any { "{{=" in it } -> "set-delimiter tags unsupported upstream"
                    else -> null
                }
                SpecCase(
                    id = "$file - $name",
                    template = template,
                    input = t["data"],
                    partials = partials,
                    compileOptions = mapOf("compat" to true),
                    expectedOutput = t["expected"] as String,
                    skip = skip,
                )
            }
        }
}
