package com.asyncapi.kmp.tools.optimizer

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Upstream: packages/optimizer/test/errors.spec.ts
 *
 * Dropped: `throws OptimizerSerializationError when YAML serialization fails` (mocks `YAML.dump`).
 */
class ErrorsTest {

    @Test
    fun `getReport() returns an array of { type, elements } groups`() = runTest {
        val report = Optimizer(inputYAML).getReport()
        assertTrue(report.isNotEmpty())
        for (group in report) {
            assertTrue(group.type.isNotEmpty())
        }
        assertEquals(
            listOf("moveAllToComponents", "moveDuplicatesToComponents", "removeComponents", "reuseComponents").sorted(),
            report.map { it.type }.sorted(),
        )
    }

    @Test
    fun `throws OptimizerInputError when the input is neither an object nor a string`() {
        assertFailsWith<OptimizerInputError> { Optimizer(42) }
        val err: OptimizerError = assertFailsWith<OptimizerInputError> { Optimizer(true) }
        assertEquals(OptimizerErrorCode.INPUT_INVALID, err.code)
        assertTrue(err.message!!.contains("Unknown input"))
    }

    @Test
    fun `throws OptimizerParseError with diagnostics when the document cannot be parsed`() = runTest {
        val optimizer = Optimizer(mapOf("not" to "an AsyncAPI document"))
        val err = assertFailsWith<OptimizerParseError> { optimizer.getReport() }
        assertEquals(OptimizerErrorCode.DOCUMENT_PARSE_FAILED, err.code)
        assertNotNull(err.details)
    }

    @Test
    fun `throws OptimizerStateError when getOptimizedDocument() is called before getReport()`() {
        val optimizer = Optimizer(inputYAML)
        val err = assertFailsWith<OptimizerStateError> { optimizer.getOptimizedDocument() }
        assertEquals(OptimizerErrorCode.REPORT_NOT_GENERATED, err.code)
    }
}
