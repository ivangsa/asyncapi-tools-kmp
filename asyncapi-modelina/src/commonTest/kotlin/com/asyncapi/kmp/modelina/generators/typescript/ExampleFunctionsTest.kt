package com.asyncapi.kmp.modelina.generators.typescript

import com.asyncapi.kmp.modelina.metamodel.ConstrainedAnyModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedArrayModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedBooleanModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumValueModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedFloatModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedIntegerModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModelOptions
import com.asyncapi.kmp.modelina.metamodel.ConstrainedReferenceModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedStringModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedTupleModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedTupleValueModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedUnionModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// Port of test/generators/typescript/preset/utils/ExampleFunctions.spec.ts (`undefined` -> null).
class ExampleFunctionsTest {
    private fun opts() = ConstrainedMetaModelOptions()

    @Test
    fun `renderValueFromModel() should render refs correctly`() {
        val model = ConstrainedReferenceModel("SomeOtherModel", null, opts(), "", ConstrainedAnyModel("test", null, opts(), ""))
        assertEquals("SomeOtherModel.example()", renderValueFromModel(model))
    }

    @Test
    fun `renderValueFromModel() Should render strings correctly`() =
        assertEquals("\"string\"", renderValueFromModel(ConstrainedStringModel("test", null, opts(), "")))

    @Test
    fun `renderValueFromModel() Should render numbers correctly`() =
        assertEquals("0", renderValueFromModel(ConstrainedIntegerModel("test", null, opts(), "")))

    @Test
    fun `renderValueFromModel() Should render floating numbers correctly`() =
        assertEquals("0.0", renderValueFromModel(ConstrainedFloatModel("test", null, opts(), "")))

    @Test
    fun `renderValueFromModel() Should render booleans correctly`() =
        assertEquals("true", renderValueFromModel(ConstrainedBooleanModel("test", null, opts(), "")))

    @Test
    fun `renderValueFromModel() Should use first value if there is more then one`() {
        val model = ConstrainedUnionModel("test", null, opts(), "", mutableListOf(ConstrainedBooleanModel("test", null, opts(), "")))
        assertEquals("true", renderValueFromModel(model))
    }

    @Test
    fun `renderValueFromModel() Should render array value`() {
        val model = ConstrainedArrayModel("test", null, opts(), "", ConstrainedBooleanModel("test", null, opts(), ""))
        assertEquals("[true]", renderValueFromModel(model))
    }

    @Test
    fun `renderValueFromModel() Should handle unknown types`() =
        assertNull(renderValueFromModel(ConstrainedAnyModel("test", null, opts(), "")))

    @Test
    fun `renderValueFromModel() renders unknown array and tuple items like JS`() {
        val any = ConstrainedAnyModel("test", null, opts(), "")
        assertEquals("[undefined]", renderValueFromModel(ConstrainedArrayModel("test", null, opts(), "", any)))
        val tuple = ConstrainedTupleModel(
            "test", null, opts(), "",
            mutableListOf(ConstrainedTupleValueModel(0, any), ConstrainedTupleValueModel(1, ConstrainedIntegerModel("test", null, opts(), ""))),
        )
        assertEquals("[,0]", renderValueFromModel(tuple))
    }

    @Test
    fun `renderValueFromModel() uses the first enum value`() {
        val model = ConstrainedEnumModel("test", null, opts(), "", mutableListOf(ConstrainedEnumValueModel("A", "\"a\"", "a")))
        assertEquals("\"a\"", renderValueFromModel(model))
    }

    @Test
    fun `renderValueFromModel() tuples should not render anything if no items are defined`() =
        assertNull(renderValueFromModel(ConstrainedTupleModel("test", null, opts(), "", mutableListOf())))

    @Test
    fun `renderValueFromModel() tuples should render multiple array values`() {
        val model = ConstrainedTupleModel(
            "test", null, opts(), "",
            mutableListOf(
                ConstrainedTupleValueModel(0, ConstrainedStringModel("test", null, opts(), "String")),
                ConstrainedTupleValueModel(0, ConstrainedIntegerModel("test", null, opts(), "")),
            ),
        )
        assertEquals("[\"string\",0]", renderValueFromModel(model))
    }

    @Test
    fun `renderValueFromModel() tuples should render single array value`() {
        val model = ConstrainedTupleModel(
            "test", null, opts(), "",
            mutableListOf(ConstrainedTupleValueModel(0, ConstrainedStringModel("test", null, opts(), "String"))),
        )
        assertEquals("[\"string\"]", renderValueFromModel(model))
    }
}
