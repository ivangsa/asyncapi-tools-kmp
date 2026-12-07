package com.asyncapi.kmp.modelina.generators.python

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

// Port of test/generators/python/constrainer/PropertyKeyConstrainer.spec.ts.
// `should be able to overwrite one hooks` (jest.spyOn on the defaults) -> the other defaults still apply and the
// default formatter is not used.
class PropertyKeyConstrainerTest {
    private val objectModel = ObjectModel("test", null, MetaModelOptions(), LinkedHashMap())
    private val constrainedObjectModel = ConstrainedObjectModel("test", null, ConstrainedMetaModelOptions(), "", LinkedHashMap())

    private fun context(propertyName: String): PropertyKeyContext<PythonOptions> {
        val objectPropertyModel = ObjectPropertyModel(propertyName, false, objectModel)
        val constrainedProperty = ConstrainedObjectPropertyModel("", "", objectPropertyModel.required, constrainedObjectModel)
        return PropertyKeyContext(constrainedProperty, objectPropertyModel, constrainedObjectModel, objectModel, PythonOptions())
    }

    private fun constrainPropertyName(propertyName: String) = PythonDefaultConstraints.propertyKey(context(propertyName))

    @Test
    fun `should never render special chars`() = assertEquals("percent", constrainPropertyName("%"))

    @Test
    fun `should not render number as start char`() = assertEquals("number_1", constrainPropertyName("1"))

    @Test
    fun `should never contain empty name`() = assertEquals("empty", constrainPropertyName(""))

    @Test
    fun `should use camel naming format`() =
        assertEquals("some_weird_value_exclamation_quotation_hash_2", constrainPropertyName("some weird_value!\"#2"))

    @Test
    fun `should not contain duplicate properties`() {
        val objectModel = ObjectModel("test", null, MetaModelOptions(), LinkedHashMap())
        val constrained = ConstrainedObjectModel("test", null, ConstrainedMetaModelOptions(), "", LinkedHashMap())
        val objectPropertyModel2 = ObjectPropertyModel("return", false, objectModel)
        val constrainedProperty2 = ConstrainedObjectPropertyModel("return", "", false, constrained)
        constrained.properties["reserved_return"] = ConstrainedObjectPropertyModel("reserved_return", "", false, constrained)
        constrained.properties["return"] = constrainedProperty2
        val constrainedKey = PythonDefaultConstraints.propertyKey(
            PropertyKeyContext(constrainedProperty2, objectPropertyModel2, constrained, objectModel, PythonOptions()),
        )
        assertEquals("reserved_reserved_return", constrainedKey)
    }

    @Test
    fun `should never render reserved keywords`() = assertEquals("reserved_return", constrainPropertyName("return"))

    @Test
    fun `custom constraints should be able to overwrite all hooks`() {
        val mocks = List(5) { MockFn() }
        val constrain = pythonPropertyKeyConstraint(
            PythonPropertyKeyConstraints(
                namingFormatter = { mocks[0].record(it); "" },
                noSpecialChar = { mocks[1].record(it); "" },
                noNumberStartChar = { mocks[2].record(it); "" },
                noEmptyValue = { mocks[3].record(it); "" },
                noReservedKeywords = { mocks[4].record(it); "" },
            ),
        )
        constrain(context(""))
        for (mock in mocks) assertTrue(mock.calls.isNotEmpty())
    }

    @Test
    fun `custom constraints should be able to overwrite one hooks`() {
        val formatter = MockFn()
        val constrain = pythonPropertyKeyConstraint(PythonPropertyKeyConstraints(namingFormatter = { formatter.record(it); "" }))
        assertEquals("", constrain(context("")))
        formatter.assertCalledWith("empty")
    }
}
