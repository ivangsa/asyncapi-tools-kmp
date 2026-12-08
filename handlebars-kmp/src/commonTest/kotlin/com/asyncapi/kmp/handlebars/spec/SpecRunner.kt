package com.asyncapi.kmp.handlebars.spec

import com.asyncapi.kmp.handlebars.HandlebarsEngine
import com.asyncapi.kmp.handlebars.testing.TestPaths
import com.asyncapi.kmp.handlebars.testing.platformName
import com.asyncapi.kmp.handlebars.testing.writeTextFile

internal enum class Outcome { PASS, FAIL, SKIP, EXCLUDED }

internal class SpecResult(val id: String, val outcome: Outcome, val detail: String = "")

/** One handlebars.js `expectTemplate(...)` call (fixture of tools/extract-specs.mjs) or one mustache spec test. */
internal class SpecCase(
    val id: String,
    val template: String,
    val input: Any?,
    val helpers: Map<String, Any?> = emptyMap(),
    val partials: Map<String, Any?> = emptyMap(),
    val compileOptions: Map<String, Any?> = emptyMap(),
    val runtimeOptions: Map<String, Any?> = emptyMap(),
    val expectedOutput: String? = null,
    /** Non-null for `toThrow(type, message)` cases: message matcher (`String` = contains, `Regex`) or `Unit` = any. */
    val expectedThrow: Any? = null,
    /** Paths that carried JS functions in the fixture. [JsFixtures] binds them; an unbound one is a FAIL. */
    val needsJs: List<String> = emptyList(),
    /** Set when the case must not run. Reported as EXCLUDED. Prefer [exclusionReason]. */
    val skip: String? = null,
)

/**
 * Runs [SpecCase]s against [HandlebarsEngine]. PASS if the output matches (or the expected error is thrown).
 * EXCLUDED when [exclusionReason] (or [SpecCase.skip]) says the case is out of scope. FAIL otherwise,
 * including a fixture function [JsFixtures] does not know.
 */
internal class SpecRunner(private val engine: HandlebarsEngine = HandlebarsEngine()) {
    fun run(case: SpecCase): SpecResult {
        exclusionReason(case)?.let { return SpecResult(case.id, Outcome.EXCLUDED, it) }
        case.skip?.let { return SpecResult(case.id, Outcome.EXCLUDED, it) }
        val bound = try {
            bindCase(case)
        } catch (e: SpecBindException) {
            return SpecResult(case.id, Outcome.FAIL, e.message ?: "unbound fixture")
        }
        return try {
            val out = engine.render(
                case.template,
                bound.input,
                bound.helpers,
                bound.partials,
                bound.compileOptions,
                bound.runtimeOptions,
            )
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
            appendLine(
                "$suite ($platformName): PASS ${c[Outcome.PASS] ?: 0}, FAIL ${c[Outcome.FAIL] ?: 0}, " +
                    "EXCLUDED ${c[Outcome.EXCLUDED] ?: 0}, SKIP ${c[Outcome.SKIP] ?: 0}, total ${results.size}",
            )
            for ((file, rows) in results.groupBy { it.id.substringBefore(' ') }) {
                val n = rows.groupingBy { it.outcome }.eachCount()
                appendLine(
                    "  $file: PASS ${n[Outcome.PASS] ?: 0}, EXCLUDED ${n[Outcome.EXCLUDED] ?: 0}, " +
                        "FAIL ${n[Outcome.FAIL] ?: 0}, SKIP ${n[Outcome.SKIP] ?: 0}",
                )
            }
            appendLine()
            for (r in results) if (r.outcome == Outcome.EXCLUDED) appendLine("EXCLUDED ${r.id}: ${r.detail}")
            for (r in results) if (r.outcome == Outcome.SKIP) appendLine("SKIP ${r.id}: ${r.detail}")
            for (r in results) if (r.outcome == Outcome.FAIL) appendLine("FAIL ${r.id}: ${r.detail}")
        }

        /** Runs [cases] whose id starts with [TestPaths.SPEC_FILTER], writes `<REPORT_DIR>/<suite>-<platform>.txt`. */
        fun runSuite(suite: String, cases: List<SpecCase>, strict: Boolean = TestPaths.SPEC_STRICT): List<SpecResult> {
            val runner = SpecRunner()
            val results = cases.filter { it.id.startsWith(TestPaths.SPEC_FILTER) }.map(runner::run)
            val text = report(suite, results)
            val file = "${TestPaths.REPORT_DIR}/$suite-$platformName.txt"
            writeTextFile(file, text)
            println(
                text.lineSequence()
                    .takeWhile { !it.startsWith("EXCLUDED ") && !it.startsWith("SKIP ") && !it.startsWith("FAIL ") }
                    .joinToString("\n"),
            )
            println("$suite report: $file")
            if (strict) kotlin.test.assertEquals(0, results.count { it.outcome == Outcome.FAIL }, "$suite FAILs, see $file")
            return results
        }
    }
}
