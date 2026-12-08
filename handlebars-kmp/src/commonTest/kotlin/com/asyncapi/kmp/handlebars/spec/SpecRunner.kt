package com.asyncapi.kmp.handlebars.spec

import com.asyncapi.kmp.handlebars.HandlebarsEngine
import com.asyncapi.kmp.handlebars.testing.TestPaths
import com.asyncapi.kmp.handlebars.testing.platformName
import com.asyncapi.kmp.handlebars.testing.writeTextFile

internal enum class Outcome { PASS, FAIL, SKIP }

internal class SpecResult(val id: String, val outcome: Outcome, val detail: String = "")

/** One handlebars.js `expectTemplate(...)` call (fixture of tools/extract-specs.mjs) or one mustache spec test. */
internal class SpecCase(
    val id: String,
    val template: String,
    val input: Any?,
    val helpers: Map<String, Any?> = emptyMap(),
    val partials: Map<String, String> = emptyMap(),
    val compileOptions: Map<String, Any?> = emptyMap(),
    val runtimeOptions: Map<String, Any?> = emptyMap(),
    val expectedOutput: String? = null,
    /** Non-null for `toThrow(type, message)` cases: message matcher (`String` = contains, `Regex`) or `Unit` = any. */
    val expectedThrow: Any? = null,
    /** Reasons this case needs JS functions/instances (helpers, decorators, inputs): see [JsHelperRegistry]. */
    val needsJs: List<String> = emptyList(),
    /** Set when the case must not run (upstream skips); the runner reports SKIP with this reason. */
    val skip: String? = null,
)

/**
 * Runs [SpecCase]s against [HandlebarsEngine]. A case is PASS if the output equals the expectation (or the expected
 * error is thrown), FAIL otherwise (a `NotImplementedError` from the stub engine is always FAIL), SKIP if [SpecCase.skip]
 * is set or it needs JS helpers that [JsHelperRegistry] does not provide.
 */
internal class SpecRunner(private val engine: HandlebarsEngine = HandlebarsEngine()) {
    fun run(case: SpecCase): SpecResult {
        case.skip?.let { return SpecResult(case.id, Outcome.SKIP, it) }
        var helpers = case.helpers
        if (case.needsJs.isNotEmpty()) {
            val provided = JsHelperRegistry.helpersFor(case.id)
                ?: return SpecResult(case.id, Outcome.SKIP, "needs JS: ${case.needsJs.first()}")
            helpers = provided
        }
        return try {
            val out = engine.render(case.template, case.input, helpers, case.partials, case.compileOptions, case.runtimeOptions)
            when {
                case.expectedThrow != null -> SpecResult(case.id, Outcome.FAIL, "expected an error, got '$out'")
                out == case.expectedOutput -> SpecResult(case.id, Outcome.PASS)
                else -> SpecResult(case.id, Outcome.FAIL, "expected '${case.expectedOutput}', got '$out'")
            }
        } catch (e: NotImplementedError) {
            SpecResult(case.id, Outcome.FAIL, "not implemented: ${e.message}")
        } catch (e: Throwable) {
            val m = e.message ?: ""
            when (val t = case.expectedThrow) {
                null -> SpecResult(case.id, Outcome.FAIL, "threw ${e::class.simpleName}: $m")
                is String -> if (m.contains(t)) SpecResult(case.id, Outcome.PASS) else SpecResult(case.id, Outcome.FAIL, "error '$m' lacks '$t'")
                is Regex -> if (t.containsMatchIn(m)) SpecResult(case.id, Outcome.PASS) else SpecResult(case.id, Outcome.FAIL, "error '$m' !~ $t")
                else -> SpecResult(case.id, Outcome.PASS)
            }
        }
    }

    companion object {
        fun report(suite: String, results: List<SpecResult>): String = buildString {
            val c = results.groupingBy { it.outcome }.eachCount()
            appendLine("$suite ($platformName): PASS ${c[Outcome.PASS] ?: 0}, FAIL ${c[Outcome.FAIL] ?: 0}, SKIP ${c[Outcome.SKIP] ?: 0}, total ${results.size}")
            for (r in results) if (r.outcome == Outcome.SKIP) appendLine("SKIP ${r.id}: ${r.detail}")
            for (r in results) if (r.outcome == Outcome.FAIL) appendLine("FAIL ${r.id}: ${r.detail}")
        }

        /** Runs [cases] whose id starts with [TestPaths.SPEC_FILTER], writes `<REPORT_DIR>/<suite>-<platform>.txt`. */
        fun runSuite(suite: String, cases: List<SpecCase>, strict: Boolean = TestPaths.SPEC_STRICT): List<SpecResult> {
            val runner = SpecRunner()
            val results = cases.filter { it.id.startsWith(TestPaths.SPEC_FILTER) }.map(runner::run)
            val report = report(suite, results)
            val file = "${TestPaths.REPORT_DIR}/$suite-$platformName.txt"
            writeTextFile(file, report)
            println(report.lineSequence().takeWhile { !it.startsWith("SKIP ") && !it.startsWith("FAIL ") }.joinToString("\n"))
            println("$suite report: $file")
            if (strict) kotlin.test.assertEquals(0, results.count { it.outcome == Outcome.FAIL }, "$suite FAILs, see $file")
            return results
        }
    }
}

/**
 * Kotlin-side helpers for fixture cases that need JS functions (`needsJs`), keyed by case id
 * (`<file> > <describe path> > <it name> #<n>`, see the JSON files in spec-fixtures). Empty until later H tasks;
 * the cases to cover are listed in `spec-fixtures/stats.json` (`needsJs`).
 */
internal object JsHelperRegistry {
    private val registry: Map<String, Map<String, Any?>> = emptyMap()

    fun helpersFor(caseId: String): Map<String, Any?>? = registry[caseId]
}
