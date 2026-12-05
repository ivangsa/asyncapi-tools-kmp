package com.asyncapi.kmp.modelina.constrain

import com.asyncapi.kmp.modelina.metamodel.AnyModel
import com.asyncapi.kmp.modelina.metamodel.ArrayModel
import com.asyncapi.kmp.modelina.metamodel.BooleanModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedAnyModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedArrayModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedBooleanModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedDictionaryModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedFloatModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedIntegerModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedReferenceModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedStringModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedTupleModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedUnionModel
import com.asyncapi.kmp.modelina.metamodel.DictionaryModel
import com.asyncapi.kmp.modelina.metamodel.EnumModel
import com.asyncapi.kmp.modelina.metamodel.EnumValueModel
import com.asyncapi.kmp.modelina.metamodel.FloatModel
import com.asyncapi.kmp.modelina.metamodel.IntegerModel
import com.asyncapi.kmp.modelina.metamodel.MetaModel
import com.asyncapi.kmp.modelina.metamodel.MetaModelOptions
import com.asyncapi.kmp.modelina.metamodel.MetaModelOptionsConst
import com.asyncapi.kmp.modelina.metamodel.MetaModelOptionsDiscriminator
import com.asyncapi.kmp.modelina.metamodel.ObjectModel
import com.asyncapi.kmp.modelina.metamodel.ObjectPropertyModel
import com.asyncapi.kmp.modelina.metamodel.ReferenceModel
import com.asyncapi.kmp.modelina.metamodel.StringModel
import com.asyncapi.kmp.modelina.metamodel.TupleModel
import com.asyncapi.kmp.modelina.metamodel.TupleValueModel
import com.asyncapi.kmp.modelina.metamodel.UnionModel
import com.asyncapi.kmp.modelina.render.AbstractDependencyManager
import com.asyncapi.kmp.modelina.testing.MockedConstraintsCalls
import com.asyncapi.kmp.modelina.testing.MockedTypeMappingCalls
import com.asyncapi.kmp.modelina.testing.clearConstrainerMocks
import com.asyncapi.kmp.modelina.testing.mockedConstraints
import com.asyncapi.kmp.modelina.testing.mockedTypeMapping
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// Port of test/helpers/ConstrainHelpers.spec.ts.
// afterEach(jest.clearAllMocks) -> @BeforeTest (mocks are process-wide here, see TestConstrainer.kt).
class ConstrainHelpersTest {
    private val placeHolderModel = AnyModel("", null, MetaModelOptions())

    @BeforeTest
    fun clearMocks() = clearConstrainerMocks()

    /** `{ metaModel, options: {}, constrainedName: '', dependencyManager: undefined as never }`. */
    private fun context(metaModel: MetaModel) = ConstrainContext<Any?, MetaModel, AbstractDependencyManager?>(
        metaModel = metaModel,
        options = emptyMap<String, Any?>(),
        constrainedName = "",
        dependencyManager = null,
    )

    private fun opts() = MetaModelOptions()

    // describe('constrain ObjectModel')
    @Test
    fun `constrain ObjectModel should constrain correctly`() {
        val testProperty = StringModel("", null, opts())
        val metaModel = ObjectModel(
            "test",
            null,
            opts(),
            linkedMapOf("testProperty" to ObjectPropertyModel("testProperty", false, testProperty)),
        )
        val constrainedModel = constrainMetaModel(mockedTypeMapping, mockedConstraints, context(metaModel))
        assertEquals(true, constrainedModel is ConstrainedObjectModel)
        assertEquals(
            true,
            (constrainedModel as ConstrainedObjectModel).properties["testProperty"]!!.property is ConstrainedStringModel,
        )
        MockedConstraintsCalls.modelName.assertCalledTimes(2)
        MockedConstraintsCalls.propertyKey.assertCalledTimes(1)
        MockedTypeMappingCalls.Object.assertCalledTimes(1)
        MockedTypeMappingCalls.String.assertCalledTimes(1)
    }

    @Test
    fun `constrain ObjectModel should have access to partOfProperty`() {
        val testProperty = StringModel("", null, opts())
        val metaModel = ObjectModel(
            "test",
            null,
            opts(),
            linkedMapOf("testProperty" to ObjectPropertyModel("testProperty", false, testProperty)),
        )
        constrainMetaModel(mockedTypeMapping, mockedConstraints, context(metaModel))
        // toHaveBeenCalledWith(objectContaining({ partOfProperty: objectContaining({}) }))
        assertTrue(
            MockedTypeMappingCalls.String.calls.any { (it[0] as TypeContext<*, *, *>).partOfProperty != null },
            "toHaveBeenCalledWith partOfProperty",
        )
    }

    @Test
    fun `constrain ObjectModel should handle recursive models`() {
        val model = ObjectModel("testObj", null, opts(), LinkedHashMap())
        val objectPropertyModel = ObjectPropertyModel("recursiveProp", false, model)
        model.properties["recursive"] = objectPropertyModel

        val constrainedModel = constrainMetaModel(mockedTypeMapping, mockedConstraints, context(model))
        assertEquals(true, constrainedModel is ConstrainedObjectModel)
    }

    @Test
    fun `constrain ObjectModel should handle extend`() {
        val extendModel = ObjectModel("extend", null, opts(), LinkedHashMap())
        val metaModel = ObjectModel("test", null, MetaModelOptions(extend = mutableListOf(extendModel)), LinkedHashMap())
        val constrainedModel = constrainMetaModel(mockedTypeMapping, mockedConstraints, context(metaModel))
        assertEquals(true, constrainedModel is ConstrainedObjectModel)
        assertEquals(1, constrainedModel.options.extend?.size)
        assertEquals(true, constrainedModel.options.extend?.getOrNull(0) is ConstrainedObjectModel)
        MockedConstraintsCalls.modelName.assertCalledTimes(2)
        MockedTypeMappingCalls.Object.assertCalledTimes(1)
    }

    // describe('constrain ReferenceModel')
    @Test
    fun `constrain ReferenceModel should constrain correctly`() {
        val stringModel = StringModel("", null, MetaModelOptions(const = MetaModelOptionsConst("testConst")))
        val metaModel = ReferenceModel("", null, opts(), stringModel)
        val constrainedModel = constrainMetaModel(mockedTypeMapping, mockedConstraints, context(metaModel))
        assertEquals(true, constrainedModel is ConstrainedReferenceModel)
        assertEquals(true, (constrainedModel as ConstrainedReferenceModel).ref is ConstrainedStringModel)
        MockedConstraintsCalls.modelName.assertCalledTimes(2)
        MockedTypeMappingCalls.String.assertCalledTimes(1)
        MockedTypeMappingCalls.Reference.assertCalledTimes(1)
        MockedConstraintsCalls.constant.assertCalledTimes(1)
    }

    @Test
    fun `constrain ReferenceModel should handle recursive models`() {
        val metaModel = ReferenceModel("", null, opts(), placeHolderModel)
        metaModel.ref = metaModel
        val constrainedModel = constrainMetaModel(mockedTypeMapping, mockedConstraints, context(metaModel))
        assertEquals(true, constrainedModel is ConstrainedReferenceModel)
    }

    // describe('constrain AnyModel')
    @Test
    fun `constrain AnyModel should constrain correctly`() {
        val metaModel = AnyModel("", null, opts())
        val constrainedModel = constrainMetaModel(mockedTypeMapping, mockedConstraints, context(metaModel))
        assertEquals(true, constrainedModel is ConstrainedAnyModel)
        MockedConstraintsCalls.modelName.assertCalledTimes(1)
        MockedTypeMappingCalls.Any.assertCalledTimes(1)
    }

    // describe('constrain FloatModel')
    @Test
    fun `constrain FloatModel should constrain correctly`() {
        val metaModel = FloatModel("", null, opts())
        val constrainedModel = constrainMetaModel(mockedTypeMapping, mockedConstraints, context(metaModel))
        assertEquals(true, constrainedModel is ConstrainedFloatModel)
        MockedConstraintsCalls.modelName.assertCalledTimes(1)
        MockedTypeMappingCalls.Float.assertCalledTimes(1)
    }

    // describe('constrain IntegerModel')
    @Test
    fun `constrain IntegerModel should constrain correctly`() {
        val metaModel = IntegerModel("", null, opts())
        val constrainedModel = constrainMetaModel(mockedTypeMapping, mockedConstraints, context(metaModel))
        assertEquals(true, constrainedModel is ConstrainedIntegerModel)
        MockedConstraintsCalls.modelName.assertCalledTimes(1)
        MockedTypeMappingCalls.Integer.assertCalledTimes(1)
    }

    // describe('constrain StringModel')
    @Test
    fun `constrain StringModel should constrain correctly`() {
        val metaModel = StringModel("", null, MetaModelOptions(const = MetaModelOptionsConst("testConst")))
        val constrainedModel = constrainMetaModel(mockedTypeMapping, mockedConstraints, context(metaModel))
        assertEquals(true, constrainedModel is ConstrainedStringModel)
        MockedConstraintsCalls.modelName.assertCalledTimes(1)
        MockedTypeMappingCalls.String.assertCalledTimes(1)
        MockedConstraintsCalls.constant.assertCalledTimes(1)
    }

    // describe('constrain BooleanModel')
    @Test
    fun `constrain BooleanModel should constrain correctly`() {
        val metaModel = BooleanModel("", null, opts())
        val constrainedModel = constrainMetaModel(mockedTypeMapping, mockedConstraints, context(metaModel))
        assertEquals(true, constrainedModel is ConstrainedBooleanModel)
        MockedConstraintsCalls.modelName.assertCalledTimes(1)
        MockedTypeMappingCalls.Boolean.assertCalledTimes(1)
    }

    // describe('constrain TupleModel')
    @Test
    fun `constrain TupleModel should constrain correctly`() {
        val stringModel = StringModel("", null, opts())
        val metaModel = TupleModel("test", null, opts(), mutableListOf(TupleValueModel(0, stringModel)))
        val constrainedModel = constrainMetaModel(mockedTypeMapping, mockedConstraints, context(metaModel))
        assertEquals(true, constrainedModel is ConstrainedTupleModel)
        assertEquals(true, (constrainedModel as ConstrainedTupleModel).tuple[0].value is ConstrainedStringModel)
        MockedConstraintsCalls.modelName.assertCalledTimes(2)
        MockedTypeMappingCalls.Tuple.assertCalledTimes(1)
        MockedTypeMappingCalls.String.assertCalledTimes(1)
    }

    @Test
    fun `constrain TupleModel should handle recursive models`() {
        val metaModel = TupleModel("test", null, opts(), mutableListOf())
        metaModel.tuple.add(TupleValueModel(0, metaModel))
        val constrainedModel = constrainMetaModel(mockedTypeMapping, mockedConstraints, context(metaModel))
        assertEquals(true, constrainedModel is ConstrainedTupleModel)
    }

    // describe('constrain ArrayModel')
    @Test
    fun `constrain ArrayModel should constrain correctly`() {
        val stringModel = StringModel("", null, opts())
        val metaModel = ArrayModel("test", null, opts(), stringModel)
        val constrainedModel = constrainMetaModel(mockedTypeMapping, mockedConstraints, context(metaModel))
        assertEquals(true, constrainedModel is ConstrainedArrayModel)
        assertEquals(true, (constrainedModel as ConstrainedArrayModel).valueModel is ConstrainedStringModel)
        MockedConstraintsCalls.modelName.assertCalledTimes(2)
        MockedTypeMappingCalls.Array.assertCalledTimes(1)
        MockedTypeMappingCalls.String.assertCalledTimes(1)
    }

    @Test
    fun `constrain ArrayModel should handle recursive models`() {
        val metaModel = ArrayModel("test", null, opts(), placeHolderModel)
        metaModel.valueModel = metaModel
        val constrainedModel = constrainMetaModel(mockedTypeMapping, mockedConstraints, context(metaModel))
        assertEquals(true, constrainedModel is ConstrainedArrayModel)
    }

    // describe('constrain UnionModel')
    @Test
    fun `constrain UnionModel should constrain correctly`() {
        val stringModel = StringModel("", null, opts())
        val metaModel = UnionModel("test2", null, opts(), mutableListOf(stringModel))
        val constrainedModel = constrainMetaModel(mockedTypeMapping, mockedConstraints, context(metaModel))
        assertEquals(true, constrainedModel is ConstrainedUnionModel)
        assertEquals(true, (constrainedModel as ConstrainedUnionModel).union[0] is ConstrainedStringModel)
        MockedConstraintsCalls.modelName.assertCalledTimes(2)
        MockedTypeMappingCalls.Union.assertCalledTimes(1)
        MockedTypeMappingCalls.String.assertCalledTimes(1)
    }

    @Test
    fun `constrain UnionModel should handle recursive models`() {
        val metaModel = UnionModel("test2", null, opts(), mutableListOf())
        metaModel.union.add(metaModel)
        val constrainedModel = constrainMetaModel(mockedTypeMapping, mockedConstraints, context(metaModel))
        assertEquals(true, constrainedModel is ConstrainedUnionModel)
    }

    @Test
    fun `constrain UnionModel should handle discriminator`() {
        val objectModel = ObjectModel(
            "",
            null,
            opts(),
            linkedMapOf(
                "testDiscriminator" to ObjectPropertyModel("testDiscriminator", true, StringModel("", null, opts())),
            ),
        )
        val refModel = ReferenceModel("", null, opts(), objectModel)
        val metaModel = UnionModel(
            "",
            null,
            MetaModelOptions(discriminator = MetaModelOptionsDiscriminator("testDiscriminator")),
            mutableListOf(refModel),
        )
        val constrainedModel = constrainMetaModel(mockedTypeMapping, mockedConstraints, context(metaModel))
        assertEquals(true, constrainedModel is ConstrainedUnionModel)
        assertEquals(
            "string",
            (constrainedModel.options.discriminator as? com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModelOptionsDiscriminator)?.type,
        )
    }

    // describe('constrain EnumModel')
    @Test
    fun `constrain EnumModel should constrain correctly`() {
        val metaModelValue = EnumValueModel("test", 123)
        val metaModel = EnumModel(
            "test",
            null,
            MetaModelOptions(const = MetaModelOptionsConst(123)),
            mutableListOf(metaModelValue),
        )
        val constrainedModel = constrainMetaModel(mockedTypeMapping, mockedConstraints, context(metaModel))
        assertEquals(true, constrainedModel is ConstrainedEnumModel)
        val enumModel = constrainedModel as ConstrainedEnumModel
        MockedConstraintsCalls.modelName.assertCalledTimes(1)
        MockedTypeMappingCalls.Enum.assertCalledTimes(1)
        assertEquals("test", enumModel.values[0].key)
        assertEquals(123, enumModel.values[0].value)
        assertEquals(123, enumModel.options.const?.originalInput)
    }

    // describe('constrain DictionaryModel')
    @Test
    fun `constrain DictionaryModel should constrain correctly`() {
        val stringModel = StringModel("", null, opts())
        val stringModel2 = StringModel("", null, opts())
        val metaModel = DictionaryModel("test", null, opts(), stringModel, stringModel2)
        val constrainedModel = constrainMetaModel(mockedTypeMapping, mockedConstraints, context(metaModel))
        assertEquals(true, constrainedModel is ConstrainedDictionaryModel)
        assertEquals(true, (constrainedModel as ConstrainedDictionaryModel).key is ConstrainedStringModel)
        assertEquals(true, constrainedModel.value is ConstrainedStringModel)
        MockedConstraintsCalls.modelName.assertCalledTimes(3)
        MockedTypeMappingCalls.Dictionary.assertCalledTimes(1)
        MockedTypeMappingCalls.String.assertCalledTimes(2)
    }

    @Test
    fun `constrain DictionaryModel should handle recursive models`() {
        val metaModel = DictionaryModel("test", null, opts(), placeHolderModel, placeHolderModel)
        metaModel.key = metaModel
        metaModel.value = metaModel
        val constrainedModel = constrainMetaModel(mockedTypeMapping, mockedConstraints, context(metaModel))
        assertEquals(true, constrainedModel is ConstrainedDictionaryModel)
    }

    // describe('constrain circular models')
    @Test
    fun `constrain circular models should handle recursive models`() {
        val stringModel = StringModel("c", null, opts())
        val unionA = UnionModel("a", null, opts(), mutableListOf(stringModel))
        val unionB = UnionModel("b", null, opts(), mutableListOf(stringModel))
        unionA.union.add(unionB)
        unionB.union.add(unionA)
        val constrainedModel = constrainMetaModel(
            mockedTypeMapping.copy(
                Union = { context -> context.constrainedModel.union.joinToString(" and ") { value -> value.type } },
            ),
            mockedConstraints,
            context(unionA),
            listOf(
                ConstrainedAnyModel::class,
                ConstrainedBooleanModel::class,
                ConstrainedFloatModel::class,
                ConstrainedIntegerModel::class,
                ConstrainedStringModel::class,
                ConstrainedReferenceModel::class,
                ConstrainedObjectModel::class,
                ConstrainedEnumModel::class,
                ConstrainedObjectModel::class,
                ConstrainedArrayModel::class,
                ConstrainedDictionaryModel::class,
                ConstrainedTupleModel::class,
            ),
        )
        assertEquals(true, constrainedModel is ConstrainedUnionModel)
        assertEquals("string and string and any", constrainedModel.type)
    }
}
