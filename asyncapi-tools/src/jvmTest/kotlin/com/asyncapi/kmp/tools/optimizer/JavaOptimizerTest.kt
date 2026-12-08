package com.asyncapi.kmp.tools.optimizer

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class JavaOptimizerTest {
    @Test
    fun blockingReportAndOptimizedDocument() {
        val optimizer = JavaOptimizer(asyncapiYAMLWithoutComponents)
        val report = optimizer.getReport()
        assertTrue(report.isNotEmpty())
        val map = optimizer.getOptimizedDocumentMap()
        assertTrue("components" in map)
        assertTrue(optimizer.getOptimizedDocument().startsWith("asyncapi:"))
    }

    @Test
    fun blockingGetReportRejectsInvalidDocument() {
        val error = runCatching { JavaOptimizer("foo: bar").getReport() }.exceptionOrNull()
        assertEquals(OptimizerParseError::class, error!!::class)
    }
}
