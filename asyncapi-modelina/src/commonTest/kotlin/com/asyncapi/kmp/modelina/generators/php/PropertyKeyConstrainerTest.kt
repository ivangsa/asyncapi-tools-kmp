package com.asyncapi.kmp.modelina.generators.php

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

// Port of test/generators/php/constrainer/PropertyKeyConstrainer.spec.ts.
class PropertyKeyConstrainerTest {
    private val objectModel = ObjectModel("test", null, MetaModelOptions(), LinkedHashMap())
    private val constrainedObjectModel = ConstrainedObjectModel("test", null, ConstrainedMetaModelOptions(), "", LinkedHashMap())

    private fun context(propertyName: String): PropertyKeyContext<PhpOptions> {
        val objectPropertyModel = ObjectPropertyModel(propertyName, false, objectModel)
        val constrainedProperty = ConstrainedObjectPropertyModel("", "", objectPropertyModel.required, constrainedObjectModel)
        return PropertyKeyContext(constrainedProperty, objectPropertyModel, constrainedObjectModel, objectModel, PhpOptions())
    }

    private fun constrainPropertyName(propertyName: String) = PhpDefaultConstraints.propertyKey(context(propertyName))

    @Test
    fun `should never render special chars for PHP`() = assertEquals("percent", constrainPropertyName("%"))

    @Test
    fun `should not render number as start char for PHP`() = assertEquals("number_1", constrainPropertyName("1"))

    @Test
    fun `should never contain empty name for PHP`() = assertEquals("reservedEmpty", constrainPropertyName(""))

    @Test
    fun `should use camelCase naming format for PHP`() =
        assertEquals("someWeirdValueExclamationQuotationHash_2", constrainPropertyName("some weird_value!\"#2"))

    @Test
    fun `should never render reserved keywords for PHP`() = assertEquals("reservedReturn", constrainPropertyName("return"))

    @Test
    fun `custom constraints for PHP should be able to overwrite all hooks for PHP`() {
        val mocks = List(5) { MockFn() }
        val constrain = phpPropertyKeyConstraint(
            PhpPropertyKeyConstraints(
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
    fun `custom constraints for PHP should be able to overwrite NO_SPECIAL_CHAR hook for PHP`() {
        val noSpecialChar = MockFn()
        val constrain = phpPropertyKeyConstraint(
            PhpPropertyKeyConstraints(
                noSpecialChar = { noSpecialChar.record(it); it.replace(Regex("[@#$%^&*]"), "") },
                namingFormatter = { "" },
                noNumberStartChar = { "" },
                noEmptyValue = { "" },
                noReservedKeywords = { "" },
            ),
        )
        assertEquals("", constrain(context("")))
        assertTrue(noSpecialChar.calls.isNotEmpty())
    }

    @Test
    fun `custom constraints for PHP should be able to overwrite NO_EMPTY_VALUE hook for PHP`() {
        val noEmptyValue = MockFn()
        val constrain = phpPropertyKeyConstraint(
            PhpPropertyKeyConstraints(
                noEmptyValue = { noEmptyValue.record(it); it.trim() },
                namingFormatter = { "" },
                noSpecialChar = { "" },
                noNumberStartChar = { "" },
                noReservedKeywords = { "" },
            ),
        )
        assertEquals("", constrain(context("")))
        assertTrue(noEmptyValue.calls.isNotEmpty())
    }
}
