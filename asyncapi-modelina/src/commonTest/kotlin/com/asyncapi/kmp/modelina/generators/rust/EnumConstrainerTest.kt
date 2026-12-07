package com.asyncapi.kmp.modelina.generators.rust

import com.asyncapi.kmp.modelina.constrain.EnumKeyContext
import com.asyncapi.kmp.modelina.constrain.EnumValueContext
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumValueModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModelOptions
import com.asyncapi.kmp.modelina.metamodel.EnumModel
import com.asyncapi.kmp.modelina.metamodel.MetaModelOptions
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// Port of test/generators/rust/constrainer/EnumConstrainer.spec.ts. `should render unknown value` (JS `undefined`)
// -> JSON `null`.
class EnumConstrainerTest {
    private val enumModel = EnumModel("test", null, MetaModelOptions(), mutableListOf())
    private val constrainedEnumModel = ConstrainedEnumModel("test", null, ConstrainedMetaModelOptions(), "", mutableListOf())
    private val options = RustOptions()

    private fun key(enumKey: String, model: ConstrainedEnumModel = constrainedEnumModel) =
        RustDefaultConstraints.enumKey(EnumKeyContext(enumKey, model, enumModel, options))

    private fun value(enumValue: Any?) =
        RustDefaultConstraints.enumValue(EnumValueContext(enumValue, constrainedEnumModel, enumModel, options))

    @Test
    fun `enum keys should never render special chars`() = assertEquals("Percent", key("%"))

    @Test
    fun `enum keys should not render number as start char`() = assertEquals("Number_1", key("1"))

    @Test
    fun `enum keys should not contain duplicate keys`() {
        val model = ConstrainedEnumModel(
            "test", null, ConstrainedMetaModelOptions(), "", mutableListOf(ConstrainedEnumValueModel("EMPTY", "return", "return")),
        )
        assertEquals("Empty", key("", model))
    }

    @Test
    fun `enum keys should never contain empty keys`() = assertEquals("Empty", key(""))

    @Test
    fun `enum keys should use constant naming format`() =
        assertEquals("SomeWeirdValueExclamationQuotationHash_2", key("some weird_value!\"#2"))

    @Test
    fun `enum keys Reserved keywords should not take effect when naming formatter changes its format`() =
        assertEquals("Return", key("return"))

    @Test
    fun `enum keys custom constraints should make sure reserved keywords cannot be rendered`() {
        val constrain = rustEnumKeyConstraint(RustEnumKeyConstraints(namingFormatter = { it }))
        assertEquals("reserved_return", constrain(EnumKeyContext("return", constrainedEnumModel, enumModel, options)))
    }

    @Test
    fun `enum values should render value as is`() = assertEquals("string value", value("string value"))

    @Test
    fun `enum values should render boolean values`() = assertEquals(true, value(true))

    @Test
    fun `enum values should render numbers`() = assertEquals(123L, value(123L))

    @Test
    fun `enum values should render object`() = assertEquals(mapOf("test" to "test"), value(mapOf("test" to "test")))

    @Test
    fun `enum values should render unknown value`() = assertNull(value(null))
}
