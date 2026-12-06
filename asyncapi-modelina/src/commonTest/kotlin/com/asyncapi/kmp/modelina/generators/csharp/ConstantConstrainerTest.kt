package com.asyncapi.kmp.modelina.generators.csharp

import com.asyncapi.kmp.modelina.constrain.ConstantContext
import com.asyncapi.kmp.modelina.metamodel.ConstrainedConst
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumValueModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedFloatModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModelOptions
import com.asyncapi.kmp.modelina.metamodel.ConstrainedReferenceModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedStringModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// No upstream C# spec for constrainer/ConstantConstrainer.ts; same cases as the TypeScript one.
class ConstantConstrainerTest {
    private fun constrain(model: ConstrainedMetaModel) = csharpConstantConstraint()(ConstantContext(model, CSharpOptions()))

    private fun constOpts() = ConstrainedMetaModelOptions(const = ConstrainedConst("testValue"))
    private fun enumModel(options: ConstrainedMetaModelOptions = ConstrainedMetaModelOptions()) = ConstrainedEnumModel(
        "testEnumModel", null, options, "TestEnumType",
        mutableListOf(ConstrainedEnumValueModel("testKey", "testValue", "testValue")),
    )

    @Test
    fun `should not render anything if const options are not set`() =
        assertNull(constrain(ConstrainedStringModel("testStringModel", null, ConstrainedMetaModelOptions(), "String")))

    @Test
    fun `ConstrainedReferenceModel with ConstrainedEnumModel should render enum`() = assertEquals(
        "TestRefType.testKey",
        constrain(ConstrainedReferenceModel("testRefModel", null, constOpts(), "TestRefType", enumModel())),
    )

    @Test
    fun `ConstrainedEnumModel should render enum`() = assertEquals("TestEnumType.testKey", constrain(enumModel(constOpts())))

    @Test
    fun `ConstrainedStringModel should render string`() =
        assertEquals("\"testValue\"", constrain(ConstrainedStringModel("testStringModel", null, constOpts(), "String")))

    @Test
    fun `other models have no constant`() = assertNull(constrain(ConstrainedFloatModel("f", null, constOpts(), "double")))
}
