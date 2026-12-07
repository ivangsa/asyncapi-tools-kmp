package com.asyncapi.kmp.modelina.generators.rust

import com.asyncapi.kmp.modelina.constrain.PropertyKeyContext
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModelOptions
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectPropertyModel
import com.asyncapi.kmp.modelina.metamodel.MetaModelOptions
import com.asyncapi.kmp.modelina.metamodel.ObjectModel
import com.asyncapi.kmp.modelina.metamodel.ObjectPropertyModel
import kotlin.test.Test
import kotlin.test.assertEquals

// Port of test/generators/rust/constrainer/PropertyKeyConstrainer.spec.ts.
class PropertyKeyConstrainerTest {
    private val objectModel = ObjectModel("test", null, MetaModelOptions(), LinkedHashMap())
    private val constrainedObjectModel = ConstrainedObjectModel("test", null, ConstrainedMetaModelOptions(), "", LinkedHashMap())

    private fun constrainPropertyName(propertyName: String): String {
        val objectPropertyModel = ObjectPropertyModel(propertyName, false, objectModel)
        val constrainedProperty = ConstrainedObjectPropertyModel("", "", objectPropertyModel.required, constrainedObjectModel)
        return RustDefaultConstraints.propertyKey(
            PropertyKeyContext(constrainedProperty, objectPropertyModel, constrainedObjectModel, objectModel, RustOptions()),
        )
    }

    @Test
    fun `should never render special chars`() = assertEquals("percent", constrainPropertyName("%"))

    @Test
    fun `should not render number as start char`() = assertEquals("number_1", constrainPropertyName("1"))

    @Test
    fun `should never contain empty name`() = assertEquals("empty", constrainPropertyName(""))

    @Test
    fun `should use constant naming format`() =
        assertEquals("some_weird_value_exclamation_quotation_hash_2", constrainPropertyName("some weird_value!\"#2"))

    @Test
    fun `should not contain duplicate properties`() {
        val objectModel = ObjectModel("test", null, MetaModelOptions(), LinkedHashMap())
        val constrained = ConstrainedObjectModel("test", null, ConstrainedMetaModelOptions(), "", LinkedHashMap())
        val objectPropertyModel2 = ObjectPropertyModel("return", false, objectModel)
        val constrainedProperty2 = ConstrainedObjectPropertyModel("return", "", false, constrained)
        constrained.properties["reserved_return"] = ConstrainedObjectPropertyModel("reserved_return", "", false, constrained)
        constrained.properties["return"] = constrainedProperty2
        val constrainedKey = RustDefaultConstraints.propertyKey(
            PropertyKeyContext(constrainedProperty2, objectPropertyModel2, constrained, objectModel, RustOptions()),
        )
        assertEquals("reserved_reserved_return", constrainedKey)
    }

    @Test
    fun `should never render reserved keywords`() = assertEquals("reserved_return", constrainPropertyName("return"))
}
