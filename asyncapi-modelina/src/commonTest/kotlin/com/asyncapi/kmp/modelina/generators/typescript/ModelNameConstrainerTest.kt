package com.asyncapi.kmp.modelina.generators.typescript

import com.asyncapi.kmp.modelina.constrain.ModelNameContext
import com.asyncapi.kmp.modelina.testing.MockFn
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// Port of test/generators/typescript/constrainer/ModelNameConstrainer.spec.ts.
// `should be able to overwrite one hooks` (jest.spyOn on the defaults) -> the other defaults still apply.
class ModelNameConstrainerTest {
    private fun name(modelName: String, options: TypeScriptOptions = TypeScriptOptions()) =
        TypeScriptDefaultConstraints.modelName(ModelNameContext(modelName, options))

    @Test
    fun `should never render special chars`() = assertEquals("Percent", name("%"))

    @Test
    fun `should never render number as start char`() = assertEquals("Number_1", name("1"))

    @Test
    fun `should never contain empty name`() = assertEquals("Empty", name(""))

    @Test
    fun `should use constant naming format`() =
        assertEquals("SomeWeirdValueExclamationQuotationHash_2", name("some weird_value!\"#2"))

    @Test
    fun `should never render reserved keywords`() = assertEquals("ReservedReturn", name("return"))

    @Test
    fun `should never render reserved JS keywords by default`() = assertEquals("ReservedLocation", name("location"))

    @Test
    fun `renders JS keywords when useJavascriptReservedKeywords is off`() =
        assertEquals("Location", name("location", TypeScriptOptions(useJavascriptReservedKeywords = false)))

    @Test
    fun `custom constraints should be able to overwrite all hooks`() {
        val mocks = List(5) { MockFn() }
        val constrain = typeScriptModelNameConstraint(
            TsModelNameConstraints(
                namingFormatter = { mocks[0].record(it); "" },
                noSpecialChar = { mocks[1].record(it); "" },
                noNumberStartChar = { mocks[2].record(it); "" },
                noEmptyValue = { mocks[3].record(it); "" },
                noReservedKeywords = { v, _ -> mocks[4].record(v); "" },
            ),
        )
        constrain(ModelNameContext("", TypeScriptOptions()))
        for (mock in mocks) assertTrue(mock.calls.isNotEmpty())
    }

    @Test
    fun `custom constraints should be able to overwrite one hooks`() {
        val formatter = MockFn()
        val constrain = typeScriptModelNameConstraint(TsModelNameConstraints(namingFormatter = { formatter.record(it); "" }))
        assertEquals("", constrain(ModelNameContext("", TypeScriptOptions())))
        formatter.assertCalledWith("empty")
    }
}
