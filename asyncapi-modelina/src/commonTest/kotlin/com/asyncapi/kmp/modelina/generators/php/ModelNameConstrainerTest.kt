package com.asyncapi.kmp.modelina.generators.php

import com.asyncapi.kmp.modelina.constrain.ModelNameContext
import com.asyncapi.kmp.modelina.testing.MockFn
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// Port of test/generators/php/constrainer/ModelNameConstrainer.spec.ts (steps of the default data class).
// `should be able to overwrite one hook for PHP` (jest.spyOn on the defaults) -> the other defaults still apply.
class ModelNameConstrainerTest {
    private val defaults = PhpModelNameConstraints()

    @Test
    fun `should replace special characters with underscores`() =
        assertEquals("name_percent_dollar_test", defaults.noSpecialChar("name%\$test"))

    @Test
    fun `should handle number start characters`() = assertEquals("number_1Test", defaults.noNumberStartChar("1Test"))

    @Test
    fun `should handle empty value by default`() = assertEquals("empty", defaults.noEmptyValue(""))

    @Test
    fun `should convert to PascalCase by default`() = assertEquals("TestName", defaults.namingFormatter("test_name"))

    @Test
    fun `should handle reserved PHP keywords`() = assertEquals("reserved_return", defaults.noReservedKeywords("return"))

    @Test
    fun `Custom PHP constraints should be able to overwrite all hooks for PHP`() {
        val mocks = List(5) { MockFn() }
        val constrain = phpModelNameConstraint(
            PhpModelNameConstraints(
                namingFormatter = { mocks[0].record(it); "" },
                noSpecialChar = { mocks[1].record(it); "" },
                noNumberStartChar = { mocks[2].record(it); "" },
                noEmptyValue = { mocks[3].record(it); "" },
                noReservedKeywords = { mocks[4].record(it); "" },
            ),
        )
        constrain(ModelNameContext("", PhpOptions()))
        for (mock in mocks) assertTrue(mock.calls.isNotEmpty())
    }

    @Test
    fun `Custom PHP constraints should be able to overwrite one hook for PHP`() {
        val formatter = MockFn()
        val constrain = phpModelNameConstraint(PhpModelNameConstraints(namingFormatter = { formatter.record(it); "" }))
        assertEquals("", constrain(ModelNameContext("", PhpOptions())))
        // the default steps ran: empty name -> "empty" (reserved PHP keyword) -> "reserved_empty"
        formatter.assertCalledWith("reserved_empty")
    }
}
