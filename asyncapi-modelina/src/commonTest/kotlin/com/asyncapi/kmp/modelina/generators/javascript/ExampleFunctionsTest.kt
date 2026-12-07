package com.asyncapi.kmp.modelina.generators.javascript

import com.asyncapi.kmp.modelina.metamodel.ConstrainedAnyModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedArrayModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedBooleanModel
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

// Port of test/generators/javascript/preset/utils/ExampleFunctions.spec.ts (`undefined` -> null).
class ExampleFunctionsTest {
    private fun opts() = ConstrainedMetaModelOptions()

    @Test
    fun `renderValueFromModel() should render refs correctly`() {
        val refModel = ConstrainedAnyModel("SomeOtherModel", null, opts(), "SomeOtherModel")
        val model = ConstrainedReferenceModel("test", null, opts(), "", refModel)
        assertEquals("SomeOtherModel.example()", renderValueFromModel(model))
    }

    @Test
    fun `renderValueFromModel() types Should render strings correctly`() =
        assertEquals("\"string\"", renderValueFromModel(ConstrainedStringModel("test", null, opts(), "")))

    @Test
    fun `renderValueFromModel() types Should render numbers correctly`() =
        assertEquals("0", renderValueFromModel(ConstrainedIntegerModel("test", null, opts(), "")))

    @Test
    fun `renderValueFromModel() types Should render booleans correctly`() =
        assertEquals("true", renderValueFromModel(ConstrainedBooleanModel("test", null, opts(), "")))

    @Test
    fun `renderValueFromModel() types Should use first value if there is more then one`() {
        val model = ConstrainedUnionModel(
            "test", null, opts(), "",
            mutableListOf(ConstrainedBooleanModel("test", null, opts(), ""), ConstrainedStringModel("test", null, opts(), "")),
        )
        assertEquals("true", renderValueFromModel(model))
    }

    @Test
    fun `renderValueFromModel() types array should render multiple array values`() {
        val model = ConstrainedTupleModel(
            "test", null, opts(), "",
            mutableListOf(
                ConstrainedTupleValueModel(0, ConstrainedStringModel("test", null, opts(), "")),
                ConstrainedTupleValueModel(1, ConstrainedIntegerModel("test", null, opts(), "")),
            ),
        )
        assertEquals("[\"string\", 0]", renderValueFromModel(model))
    }

    @Test
    fun `renderValueFromModel() types array should render single array value`() {
        val model = ConstrainedArrayModel("test", null, opts(), "", ConstrainedStringModel("test", null, opts(), "String"))
        assertEquals("[\"string\"]", renderValueFromModel(model))
    }

    @Test
    fun `renderValueFromModel() types Should ignore if none are present`() =
        assertNull(renderValueFromModel(ConstrainedAnyModel("test", null, opts(), "")))
}
