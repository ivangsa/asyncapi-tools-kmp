package com.asyncapi.kmp.modelina.generators.typescript

import com.asyncapi.kmp.modelina.constrain.PropertyKeyContext
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModelOptions
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectPropertyModel
import com.asyncapi.kmp.modelina.metamodel.MetaModelOptions
import com.asyncapi.kmp.modelina.metamodel.ObjectModel
import com.asyncapi.kmp.modelina.metamodel.ObjectPropertyModel
import com.asyncapi.kmp.modelina.testing.MockFn
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// Port of test/generators/typescript/constrainer/PropertyKeyConstrainer.spec.ts.
// `should be able to overwrite one hooks` (jest.spyOn on the defaults) -> the other defaults still apply and the
// default formatter is not used.
class PropertyKeyConstrainerTest {
    private val objectModel = ObjectModel("test", null, MetaModelOptions(), LinkedHashMap())
    private val constrainedObjectModel = ConstrainedObjectModel("test", null, ConstrainedMetaModelOptions(), "", LinkedHashMap())

    private fun context(propertyName: String, objectModel: ObjectModel = this.objectModel, constrained: ConstrainedObjectModel = constrainedObjectModel): PropertyKeyContext<TypeScriptOptions> {
        val objectPropertyModel = ObjectPropertyModel(propertyName, false, objectModel)
        val constrainedProperty = ConstrainedObjectPropertyModel("", "", objectPropertyModel.required, constrained)
        return PropertyKeyContext(constrainedProperty, objectPropertyModel, constrained, objectModel, TypeScriptOptions())
    }

    private fun constrainPropertyName(propertyName: String) = TypeScriptDefaultConstraints.propertyKey(context(propertyName))

    @Test
    fun `should never render special chars`() = assertEquals("percent", constrainPropertyName("%"))

    @Test
    fun `should not render number as start char`() = assertEquals("number_1", constrainPropertyName("1"))

    @Test
    fun `should never contain empty name`() = assertEquals("empty", constrainPropertyName(""))

    @Test
    fun `should use constant naming format`() =
        assertEquals("someWeirdValueExclamationQuotationHash_2", constrainPropertyName("some weird_value!\"#2"))

    @Test
    fun `should correctly handle casing with numbers`() =
        assertEquals("aa_00_testAttribute", constrainPropertyName("aa_00_testAttribute"))

    @Test
    fun `should not contain duplicate properties`() {
        val objectModel = ObjectModel("test", null, MetaModelOptions(), LinkedHashMap())
        val constrained = ConstrainedObjectModel("test", null, ConstrainedMetaModelOptions(), "", LinkedHashMap())
        val objectPropertyModel = ObjectPropertyModel("reservedReturn", false, objectModel)
        val constrainedProperty = ConstrainedObjectPropertyModel("reservedReturn", "", false, constrained)
        val objectPropertyModel2 = ObjectPropertyModel("return", false, objectModel)
        val constrainedProperty2 = ConstrainedObjectPropertyModel("return", "", false, constrained)
        constrained.properties["reservedReturn"] = constrainedProperty
        constrained.properties["return"] = constrainedProperty2
        val constrainedKey = TypeScriptDefaultConstraints.propertyKey(
            PropertyKeyContext(constrainedProperty2, objectPropertyModel2, constrained, objectModel, TypeScriptOptions()),
        )
        assertEquals("reservedReservedReturn", constrainedKey)
        assertEquals("reservedReturn", objectPropertyModel.propertyName)
    }

    @Test
    fun `should never render reserved keywords`() = assertEquals("reservedReturn", constrainPropertyName("return"))

    @Test
    fun `custom constraints should be able to overwrite all hooks`() {
        val mocks = List(5) { MockFn() }
        val constrain = typeScriptPropertyKeyConstraint(
            TsPropertyKeyConstraints(
                namingFormatter = { mocks[0].record(it); "" },
                noSpecialChar = { mocks[1].record(it); "" },
                noNumberStartChar = { mocks[2].record(it); "" },
                noEmptyValue = { mocks[3].record(it); "" },
                noReservedKeywords = { v, _ -> mocks[4].record(v); "" },
            ),
        )
        constrain(context(""))
        for (mock in mocks) assertTrue(mock.calls.isNotEmpty())
    }

    @Test
    fun `custom constraints should be able to overwrite one hooks`() {
        val formatter = MockFn()
        val constrain = typeScriptPropertyKeyConstraint(TsPropertyKeyConstraints(namingFormatter = { formatter.record(it); "" }))
        assertEquals("", constrain(context("")))
        formatter.assertCalledWith("empty")
    }
}
