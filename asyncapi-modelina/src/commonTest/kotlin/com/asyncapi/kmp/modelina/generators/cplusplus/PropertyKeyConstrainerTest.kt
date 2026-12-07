package com.asyncapi.kmp.modelina.generators.cplusplus

import com.asyncapi.kmp.modelina.constrain.PropertyKeyContext
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModelOptions
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectPropertyModel
import com.asyncapi.kmp.modelina.metamodel.MetaModelOptions
import com.asyncapi.kmp.modelina.metamodel.ObjectModel
import com.asyncapi.kmp.modelina.metamodel.ObjectPropertyModel
import kotlin.test.Test
import kotlin.test.assertEquals

// Port of test/generators/cplusplus/constrainer/PropertyKeyConstrainer.spec.ts.
class PropertyKeyConstrainerTest {
    private val objectModel = ObjectModel("test", null, MetaModelOptions(), LinkedHashMap())
    private val constrainedObjectModel = ConstrainedObjectModel("test", null, ConstrainedMetaModelOptions(), "", LinkedHashMap())

    private fun context(propertyName: String, constrainedName: String = ""): PropertyKeyContext<CplusplusOptions> {
        val objectPropertyModel = ObjectPropertyModel(propertyName, false, objectModel)
        val constrainedProperty = ConstrainedObjectPropertyModel(constrainedName, "", objectPropertyModel.required, constrainedObjectModel)
        return PropertyKeyContext(constrainedProperty, objectPropertyModel, constrainedObjectModel, objectModel, CplusplusOptions())
    }

    private fun constrainPropertyName(propertyName: String) = cplusplusPropertyKeyConstraint()(context(propertyName))

    @Test
    fun `should never render special chars`() = assertEquals("percent", constrainPropertyName("%"))

    @Test
    fun `should not render number as start char`() = assertEquals("number_1", constrainPropertyName("1"))

    @Test
    fun `should never contain empty name`() = assertEquals("empty", constrainPropertyName(""))

    @Test
    fun `should use constant naming format`() =
        assertEquals("some_space_weird_value_exclamation_quotation_hash_2", constrainPropertyName("some weird_value!\"#2"))

    @Test
    fun `should not contain duplicate properties`() =
        assertEquals("reserved_return", cplusplusPropertyKeyConstraint()(context("reservedReturn", "reservedReturn")))

    // QUIRK Q161 (fixed): upstream expects `return` (the `_` prefix is stripped by the snake_case formatter)
    @Test
    fun `should never render reserved keywords`() = assertEquals("reserved_return", constrainPropertyName("return"))

    // QUIRK Q161 (fixed): upstream expects `_DEFAULT`
    @Test
    fun `should handle custom constraints`() {
        val constrain = cplusplusPropertyKeyConstraint(
            CplusplusPropertyKeyConstraints(
                namingFormatter = { it.uppercase() },
                noSpecialChar = { it.replace(Regex("""[^\w\s]"""), "") },
                noEmptyValue = { it.ifEmpty { "default" } },
            ),
        )
        assertEquals("RESERVED_DEFAULT", constrain(context("")))
    }
}
