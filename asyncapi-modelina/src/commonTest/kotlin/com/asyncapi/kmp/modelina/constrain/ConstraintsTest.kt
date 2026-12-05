package com.asyncapi.kmp.modelina.constrain

import com.asyncapi.kmp.modelina.metamodel.AnyModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedAnyModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumValueModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModelOptions
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectPropertyModel
import com.asyncapi.kmp.modelina.metamodel.EnumModel
import com.asyncapi.kmp.modelina.metamodel.EnumValueModel
import com.asyncapi.kmp.modelina.metamodel.MetaModelOptions
import com.asyncapi.kmp.modelina.metamodel.ObjectModel
import com.asyncapi.kmp.modelina.metamodel.ObjectPropertyModel
import com.asyncapi.kmp.modelina.util.FormatHelpers
import kotlin.test.Test
import kotlin.test.assertEquals

// Port of test/helpers/Constraints.spec.ts.
class ConstraintsTest {
    private fun anyModel() = AnyModel("", null, MetaModelOptions())
    private fun constrainedAnyModel() = ConstrainedAnyModel("", null, ConstrainedMetaModelOptions(), "")

    // describe('NO_NUMBER_START_CHAR')
    @Test
    fun `should not prepend anything to empty values`() {
        val renderedValue = NO_NUMBER_START_CHAR("")
        assertEquals("", renderedValue)
    }

    @Test
    fun `should prepend something to numbers`() {
        val renderedValue = NO_NUMBER_START_CHAR("1")
        assertEquals("number_1", renderedValue)
    }

    // QUIRK Q8 (fixed): upstream treats leading whitespace as a number (" a" -> "number_ a").
    @Test
    fun `should not prepend anything to leading whitespace`() {
        assertEquals(" a", NO_NUMBER_START_CHAR(" a"))
        assertEquals("\ta", NO_NUMBER_START_CHAR("\ta"))
        assertEquals(" a", NO_NUMBER_START_CHAR(" a"))
        assertEquals("a1", NO_NUMBER_START_CHAR("a1"))
    }

    // describe('NO_EMPTY_VALUE')
    @Test
    fun `should not allow empty values`() {
        val renderedValue = NO_EMPTY_VALUE("")
        assertEquals("empty", renderedValue)
    }

    @Test
    fun `should not do anything to nonempty values`() {
        val renderedValue = NO_EMPTY_VALUE("1")
        assertEquals("1", renderedValue)
    }

    // describe('NO_DUPLICATE_PROPERTIES')
    @Test
    fun `should not do anything with no duplicate properties`() {
        val constrainedModel = ConstrainedObjectModel("", null, ConstrainedMetaModelOptions(), "", linkedMapOf())
        val metaModel = ObjectModel(
            "",
            null,
            MetaModelOptions(),
            linkedMapOf("Test" to ObjectPropertyModel("Test", false, anyModel())),
        )
        val renderedValue = NO_DUPLICATE_PROPERTIES(constrainedModel, metaModel, "Test", FormatHelpers::toPascalCase)
        assertEquals("Test", renderedValue)
    }

    @Test
    fun `should not use formatted property name which another raw property is`() {
        val constrainedModel = ConstrainedObjectModel("", null, ConstrainedMetaModelOptions(), "", linkedMapOf())
        val metaModel = ObjectModel(
            "",
            null,
            MetaModelOptions(),
            linkedMapOf(
                "test" to ObjectPropertyModel("test", false, anyModel()),
                "Test" to ObjectPropertyModel("Test", false, anyModel()),
            ),
        )
        val renderedValue = NO_DUPLICATE_PROPERTIES(constrainedModel, metaModel, "test", FormatHelpers::toPascalCase)
        assertEquals("reserved_test", renderedValue)
    }

    @Test
    fun `should should keep the raw property name if no clash`() {
        val constrainedModel = ConstrainedObjectModel("", null, ConstrainedMetaModelOptions(), "", linkedMapOf())
        val metaModel = ObjectModel(
            "",
            null,
            MetaModelOptions(),
            linkedMapOf(
                "test" to ObjectPropertyModel("test", false, anyModel()),
                "Test" to ObjectPropertyModel("Test", false, anyModel()),
            ),
        )
        val renderedValue = NO_DUPLICATE_PROPERTIES(constrainedModel, metaModel, "Test", FormatHelpers::toPascalCase)
        assertEquals("Test", renderedValue)
    }

    @Test
    fun `should be able to handle multiple reserved properties`() {
        val constrainedModel = ConstrainedObjectModel(
            "",
            null,
            ConstrainedMetaModelOptions(),
            "",
            linkedMapOf(
                "Test" to ConstrainedObjectPropertyModel("Test", "Test", false, constrainedAnyModel()),
                "ReservedTest" to ConstrainedObjectPropertyModel(
                    "ReservedTest",
                    "ReservedTest",
                    false,
                    constrainedAnyModel(),
                ),
            ),
        )
        val metaModel = ObjectModel(
            "",
            null,
            MetaModelOptions(),
            linkedMapOf(
                "test" to ObjectPropertyModel("test", false, anyModel()),
                "Test" to ObjectPropertyModel("Test", false, anyModel()),
                "ReservedTest" to ObjectPropertyModel("ReservedTest", false, anyModel()),
            ),
        )
        val renderedValue = NO_DUPLICATE_PROPERTIES(constrainedModel, metaModel, "test", FormatHelpers::toPascalCase)
        assertEquals("reserved_reserved_test", renderedValue)
    }

    // describe('NO_DUPLICATE_ENUM_KEYS')
    @Test
    fun `should not do anything with no duplicate enum keys`() {
        val constrainedModel = ConstrainedEnumModel("", null, ConstrainedMetaModelOptions(), "", mutableListOf())
        val metaModel = EnumModel("", null, MetaModelOptions(), mutableListOf(EnumValueModel("test", anyModel())))
        val renderedValue = NO_DUPLICATE_ENUM_KEYS(constrainedModel, metaModel, "test", FormatHelpers::toPascalCase)
        assertEquals("test", renderedValue)
    }

    @Test
    fun `should not use formatted enum key which another raw enum key is`() {
        val constrainedModel = ConstrainedEnumModel("", null, ConstrainedMetaModelOptions(), "", mutableListOf())
        val metaModel = EnumModel(
            "",
            null,
            MetaModelOptions(),
            mutableListOf(EnumValueModel("test", anyModel()), EnumValueModel("Test", anyModel())),
        )
        val renderedValue = NO_DUPLICATE_ENUM_KEYS(constrainedModel, metaModel, "test", FormatHelpers::toPascalCase)
        assertEquals("reserved_test", renderedValue)
    }

    @Test
    fun `should should keep the raw enum key if no clash`() {
        val constrainedModel = ConstrainedEnumModel("", null, ConstrainedMetaModelOptions(), "", mutableListOf())
        val metaModel = EnumModel(
            "",
            null,
            MetaModelOptions(),
            mutableListOf(EnumValueModel("test", anyModel()), EnumValueModel("Test", anyModel())),
        )
        val renderedValue = NO_DUPLICATE_ENUM_KEYS(constrainedModel, metaModel, "Test", FormatHelpers::toPascalCase)
        assertEquals("Test", renderedValue)
    }

    @Test
    fun `should be able to handle multiple reserved enum keys`() {
        val constrainedModel = ConstrainedEnumModel(
            "",
            null,
            ConstrainedMetaModelOptions(),
            "",
            mutableListOf(
                ConstrainedEnumValueModel("Test", anyModel(), "Test"),
                ConstrainedEnumValueModel("ReservedTest", anyModel(), "ReservedTest"),
            ),
        )
        val metaModel = EnumModel(
            "",
            null,
            MetaModelOptions(),
            mutableListOf(
                EnumValueModel("test", anyModel()),
                EnumValueModel("Test", anyModel()),
                EnumValueModel("ReservedTest", anyModel()),
            ),
        )
        val renderedValue = NO_DUPLICATE_ENUM_KEYS(constrainedModel, metaModel, "test", FormatHelpers::toPascalCase)
        assertEquals("reserved_reserved_test", renderedValue)
    }
}
