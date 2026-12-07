package com.asyncapi.kmp.modelina.generators.cplusplus

import com.asyncapi.kmp.modelina.constrain.EnumKeyContext
import com.asyncapi.kmp.modelina.constrain.EnumValueContext
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumValueModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModelOptions
import com.asyncapi.kmp.modelina.metamodel.EnumModel
import com.asyncapi.kmp.modelina.metamodel.MetaModelOptions
import com.asyncapi.kmp.modelina.testing.MockFn
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// Port of test/generators/cplusplus/constrainer/EnumConstrainer.spec.ts.
// `should render unknown value` (JS `undefined`) -> JSON `null` renders as a quoted JSON string.
// `should be able to overwrite one hook for enum key` (jest.spyOn on the defaults) -> the other defaults still apply.
class EnumConstrainerTest {
    private val enumModel = EnumModel("test", null, MetaModelOptions(), mutableListOf())
    private val constrainedEnumModel = ConstrainedEnumModel("test", null, ConstrainedMetaModelOptions(), "", mutableListOf())
    private val options = CplusplusOptions()

    private fun key(enumKey: String, model: ConstrainedEnumModel = constrainedEnumModel) =
        CplusplusDefaultConstraints.enumKey(EnumKeyContext(enumKey, model, enumModel, options))

    private fun value(enumValue: Any?) =
        CplusplusDefaultConstraints.enumValue(EnumValueContext(enumValue, constrainedEnumModel, enumModel, options))

    @Test
    fun `enum keys should never render special chars`() = assertEquals("percent", key("%"))

    @Test
    fun `enum keys should not render number as start char`() = assertEquals("number_1", key("1"))

    @Test
    fun `enum keys should not contain duplicate keys`() {
        val model = ConstrainedEnumModel(
            "test", null, ConstrainedMetaModelOptions(), "", mutableListOf(ConstrainedEnumValueModel("EMPTY", "return", "return")),
        )
        assertEquals("empty", key("", model))
    }

    @Test
    fun `enum keys should never contain empty keys`() = assertEquals("empty", key(""))

    @Test
    fun `enum keys should use constant naming format`() =
        assertEquals("some_space_weird_value_exclamation_quotation_hash_2", key("some weird_value!\"#2"))

    @Test
    fun `enum keys should never render reserved keywords`() = assertEquals("reserved_return", key("return"))

    @Test
    fun `enum values should render string values`() = assertEquals("\"string value\"", value("string value"))

    @Test
    fun `enum values should render boolean values`() = assertEquals("\"true\"", value(true))

    @Test
    fun `enum values should render numbers`() = assertEquals(123L, value(123L))

    @Test
    fun `enum values should render object`() = assertEquals("\"{\\\"test\\\":\\\"test\\\"}\"", value(linkedMapOf("test" to "test")))

    @Test
    fun `enum values should render null as a quoted JSON string`() = assertEquals("\"null\"", value(null))

    @Test
    fun `custom constraints should be able to overwrite all hooks for enum key`() {
        val mocks = List(5) { MockFn() }
        val constrain = cplusplusEnumKeyConstraint(
            CplusplusEnumKeyConstraints(
                namingFormatter = { mocks[0].record(it); "" },
                noSpecialChar = { mocks[1].record(it); "" },
                noNumberStartChar = { mocks[2].record(it); "" },
                noEmptyValue = { mocks[3].record(it); "" },
                noReservedKeywords = { mocks[4].record(it); "" },
            ),
        )
        constrain(EnumKeyContext("", constrainedEnumModel, enumModel, options))
        for (mock in mocks) assertTrue(mock.calls.isNotEmpty())
    }

    @Test
    fun `custom constraints should be able to overwrite one hook for enum key`() {
        val formatter = MockFn()
        val constrain = cplusplusEnumKeyConstraint(CplusplusEnumKeyConstraints(namingFormatter = { formatter.record(it); "" }))
        assertEquals("", constrain(EnumKeyContext("", constrainedEnumModel, enumModel, options)))
        // the default steps ran: empty key -> "empty"
        formatter.assertCalledWith("empty")
    }
}
