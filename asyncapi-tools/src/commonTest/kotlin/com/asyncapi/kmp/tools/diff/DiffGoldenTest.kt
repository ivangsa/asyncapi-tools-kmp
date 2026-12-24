package com.asyncapi.kmp.tools.diff

import com.asyncapi.kmp.tools.testing.TestPaths
import com.asyncapi.kmp.tools.testing.listFiles
import com.asyncapi.kmp.tools.testing.readTextFile
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * testing/oracle/cli/goldens/diff: change list (stdout `changes`) and the exit code a CLI would use.
 * Breaking changes exit 17 unless the case passes `--no-error`.
 *
 * Upstream: `@asyncapi/diff` 0.6.1 via cli 6.3.1. The library itself does not exit.
 */
class DiffGoldenTest {
    @Test
    fun `change list for each diff golden`() = runTest {
        val names = listFiles("${TestPaths.CLI_GOLDENS}/diff").filter { it.endsWith(".json") }
        assertTrue(names.isNotEmpty(), "no diff goldens")
        for (name in names) {
            val golden = parseJson(readTextFile("${TestPaths.CLI_GOLDENS}/diff/$name")) as Map<*, *>
            val case = parseJson(readTextFile("${TestPaths.CLI_CASES}/diff/$name")) as Map<*, *>
            val fixtures = case["fixtures"] as List<*>
            val args = case["args"] as List<*>
            val first = parseSpecText(readTextFile("${TestPaths.ORACLE_ROOT}/${fixtures[0]}"))
            val second = parseSpecText(readTextFile("${TestPaths.ORACLE_ROOT}/${fixtures[1]}"))
            val result = diff(first, second)
            val stdout = parseJson(golden["stdout"] as String) as Map<*, *>
            assertStrict(stdout["changes"], result.documentMap()["changes"], name)
            val breaking = result.breaking().isNotEmpty()
            val noError = args.any { it == "--no-error" }
            val exit = if (breaking && !noError) 17 else 0
            assertEquals((golden["exitCode"] as Number).toInt(), exit, "$name exit")
        }
    }
}
