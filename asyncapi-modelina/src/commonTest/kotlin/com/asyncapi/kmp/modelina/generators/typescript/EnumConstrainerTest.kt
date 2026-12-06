package com.asyncapi.kmp.modelina.generators.typescript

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

// Port of test/generators/typescript/constrainer/EnumConstrainer.spec.ts.
// `should render unknown value` (JS `undefined`) -> JSON `null` renders as quoted JSON.
// `should be able to overwrite one hooks` (jest.spyOn on the defaults) -> the other defaults still apply.
class EnumConstrainerTest {
    private val enumModel = EnumModel("test", null, MetaModelOptions(), mutableListOf())
    private val constrainedEnumModel = ConstrainedEnumModel("test", null, ConstrainedMetaModelOptions(), "", mutableListOf())
    private val options = TypeScriptOptions()

    private fun key(enumKey: String, model: ConstrainedEnumModel = constrainedEnumModel) =
        TypeScriptDefaultConstraints.enumKey(EnumKeyContext(enumKey, model, enumModel, options))

    private fun value(enumValue: Any?) =
        TypeScriptDefaultConstraints.enumValue(EnumValueContext(enumValue, constrainedEnumModel, enumModel, options))

    @Test
    fun `enum keys should never render special chars`() = assertEquals("PERCENT", key("%"))

    @Test
    fun `enum keys should not render number as start char`() = assertEquals("NUMBER_1", key("1"))

    @Test
    fun `enum keys should not contain duplicate keys`() {
        val model = ConstrainedEnumModel(
            "test", null, ConstrainedMetaModelOptions(), "", mutableListOf(ConstrainedEnumValueModel("EMPTY", "return", "return")),
        )
        assertEquals("RESERVED_EMPTY", key("", model))
    }

    @Test
    fun `enum keys should never contain empty keys`() = assertEquals("EMPTY", key(""))

    @Test
    fun `enum keys should use constant naming format`() =
        assertEquals("SOME_SPACE_WEIRD_VALUE_EXCLAMATION_QUOTATION_HASH_2", key("some weird_value!\"#2"))

    @Test
    fun `enum keys should never render reserved keywords`() = assertEquals("RESERVED_RETURN", key("return"))

    @Test
    fun `enum values should render string values`() = assertEquals("\"string value\"", value("string value"))

    @Test
    fun `enum values should render boolean values`() = assertEquals("\"true\"", value(true))

    @Test
    fun `enum values should render numbers`() {
        assertEquals("123", value(123L))
        assertEquals("1.5", value(1.5))
    }

    @Test
    fun `enum values should render object`() = assertEquals("'{\"test\":\"test\"}'", value(linkedMapOf("test" to "test")))

    @Test
    fun `enum values should render null as JSON`() = assertEquals("'null'", value(null))

    @Test
    fun `custom constraints should be able to overwrite all hooks for enum key`() {
        val mocks = List(5) { MockFn() }
        val constrain = typeScriptEnumKeyConstraint(
            TsEnumKeyConstraints(
                namingFormatter = { mocks[0].record(it); "" },
                noSpecialChar = { mocks[1].record(it); "" },
                noNumberStartChar = { mocks[2].record(it); "" },
                noEmptyValue = { mocks[3].record(it); "" },
                noReservedKeywords = { v, _ -> mocks[4].record(v); "" },
            ),
        )
        constrain(EnumKeyContext("", constrainedEnumModel, enumModel, options))
        for (mock in mocks) assertTrue(mock.calls.isNotEmpty())
    }

    @Test
    fun `custom constraints should be able to overwrite one hooks for enum key`() {
        val formatter = MockFn()
        val constrain = typeScriptEnumKeyConstraint(TsEnumKeyConstraints(namingFormatter = { formatter.record(it); "" }))
        assertEquals("", constrain(EnumKeyContext("", constrainedEnumModel, enumModel, options)))
        // the default steps ran: empty key -> "empty" (manipulated -> duplicate check also formats it)
        formatter.assertCalledWith("empty")
    }
}
