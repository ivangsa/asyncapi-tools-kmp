package com.asyncapi.kmp.modelina.generators.javascript

import com.asyncapi.kmp.modelina.constrain.ModelNameContext
import com.asyncapi.kmp.modelina.testing.MockFn
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// Port of test/generators/javascript/constrainer/ModelNameConstrainer.spec.ts.
// `should be able to overwrite one hooks` (jest.spyOn on the defaults) -> the other defaults still apply.
class ModelNameConstrainerTest {
    private fun name(modelName: String) = JavaScriptDefaultConstraints.modelName(ModelNameContext(modelName, JavaScriptOptions()))

    @Test
    fun `should never render special chars`() = assertEquals("Percent", name("%"))

    @Test
    fun `should never render number as start char`() = assertEquals("Number_1", name("1"))

    @Test
    fun `should never contain empty name`() = assertEquals("Empty", name(""))

    @Test
    fun `should use pascal naming format`() =
        assertEquals("SomeWeirdValueExclamationQuotationHash_2", name("some weird_value!\"#2"))

    @Test
    fun `should never render reserved keywords`() = assertEquals("ReservedReturn", name("return"))

    @Test
    fun `custom constraints should be able to overwrite all hooks`() {
        val mocks = List(5) { MockFn() }
        val constrain = javaScriptModelNameConstraint(
            JsModelNameConstraints(
                namingFormatter = { mocks[0].record(it); "" },
                noSpecialChar = { mocks[1].record(it); "" },
                noNumberStartChar = { mocks[2].record(it); "" },
                noEmptyValue = { mocks[3].record(it); "" },
                noReservedKeywords = { mocks[4].record(it); "" },
            ),
        )
        constrain(ModelNameContext("", JavaScriptOptions()))
        for (mock in mocks) assertTrue(mock.calls.isNotEmpty())
    }

    @Test
    fun `custom constraints should be able to overwrite one hooks`() {
        val formatter = MockFn()
        val constrain = javaScriptModelNameConstraint(JsModelNameConstraints(namingFormatter = { formatter.record(it); "" }))
        assertEquals("", constrain(ModelNameContext("", JavaScriptOptions())))
        formatter.assertCalledWith("empty")
    }
}
