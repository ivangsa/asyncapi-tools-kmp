package com.asyncapi.kmp.modelina.metamodel

import com.asyncapi.kmp.modelina.constrain.ConstrainContext
import com.asyncapi.kmp.modelina.constrain.constrainMetaModel
import com.asyncapi.kmp.modelina.render.AbstractDependencyManager
import com.asyncapi.kmp.modelina.testing.mockedConstraints
import com.asyncapi.kmp.modelina.testing.mockedTypeMapping
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

// Port of test/models/ConstrainedMetaModel.spec.ts.
// Test names: describe block + `it` text (names repeat across describe blocks).
// `expect(dependencies[0]).toEqual(x)`: x is always the same instance here -> assertSame.
class ConstrainedMetaModelTest {
    private fun opts() = MetaModelOptions()

    /** `constrainMetaModel(mockedTypeMapping, mockedConstraints, { metaModel, constrainedName: '', options: undefined, dependencyManager: undefined as never })`. */
    private fun constrain(metaModel: MetaModel): ConstrainedMetaModel = constrainMetaModel(
        mockedTypeMapping,
        mockedConstraints,
        ConstrainContext<Any?, MetaModel, AbstractDependencyManager?>(
            metaModel = metaModel,
            constrainedName = "",
            options = null,
            dependencyManager = null,
        ),
    )

    // upstream builds a ConstrainedTestModel from `metaModel.options as any`; options types differ here, so via constrain
    @Test
    fun `should not carry over options from metaModel to constrainedModel`() {
        val metaModel = StringModel(
            "",
            null,
            MetaModelOptions(
                const = ConstOption(originalInput = "testConst"),
                discriminator = DiscriminatorOption(discriminator = "testDiscriminator"),
            ),
        )

        val constrainedTestModel = constrain(metaModel)

        assertEquals("testConst", constrainedTestModel.options.const?.originalInput)
        assertEquals("testDiscriminator", constrainedTestModel.options.discriminator?.discriminator)
        assertEquals(false, constrainedTestModel.options.const === constrain(metaModel).options.const)
    }

    @Test
    fun `constructor copies options, const and discriminator`() {
        val options = ConstrainedMetaModelOptions(
            const = ConstrainedConst("c", "v"),
            discriminator = ConstrainedDiscriminator("d", "t"),
        )
        val model = ConstrainedAnyModel("", null, options, "")
        assertEquals(false, model.options === options)
        assertEquals(false, model.options.const === options.const)
        assertEquals(false, model.options.discriminator === options.discriminator)
        assertEquals("v", model.options.const?.value)
        assertEquals("t", model.options.discriminator?.type)
    }

    // describe('ReferenceModel')
    @Test
    fun `ReferenceModel should return no dependencies`() {
        val stringModel = StringModel("", null, opts())
        val rawModel = ReferenceModel("", null, opts(), stringModel)

        val model = constrain(rawModel)
        val dependencies = model.getNearestDependencies()
        assertEquals(0, dependencies.size)
    }

    // describe('StringModel')
    @Test
    fun `StringModel should return no dependencies`() {
        val model = constrain(StringModel("", null, opts()))
        assertEquals(0, model.getNearestDependencies().size)
    }

    // describe('AnyModel')
    @Test
    fun `AnyModel should return no dependencies`() {
        val model = constrain(AnyModel("", null, opts()))
        assertEquals(0, model.getNearestDependencies().size)
    }

    // describe('FloatModel')
    @Test
    fun `FloatModel should return no dependencies`() {
        val model = constrain(FloatModel("", null, opts()))
        assertEquals(0, model.getNearestDependencies().size)
    }

    // describe('IntegerModel')
    @Test
    fun `IntegerModel should return no dependencies`() {
        val model = constrain(IntegerModel("", null, opts()))
        assertEquals(0, model.getNearestDependencies().size)
    }

    // describe('BooleanModel')
    @Test
    fun `BooleanModel should return no dependencies`() {
        val model = constrain(BooleanModel("", null, opts()))
        assertEquals(0, model.getNearestDependencies().size)
    }

    // describe('TupleModel')
    @Test
    fun `TupleModel should return all reference dependencies`() {
        val stringModel = StringModel("", null, opts())
        val referenceModel = ReferenceModel("", null, opts(), stringModel)
        val referenceTupleModel = TupleValueModel(0, referenceModel)
        val stringTupleModel = TupleValueModel(1, stringModel)
        val rawModel = TupleModel("test", null, opts(), mutableListOf(referenceTupleModel, stringTupleModel))

        val model = constrain(rawModel) as ConstrainedTupleModel
        val dependencies = model.getNearestDependencies()
        assertEquals(1, dependencies.size)
        assertSame(model.tuple[0].value, dependencies[0])
    }

    @Test
    fun `TupleModel should return inner reference dependencies`() {
        val stringModel = StringModel("", null, opts())
        val referenceModel = ReferenceModel("", null, opts(), stringModel)
        val unionModel = UnionModel("union", null, opts(), mutableListOf(stringModel, referenceModel))
        val unionTupleModel = TupleValueModel(0, unionModel)
        val stringTupleModel = TupleValueModel(1, stringModel)
        val rawModel = TupleModel("test", null, opts(), mutableListOf(unionTupleModel, stringTupleModel))
        val model = constrain(rawModel) as ConstrainedTupleModel
        val dependencies = model.getNearestDependencies()
        assertEquals(1, dependencies.size)
        assertSame((model.tuple[0].value as ConstrainedUnionModel).union[1], dependencies[0])
    }

    @Test
    fun `TupleModel should not return duplicate dependencies`() {
        val stringModel = StringModel("", null, opts())
        val referenceModel = ReferenceModel("", null, opts(), stringModel)
        val referenceTupleModel = TupleValueModel(0, referenceModel)
        val reference2TupleModel = TupleValueModel(1, referenceModel)
        val rawModel = TupleModel("test", null, opts(), mutableListOf(referenceTupleModel, reference2TupleModel))

        val model = constrain(rawModel) as ConstrainedTupleModel
        val dependencies = model.getNearestDependencies()
        assertEquals(1, dependencies.size)
    }

    @Test
    fun `TupleModel should not return duplicate dependencies when different reference instances`() {
        val stringModel = StringModel("", null, opts())
        val referenceModel = ReferenceModel("", null, opts(), stringModel)
        val referenceModel2 = ReferenceModel("", null, opts(), stringModel)
        val referenceTupleModel = TupleValueModel(0, referenceModel)
        val reference2TupleModel = TupleValueModel(1, referenceModel2)
        val rawModel = TupleModel("test", null, opts(), mutableListOf(referenceTupleModel, reference2TupleModel))

        val model = constrain(rawModel) as ConstrainedTupleModel
        val dependencies = model.getNearestDependencies()
        assertEquals(1, dependencies.size)
    }

    // describe('ObjectModel')
    @Test
    fun `ObjectModel should return inner reference dependencies`() {
        val stringModel = StringModel("", null, opts())
        val referenceModel = ReferenceModel("", null, opts(), stringModel)
        val unionModel = UnionModel("union", null, opts(), mutableListOf(stringModel, referenceModel))
        val unionObjectPropertyModel = ObjectPropertyModel("union", false, unionModel)
        val rawModel = ObjectModel("test", null, opts(), linkedMapOf("union" to unionObjectPropertyModel))

        val model = constrain(rawModel) as ConstrainedObjectModel
        val dependencies = model.getNearestDependencies()
        assertEquals(1, dependencies.size)
        assertSame((model.properties["union"]!!.property as ConstrainedUnionModel).union[1], dependencies[0])
    }

    @Test
    fun `ObjectModel should return property dependency even if the name is the same as property`() {
        val stringModel = StringModel("arrayProp", null, opts())
        val referenceModel = ReferenceModel("arrayProp", null, opts(), stringModel)
        val arrayModel = ArrayModel("arrayProp", null, opts(), referenceModel)
        val referenceArrayPropertyModel = ObjectPropertyModel("arrayProp", false, arrayModel)
        val rawModel = ObjectModel("test", null, opts(), linkedMapOf("arrayProp" to referenceArrayPropertyModel))

        val model = constrain(rawModel) as ConstrainedObjectModel
        val dependencies = model.getNearestDependencies()
        assertEquals(1, dependencies.size)
        assertSame((model.properties["arrayProp"]!!.property as ConstrainedArrayModel).valueModel, dependencies[0])
    }

    @Test
    fun `ObjectModel should return all reference dependencies`() {
        val stringModel = StringModel("", null, opts())
        val referenceModel = ReferenceModel("", null, opts(), stringModel)
        val referenceObjectPropertyModel = ObjectPropertyModel("reference", false, referenceModel)
        val stringObjectPropertyModel = ObjectPropertyModel("string", false, stringModel)
        val rawModel = ObjectModel(
            "test",
            null,
            opts(),
            linkedMapOf("reference" to referenceObjectPropertyModel, "string" to stringObjectPropertyModel),
        )

        val model = constrain(rawModel) as ConstrainedObjectModel
        val dependencies = model.getNearestDependencies()
        assertEquals(1, dependencies.size)
        assertSame(model.properties["reference"]!!.property, dependencies[0])
    }

    @Test
    fun `ObjectModel should not return self reference`() {
        val rawModel = ObjectModel("ObjectTest", null, opts(), LinkedHashMap())
        val referenceModel = ReferenceModel(rawModel.name, null, opts(), rawModel)
        val referenceObjectPropertyModel = ObjectPropertyModel("self", false, referenceModel)
        rawModel.properties["self"] = referenceObjectPropertyModel

        val model = constrain(rawModel) as ConstrainedObjectModel
        val dependencies = model.getNearestDependencies()
        assertEquals(0, dependencies.size)
    }

    @Test
    fun `ObjectModel should not return duplicate dependencies`() {
        val stringModel = StringModel("string", null, opts())
        val referenceModel = ReferenceModel("reference", null, opts(), stringModel)
        val referenceObjectPropertyModel = ObjectPropertyModel("reference", false, referenceModel)
        val reference2ObjectPropertyModel = ObjectPropertyModel("reference2", false, referenceModel)
        val rawModel = ObjectModel(
            "test",
            null,
            opts(),
            linkedMapOf("reference" to referenceObjectPropertyModel, "reference2" to reference2ObjectPropertyModel),
        )

        val model = constrain(rawModel) as ConstrainedObjectModel
        val dependencies = model.getNearestDependencies()
        assertEquals(1, dependencies.size)
        assertSame(model.properties["reference"]!!.property, dependencies[0])
    }

    @Test
    fun `ObjectModel should not return duplicate dependencies when different reference instances`() {
        val stringModel = StringModel("string", null, opts())
        val referenceModel = ReferenceModel("reference", null, opts(), stringModel)
        val referenceModel2 = ReferenceModel("reference", null, opts(), stringModel)
        val referenceObjectPropertyModel = ObjectPropertyModel("reference", false, referenceModel)
        val reference2ObjectPropertyModel = ObjectPropertyModel("reference2", false, referenceModel2)
        val rawModel = ObjectModel(
            "test",
            null,
            opts(),
            linkedMapOf("reference" to referenceObjectPropertyModel, "reference2" to reference2ObjectPropertyModel),
        )

        val model = constrain(rawModel) as ConstrainedObjectModel
        val dependencies = model.getNearestDependencies()
        assertEquals(1, dependencies.size)
        assertSame(model.properties["reference"]!!.property, dependencies[0])
    }

    // describe('ObjectModel') > describe('containsPropertyType')
    @Test
    fun `should find present property type and those who are not`() {
        val stringModel = ConstrainedStringModel("", null, ConstrainedMetaModelOptions(), "")
        val stringObjectPropertyModel = ConstrainedObjectPropertyModel("string", "", false, stringModel)
        val rawModel = ConstrainedObjectModel(
            "test",
            null,
            ConstrainedMetaModelOptions(),
            "",
            linkedMapOf("string" to stringObjectPropertyModel),
        )
        assertEquals(true, rawModel.containsPropertyType<ConstrainedStringModel>())
        assertEquals(false, rawModel.containsPropertyType<ConstrainedBooleanModel>())
    }

    // describe('EnumModel')
    @Test
    fun `EnumModel should return no dependencies`() {
        val referenceEnumValueModel = EnumValueModel("reference", "referenceModel")
        val stringEnumValueModel = EnumValueModel("string", "stringModel")
        val rawModel = EnumModel("test", null, opts(), mutableListOf(referenceEnumValueModel, stringEnumValueModel))

        val model = constrain(rawModel) as ConstrainedEnumModel
        val dependencies = model.getNearestDependencies()
        assertEquals(0, dependencies.size)
    }

    // describe('DictionaryModel')
    @Test
    fun `DictionaryModel should return all reference dependencies`() {
        val stringModel = StringModel("", null, opts())
        val referenceModel = ReferenceModel("", null, opts(), stringModel)
        val rawModel = DictionaryModel("test", null, opts(), referenceModel, stringModel)

        val model = constrain(rawModel) as ConstrainedDictionaryModel
        val dependencies = model.getNearestDependencies()
        assertEquals(1, dependencies.size)
        assertSame(model.key, dependencies[0])
    }

    @Test
    fun `DictionaryModel should return inner reference dependencies`() {
        val stringModel = StringModel("", null, opts())
        val referenceModel = ReferenceModel("", null, opts(), stringModel)
        val unionModel = UnionModel("union", null, opts(), mutableListOf(stringModel, referenceModel))
        val rawModel = DictionaryModel("test", null, opts(), unionModel, stringModel)

        val model = constrain(rawModel) as ConstrainedDictionaryModel
        val dependencies = model.getNearestDependencies()
        assertEquals(1, dependencies.size)
        assertSame((model.key as ConstrainedUnionModel).union[1], dependencies[0])
    }

    @Test
    fun `DictionaryModel should not return duplicate dependencies`() {
        val stringModel = StringModel("", null, opts())
        val referenceModel = ReferenceModel("", null, opts(), stringModel)
        val rawModel = DictionaryModel("test", null, opts(), referenceModel, referenceModel)

        val model = constrain(rawModel) as ConstrainedDictionaryModel
        val dependencies = model.getNearestDependencies()
        assertEquals(1, dependencies.size)
        assertSame(model.key, dependencies[0])
    }

    @Test
    fun `DictionaryModel should not return duplicate dependencies when different reference instances`() {
        val stringModel = StringModel("", null, opts())
        val referenceModel = ReferenceModel("", null, opts(), stringModel)
        val referenceModel2 = ReferenceModel("", null, opts(), stringModel)
        val rawModel = DictionaryModel("test", null, opts(), referenceModel, referenceModel2)

        val model = constrain(rawModel) as ConstrainedDictionaryModel
        val dependencies = model.getNearestDependencies()
        assertEquals(1, dependencies.size)
        assertSame(model.key, dependencies[0])
    }

    // describe('ArrayModel')
    @Test
    fun `ArrayModel should return all reference dependencies`() {
        val stringModel = StringModel("", null, opts())
        val referenceModel = ReferenceModel("", null, opts(), stringModel)
        val rawModel = ArrayModel("test", null, opts(), referenceModel)

        val model = constrain(rawModel) as ConstrainedArrayModel
        val dependencies = model.getNearestDependencies()
        assertEquals(1, dependencies.size)
        assertSame(model.valueModel, dependencies[0])
    }

    @Test
    fun `ArrayModel should return nothing if no references are used`() {
        val stringModel = StringModel("", null, opts())
        val rawModel = ArrayModel("", null, opts(), stringModel)

        val model = constrain(rawModel)
        val dependencies = model.getNearestDependencies()
        assertEquals(0, dependencies.size)
    }

    @Test
    fun `ArrayModel should return inner reference dependencies`() {
        val stringModel = StringModel("", null, opts())
        val referenceModel = ReferenceModel("", null, opts(), stringModel)
        val unionModel = UnionModel("union", null, opts(), mutableListOf(stringModel, referenceModel))
        val rawModel = ArrayModel("", null, opts(), unionModel)

        val model = constrain(rawModel) as ConstrainedArrayModel
        val dependencies = model.getNearestDependencies()
        assertEquals(1, dependencies.size)
        assertSame((model.valueModel as ConstrainedUnionModel).union[1], dependencies[0])
    }

    // describe('UnionModel')
    @Test
    fun `UnionModel should return all reference dependencies`() {
        val stringModel = StringModel("", null, opts())
        val referenceModel = ReferenceModel("", null, opts(), stringModel)
        val rawModel = UnionModel("test", null, opts(), mutableListOf(referenceModel, stringModel))

        val model = constrain(rawModel) as ConstrainedUnionModel
        val dependencies = model.getNearestDependencies()
        assertEquals(1, dependencies.size)
        assertSame(model.union[0], dependencies[0])
    }

    @Test
    fun `UnionModel should not return duplicate dependencies`() {
        val stringModel = StringModel("", null, opts())
        val referenceModel = ReferenceModel("", null, opts(), stringModel)
        val rawModel = UnionModel("test", null, opts(), mutableListOf(referenceModel, referenceModel))

        val model = constrain(rawModel) as ConstrainedUnionModel
        val dependencies = model.getNearestDependencies()
        assertEquals(1, dependencies.size)
        assertSame(model.union[0], dependencies[0])
    }

    @Test
    fun `UnionModel should handle shallow recursive models`() {
        val stringModel = StringModel("", null, opts())
        val referenceModel = ReferenceModel("", null, opts(), stringModel)
        val rawModel = UnionModel("test", null, opts(), mutableListOf(referenceModel))
        rawModel.union.add(rawModel)

        val model = constrain(rawModel) as ConstrainedUnionModel
        val dependencies = model.getNearestDependencies()
        assertEquals(1, dependencies.size)
        assertSame(model.union[0], dependencies[0])
    }

    @Test
    fun `UnionModel should handle deep recursive models`() {
        val stringModel = StringModel("", null, opts())
        val referenceModel = ReferenceModel("", null, opts(), stringModel)
        val rawModel = UnionModel("test", null, opts(), mutableListOf(stringModel, referenceModel))
        rawModel.union.add(rawModel)
        referenceModel.ref = rawModel

        val model = constrain(rawModel) as ConstrainedUnionModel
        val dependencies = model.getNearestDependencies()
        assertEquals(1, dependencies.size)
        assertSame(model.union[1], dependencies[0])
    }

    @Test
    fun `UnionModel should not return duplicate dependencies when different reference instances`() {
        val stringModel = StringModel("", null, opts())
        val referenceModel = ReferenceModel("", null, opts(), stringModel)
        val referenceModel2 = ReferenceModel("", null, opts(), stringModel)
        val rawModel = UnionModel("test", null, opts(), mutableListOf(referenceModel, referenceModel2))

        val model = constrain(rawModel) as ConstrainedUnionModel
        val dependencies = model.getNearestDependencies()
        assertEquals(1, dependencies.size)
        assertSame(model.union[0], dependencies[0])
    }
}
