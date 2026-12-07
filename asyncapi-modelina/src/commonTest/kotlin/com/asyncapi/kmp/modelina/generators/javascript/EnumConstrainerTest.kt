package com.asyncapi.kmp.modelina.generators.javascript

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

// Port of test/generators/javascript/constrainer/EnumConstrainer.spec.ts (`undefined` -> null).
class EnumConstrainerTest {
    private val enumModel = EnumModel("test", null, MetaModelOptions(), mutableListOf())
    private val constrainedEnumModel = ConstrainedEnumModel("test", null, ConstrainedMetaModelOptions(), "", mutableListOf())
    private val options = JavaScriptOptions()

    private fun key(enumKey: String, model: ConstrainedEnumModel = constrainedEnumModel) =
        JavaScriptDefaultConstraints.enumKey(EnumKeyContext(enumKey, model, enumModel, options))

    private fun value(enumValue: Any?) =
        JavaScriptDefaultConstraints.enumValue(EnumValueContext(enumValue, constrainedEnumModel, enumModel, options))

    @Test
    fun `enum keys should never render special chars`() = assertEquals("%", key("%"))

    @Test
    fun `enum keys should not render number as start char`() = assertEquals("1", key("1"))

    @Test
    fun `enum keys should not contain duplicate keys`() {
        val model = ConstrainedEnumModel(
            "test", null, ConstrainedMetaModelOptions(), "", mutableListOf(ConstrainedEnumValueModel("EMPTY", "return", "return")),
        )
        assertEquals("", key("", model))
    }

    @Test
    fun `enum keys should never contain empty keys`() = assertEquals("", key(""))

    @Test
    fun `enum keys should use pascal naming format`() = assertEquals("some weird_value!\"#2", key("some weird_value!\"#2"))

    @Test
    fun `enum keys should never render reserved keywords`() = assertEquals("return", key("return"))

    @Test
    fun `enum values should render value as is`() = assertEquals("string value", value("string value"))

    @Test
    fun `enum values should render boolean values`() = assertEquals(true, value(true))

    @Test
    fun `enum values should render numbers`() = assertEquals(123L, value(123L))

    @Test
    fun `enum values should render object`() = assertEquals(linkedMapOf("test" to "test"), value(linkedMapOf("test" to "test")))

    @Test
    fun `enum values should render unknown value`() = assertNull(value(null))
}
