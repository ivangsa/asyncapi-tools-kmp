package com.asyncapi.kmp.cli.errors

import com.asyncapi.kmp.engine.errors.ApplicationError
import com.asyncapi.kmp.engine.errors.CliErrorCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CliErrorCodeTest {
    @Test
    fun `same codes and exit codes as upstream error-codes ts`() {
        assertEquals(84, CliErrorCode.entries.size)
        val spot = mapOf(
            "INTERNAL_ERROR" to 1, "DOCUMENT_PARSE_FAILED" to 10, "SCHEMA_VALIDATION_FAILED" to 11,
            "REFERENCE_RESOLUTION_FAILED" to 12, "BREAKING_CHANGES_DETECTED" to 17, "MODEL_GENERATION_FAILED" to 21,
            "FILE_NOT_FOUND" to 30, "SPEC_FILE_NOT_FOUND" to 30, "URL_FETCH_FAILED" to 40, "CLI_ARGUMENT_REQUIRED" to 50,
            "CLI_FLAG_INVALID" to 51, "CLI_FLAG_VALUE_INVALID" to 51, "CLI_OPTIONS_CONFLICT" to 52,
            "CONTEXT_NOT_FOUND" to 55, "STUDIO_INSTALL_DECLINED" to 59, "SERVER_PORT_IN_USE" to 60,
            "DEPENDENCY_ERROR" to 90, "INTERNAL_CONFIGURATION_ERROR" to 92, "COMMAND_NOT_FOUND" to 127, "INTERRUPTED" to 130,
        )
        for ((name, exit) in spot) assertEquals(exit, CliErrorCode.valueOf(name).exitCode, name)
        val ranges = listOf(1..1, 10..17, 20..27, 30..37, 40..46, 50..59, 60..65, 90..92, 127..127, 130..130)
        for (c in CliErrorCode.entries) assertTrue(ranges.any { c.exitCode in it }, c.name)
    }

    @Test
    fun `application error exit code comes from its code`() {
        assertEquals(53, ApplicationError(CliErrorCode.CONTEXT_FILE_NOT_FOUND, "x").exitCode)
    }
}
