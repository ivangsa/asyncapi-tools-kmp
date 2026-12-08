package com.asyncapi.kmp.tools.optimizer

import kotlinx.coroutines.test.runTest
import kotlin.test.Test

/**
 * Upstream: packages/optimizer/test/Optimizer.spec.ts
 *
 * Dropped: none from this file. YAML/JSON compared as values (key order included), not byte-exact text.
 * Test names shorten the upstream titles (inner backticks are invalid in Kotlin identifiers);
 * each case is the same 12 combinations of YAML/JSON in, YAML/JSON out, moveAll, moveDup, schema.
 */
class OptimizerTest {

    @Test
    fun `YAML in, moveAll false, moveDup true, schema false`() =
        runCase(inputYAML, Output.YAML, moveAll = false, moveDup = true, schema = false, outputYAML_mATCFalse_mDTCTrue_schemaFalse)

    @Test
    fun `JSON in, moveAll false, moveDup true, schema false`() =
        runCase(inputJSON, Output.YAML, moveAll = false, moveDup = true, schema = false, outputYAML_mATCFalse_mDTCTrue_schemaFalse)

    @Test
    fun `JSON out, moveAll false, moveDup true, schema false`() =
        runCase(inputYAML, Output.JSON, moveAll = false, moveDup = true, schema = false, outputYAML_mATCFalse_mDTCTrue_schemaFalse)

    @Test
    fun `YAML in, moveAll true, moveDup false, schema false`() =
        runCase(inputYAML, Output.YAML, moveAll = true, moveDup = false, schema = false, outputYAML_mATCTrue_mDTCFalse_schemaFalse)

    @Test
    fun `JSON in, moveAll true, moveDup false, schema false`() =
        runCase(inputJSON, Output.YAML, moveAll = true, moveDup = false, schema = false, outputYAML_mATCTrue_mDTCFalse_schemaFalse)

    @Test
    fun `JSON out, moveAll true, moveDup false, schema false`() =
        runCase(inputYAML, Output.JSON, moveAll = true, moveDup = false, schema = false, outputYAML_mATCTrue_mDTCFalse_schemaFalse)

    @Test
    fun `YAML in, moveAll false, moveDup true, schema true`() =
        runCase(inputYAML, Output.YAML, moveAll = false, moveDup = true, schema = true, outputYAML_mATCFalse_mDTCTrue_schemaTrue)

    @Test
    fun `JSON in, moveAll false, moveDup true, schema true`() =
        runCase(inputJSON, Output.YAML, moveAll = false, moveDup = true, schema = true, outputYAML_mATCFalse_mDTCTrue_schemaTrue)

    @Test
    fun `JSON out, moveAll false, moveDup true, schema true`() =
        runCase(inputYAML, Output.JSON, moveAll = false, moveDup = true, schema = true, outputYAML_mATCFalse_mDTCTrue_schemaTrue)

    @Test
    fun `YAML in, moveAll true, moveDup false, schema true`() =
        runCase(inputYAML, Output.YAML, moveAll = true, moveDup = false, schema = true, outputYAML_mATCTrue_mDTCFalse_schemaTrue)

    @Test
    fun `JSON in, moveAll true, moveDup false, schema true`() =
        runCase(inputJSON, Output.YAML, moveAll = true, moveDup = false, schema = true, outputYAML_mATCTrue_mDTCFalse_schemaTrue)

    @Test
    fun `JSON out, moveAll true, moveDup false, schema true`() =
        runCase(inputYAML, Output.JSON, moveAll = true, moveDup = false, schema = true, outputYAML_mATCTrue_mDTCFalse_schemaTrue)

    private fun runCase(
        input: String,
        output: Output,
        moveAll: Boolean,
        moveDup: Boolean,
        schema: Boolean,
        expectedYaml: String,
    ) = runTest {
        val optimizer = Optimizer(input)
        optimizer.getReport()
        val options = OptimizerOptions(
            rules = defaultRules(moveAll, moveDup),
            output = output,
            disableOptimizationFor = DisableOptimizationFor(schema = schema),
        )
        val actual = optimizer.getOptimizedDocumentMap(options)
        assertValueEquals(parseDocument(expectedYaml), actual)
        val text = optimizer.getOptimizedDocument(options)
        assertValueEquals(parseDocument(if (output == Output.JSON) text else expectedYaml), actual)
        if (output == Output.JSON) {
            assertValueEquals(parseDocument(expectedYaml), parseDocument(text))
        }
    }
}
