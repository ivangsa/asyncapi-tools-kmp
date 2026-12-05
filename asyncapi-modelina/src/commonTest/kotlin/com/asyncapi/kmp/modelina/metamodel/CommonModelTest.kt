package com.asyncapi.kmp.modelina.metamodel

import com.asyncapi.kmp.modelina.interpreter.ALL_TYPES
import com.asyncapi.kmp.modelina.interpreter.itemModel
import com.asyncapi.kmp.modelina.interpreter.tupleModels
import com.asyncapi.kmp.modelina.interpreter.typeValue
import com.asyncapi.kmp.modelina.testing.MockLogger
import com.asyncapi.kmp.modelina.util.Logger
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

// Port of test/models/CommonModel.spec.ts as behavior specs on the typed CommonModel (D20, R.004).
// Dropped: the `toCommonModel` of plain-object accessor tests ($id, enum, type x2, items x2, properties,
// additionalProperties x3, additionalItems x3, extend, originalInput): no property bag any more.

private fun obj(vararg pairs: Pair<String, Any?>): MutableMap<String, Any?> = linkedMapOf(*pairs)

private fun model(type: String? = null, id: String? = null): CommonModel =
    CommonModel().apply {
        setType(type)
        this.id = id
    }

private fun types(vararg names: String): TypeSpec = TypeSpec.Many(mutableListOf(*names))

/**
 * `jest.spyOn(CommonModel, 'mergeCommonModels')` replacement: every merge with a defined `mergeTo` logs
 * `Logger.debug('Merging model ...', mergeTo, mergeFrom, originalInput)` first.
 */
abstract class MergeSpy {
    private val logger = MockLogger()

    @BeforeTest
    fun spyOn() = Logger.setLogger(logger)

    @AfterTest
    fun clearAllMocks() = Logger.setLogger(null)

    fun assertMergeNotCalled() = logger.debugMock.assertCalledTimes(0)

    internal fun assertMergeNthCalledWith(n: Int, mergeTo: CommonModel, mergeFrom: CommonModel, originalInput: Any?) {
        val calls = logger.debugMock.calls
        assertTrue(calls.size >= n, "mergeCommonModels called ${calls.size} times")
        val args = calls[n - 1]
        assertSame(mergeTo, args[1])
        assertSame(mergeFrom, args[2])
        assertSame(originalInput, args[3])
    }
}

class CommonModelTest {
    class DeepCopy {
        @Test
        fun `should never return the same instance of properties`() {
            val d = model("string").apply { properties = linkedMapOf("test" to model("string")) }
            val d2 = d.deepCopy()
            d.properties!!["test"]!!.id = "test"
            assertEquals("test", d.properties!!["test"]!!.id)
            assertNotEquals("test", d2.properties!!["test"]!!.id)
        }

        @Test
        fun `should never return the same instance of items`() {
            val d = model("string").apply { items = Items.Tuple(mutableListOf(model("string"))) }
            val d2 = d.deepCopy()
            d.tupleModels!![0].id = "test"
            assertEquals("test", d.tupleModels!![0].id)
            assertNotEquals("test", d2.tupleModels!![0].id)
        }

        @Test
        fun `should keep cycles and shared models`() {
            val shared = model("string")
            val d = model("object").apply { properties = linkedMapOf("a" to shared, "b" to shared) }
            d.properties!!["self"] = d
            val copy = d.deepCopy()
            assertNotSame(d, copy)
            assertSame(copy, copy.properties!!["self"])
            assertSame(copy.properties!!["a"], copy.properties!!["b"])
            assertNotSame(shared, copy.properties!!["a"])
        }

        @Test
        fun `should keep const, enum and originalInput as is`() {
            // QUIRK Q12 (fixed): upstream deep-copies const
            val constValue = obj("a" to 1L)
            val input = obj("type" to "object")
            val d = model().apply {
                const = ConstValue(constValue)
                enum = mutableListOf("x")
                originalInput = input
            }
            val copy = d.deepCopy()
            assertSame(constValue, copy.const!!.value)
            assertSame(d.enum, copy.enum)
            assertSame(input, copy.originalInput)
        }
    }

    class MergeCommonModels {
        @Test
        fun `should handle recursive models`() {
            val doc = obj()
            var doc1 = model()
            doc1.properties = linkedMapOf("recursive" to doc1)
            val doc2 = model()
            doc2.properties = linkedMapOf("recursive" to doc2)
            doc1 = mergeCommonModels(doc1, doc2, doc)
            assertSame(doc1, doc1.properties!!["recursive"])
        }

        class Id {
            @Test
            fun `should be merged when only right side is defined`() {
                val doc1 = mergeCommonModels(model(), model(id = "test"), obj())
                assertEquals("test", doc1.id)
            }

            @Test
            fun `should not be merged when both sides are defined`() {
                val doc1 = mergeCommonModels(model(id = "temp"), model(id = "test"), obj())
                assertEquals("temp", doc1.id)
            }

            @Test
            fun `should not change if nothing is defined`() {
                assertNull(mergeCommonModels(model(), model(), obj()).id)
            }
        }

        class Required {
            @Test
            fun `should contain the same if right side is not defined`() {
                val doc1 = model().apply { required = mutableListOf("test") }
                assertEquals(listOf("test"), mergeCommonModels(doc1, model(), obj()).required?.toList())
            }

            @Test
            fun `should be merged when only right side is defined`() {
                val doc2 = model().apply { required = mutableListOf("test") }
                assertEquals(listOf("test"), mergeCommonModels(model(), doc2, obj()).required?.toList())
            }

            @Test
            fun `should be merged when both sides are defined`() {
                val doc1 = model().apply { required = mutableListOf("test") }
                val doc2 = model().apply { required = mutableListOf("test2") }
                assertEquals(listOf("test", "test2"), mergeCommonModels(doc1, doc2, obj()).required?.toList())
            }

            @Test
            fun `should only contain one if duplicate`() {
                val doc1 = model().apply { required = mutableListOf("test") }
                val doc2 = model().apply { required = mutableListOf("test") }
                assertEquals(listOf("test"), mergeCommonModels(doc1, doc2, obj()).required?.toList())
            }

            @Test
            fun `should not change if nothing is defined`() {
                assertNull(mergeCommonModels(model(), model(), obj()).required)
            }

            @Test
            fun `should not be merged when not constricting models`() {
                val doc2 = model().apply { required = mutableListOf("test") }
                assertNull(mergeCommonModels(model(), doc2, obj(), MergingOptions(constrictModels = false)).required)
            }
        }

        class Format {
            @Test
            fun `should be merged when only right side is defined`() {
                val doc2 = model().apply { format = "date-time" }
                assertEquals("date-time", mergeCommonModels(model(), doc2, obj()).format)
            }

            @Test
            fun `should not be merged when both sides are defined`() {
                val doc1 = model().apply { format = "date" }
                val doc2 = model().apply { format = "date-time" }
                assertEquals("date", mergeCommonModels(doc1, doc2, obj()).format)
            }

            @Test
            fun `should not change if nothing is defined`() {
                assertNull(mergeCommonModels(model(), model(), obj()).format)
            }
        }

        class Extend {
            @Test
            fun `should be merged when only right side is defined`() {
                val doc1 = model()
                val doc2 = model().apply { extend = mutableListOf(doc1) }
                val merged = mergeCommonModels(doc1, doc2, obj())
                assertSame(doc2.extend, merged.extend)
            }

            @Test
            fun `should be merged when both sides are defined`() {
                val merged = mergeCommonModels(model(id = "temp"), model(id = "test"), obj())
                assertNull(merged.extend)
            }

            @Test
            fun `should not change if nothing is defined`() {
                assertNull(mergeCommonModels(model(), model(), obj()).extend)
            }
        }

        class TypeProp {
            @Test
            fun `should be merged when only right side is defined`() {
                val doc2 = model("string")
                assertEquals("string", mergeCommonModels(model(), doc2, obj()).typeValue)
            }

            @Test
            fun `should be merged when both sides are defined`() {
                val doc1 = model("number")
                val doc2 = model("string")
                assertEquals(listOf("number", "string"), mergeCommonModels(doc1, doc2, obj()).typeValue)
            }

            @Test
            fun `should not change if nothing is defined`() {
                assertNull(mergeCommonModels(model(), model(), obj()).typeValue)
            }

            @Test
            fun `should share the type list of the right side when left side is undefined`() {
                val doc2 = model().apply { type = types("number", "string") }
                val merged = mergeCommonModels(model(), doc2, obj())
                merged.addTypes("boolean")
                assertEquals(listOf("number", "string", "boolean"), doc2.typeValue)
            }
        }

        class EnumProp {
            @Test
            fun `should be merged when only right side is defined`() {
                val doc2 = model().apply { enum = mutableListOf("string") }
                assertEquals(listOf<Any?>("string"), mergeCommonModels(model(), doc2, obj()).enum?.toList())
            }

            @Test
            fun `Should not contain duplicate values`() {
                val doc1 = model().apply { enum = mutableListOf("string") }
                val doc2 = model().apply { enum = mutableListOf("string") }
                assertEquals(listOf<Any?>("string"), mergeCommonModels(doc1, doc2, obj()).enum?.toList())
            }

            @Test
            fun `should be merged when both sides are defined`() {
                val doc1 = model().apply { enum = mutableListOf("number") }
                val doc2 = model().apply { enum = mutableListOf("string") }
                assertEquals(listOf<Any?>("number", "string"), mergeCommonModels(doc1, doc2, obj()).enum?.toList())
            }

            @Test
            fun `should not change if nothing is defined`() {
                assertNull(mergeCommonModels(model(), model(), obj()).enum)
            }
        }

        class Const {
            @Test
            fun `should keep a defined falsy const`() {
                // QUIRK Q13 (fixed): upstream `||` replaces falsy consts
                val doc1 = model().apply { const = ConstValue(false) }
                val doc2 = model().apply { const = ConstValue("x") }
                assertEquals(false, mergeCommonModels(doc1, doc2, obj()).const?.value)
            }

            @Test
            fun `should be merged when only right side is defined`() {
                val doc2 = model().apply { const = ConstValue(0L) }
                assertEquals(0L, mergeCommonModels(model(), doc2, obj()).const?.value)
            }
        }

        class ItemsProp {
            @Test
            fun `should be merged when only right side is defined`() {
                val item = model("string")
                val doc2 = model().apply { items = Items.Single(item) }
                assertSame(item, mergeCommonModels(model(), doc2, obj()).itemModel)
            }

            @Test
            fun `should be merged when only left side is defined`() {
                val doc1 = model().apply { items = Items.Single(model("string")) }
                assertEquals("string", mergeCommonModels(doc1, model(), obj()).itemModel?.typeValue)
            }

            @Test
            fun `should handle empty items`() {
                assertNull(mergeCommonModels(model(), model(), obj()).items)
            }

            @Test
            fun `should be merged when both sides are defined as schemas`() {
                val doc1 = model().apply { items = Items.Single(model("number")) }
                val doc2 = model().apply { items = Items.Single(model("string")) }
                assertEquals(listOf("number", "string"), mergeCommonModels(doc1, doc2, obj()).itemModel?.typeValue)
            }

            @Test
            fun `should not do anything if right side is an empty array`() {
                val doc1 = model().apply { items = Items.Single(model("number")) }
                val doc2 = model().apply { items = Items.Tuple(mutableListOf()) }
                assertEquals("number", mergeCommonModels(doc1, doc2, obj()).itemModel?.typeValue)
            }

            @Test
            fun `Should handle left side is a tuple and right side is not`() {
                val doc1 = model().apply { items = Items.Tuple(mutableListOf(model("number"))) }
                val doc2 = model().apply { items = Items.Single(model("string")) }
                assertEquals(listOf<Any?>("number"), mergeCommonModels(doc1, doc2, obj()).tupleModels?.map { it.typeValue })
            }

            @Test
            fun `Should handle right side is a tuple and left side is not`() {
                val doc1 = model().apply { items = Items.Single(model("number")) }
                val doc2 = model().apply { items = Items.Tuple(mutableListOf(model("string"))) }
                assertEquals(listOf<Any?>("string"), mergeCommonModels(doc1, doc2, obj()).tupleModels?.map { it.typeValue })
            }

            @Test
            fun `should be merged when both sides are defined as array of schemas with different lengths`() {
                val doc1 = model().apply { items = Items.Tuple(mutableListOf(model("number"))) }
                val doc2 = model().apply { items = Items.Tuple(mutableListOf(model("string"), model("boolean"))) }
                assertEquals(
                    listOf(listOf("number", "string"), "boolean"),
                    mergeCommonModels(doc1, doc2, obj()).tupleModels?.map { it.typeValue },
                )
            }

            @Test
            fun `should not change if nothing is defined`() {
                assertNull(mergeCommonModels(model(), model(), obj()).items)
            }
        }

        class Properties {
            @Test
            fun `should be merged when only right side is defined`() {
                val doc2 = model().apply { properties = linkedMapOf("testProp" to model("string")) }
                assertSame(doc2.properties, mergeCommonModels(model(), doc2, obj()).properties)
            }

            @Test
            fun `should be merged when both sides are defined`() {
                val doc1 = model().apply { properties = linkedMapOf("testProp2" to model("number")) }
                val doc2 = model().apply { properties = linkedMapOf("testProp" to model("string")) }
                val props = mergeCommonModels(doc1, doc2, obj()).properties!!
                assertEquals(listOf("testProp2", "testProp"), props.keys.toList())
                assertEquals("string", props["testProp"]?.typeValue)
                assertEquals("number", props["testProp2"]?.typeValue)
            }

            @Test
            fun `should be merged together when both sides are defined`() {
                val doc = obj()
                val doc1 = model().apply { properties = linkedMapOf("testProp" to model("number")) }
                val doc2 = model().apply { properties = linkedMapOf("testProp" to model("string")) }
                val prop = mergeCommonModels(doc1, doc2, doc).properties!!["testProp"]!!
                assertEquals(listOf("number", "string"), prop.typeValue)
                assertSame(doc, prop.originalInput)
            }

            @Test
            fun `should not change if nothing is defined`() {
                assertNull(mergeCommonModels(model(), model(), obj()).properties)
            }

            @Test
            fun `should not carry over properties to other models`() {
                val petModel = model("object", "Pet").apply {
                    discriminator = "petType"
                    properties = linkedMapOf("petType" to model("string", "PetType"), "name" to model("string"))
                }
                val cat = obj()
                val catModel = model()
                mergeCommonModels(catModel, petModel, cat)
                mergeCommonModels(
                    catModel,
                    model(id = "Cat").apply {
                        properties = linkedMapOf(
                            "petType" to model().apply { const = ConstValue("Cat") },
                            "huntingSkill" to model("string"),
                        )
                    },
                    cat,
                )

                val dog = obj()
                val dogModel = model()
                mergeCommonModels(dogModel, petModel, dog)
                mergeCommonModels(
                    dogModel,
                    model(id = "Dog").apply {
                        properties = linkedMapOf(
                            "petType" to model().apply { const = ConstValue("Dog") },
                            "packSize" to model("integer"),
                        )
                    },
                    dog,
                )

                val catProps = catModel.properties!!
                assertEquals("PetType", catProps["petType"]?.id)
                assertTrue(catProps.containsKey("name"))
                assertTrue(catProps.containsKey("huntingSkill"))
                assertFalse(catProps.containsKey("packSize"))

                val dogProps = dogModel.properties!!
                assertEquals("PetType", dogProps["petType"]?.id)
                assertTrue(dogProps.containsKey("name"))
                assertTrue(dogProps.containsKey("packSize"))
                assertFalse(dogProps.containsKey("huntingSkill"))
            }

            @Test
            fun `should not carry over properties to other models when mergeTo property is anonymous_schema`() {
                val petModel = model("object", "Pet").apply {
                    properties = linkedMapOf("breed" to model("string", "anonymous_schema_1"))
                }
                val cat = obj()
                val catModel = model()
                mergeCommonModels(catModel, petModel, cat)
                mergeCommonModels(
                    catModel,
                    model(id = "Cat").apply { properties = linkedMapOf("breed" to model("string", "CatBreed")) },
                    cat,
                )

                val dog = obj()
                val dogModel = model()
                mergeCommonModels(dogModel, petModel, dog)
                mergeCommonModels(
                    dogModel,
                    model(id = "Dog").apply { properties = linkedMapOf("breed" to model("string", "DogBreed")) },
                    dog,
                )

                assertEquals("CatBreed", catModel.properties?.get("breed")?.id)
                assertEquals("DogBreed", dogModel.properties?.get("breed")?.id)
            }

            @Test
            fun `should be merged when mergeTo property is anonymous_schema and mergeFrom property is not anonymous_schema`() {
                val mergeTo = model("object", "CloudEvent").apply {
                    properties = linkedMapOf("type" to model("string", "anonymous_schema_1"))
                }
                val mergeFrom = model("object", "Cat").apply {
                    properties = linkedMapOf("type" to model(id = "CatType").apply { const = ConstValue("Cat") })
                }
                val merged = mergeCommonModels(mergeTo, mergeFrom, obj())
                assertEquals("CatType", merged.properties?.get("type")?.id)
                assertEquals("Cat", merged.properties?.get("type")?.const?.value)
            }
        }

        class PatternProperties {
            @Test
            fun `should be merged when only right side is defined`() {
                val doc2 = model().apply { patternProperties = linkedMapOf("pattern1" to model("string")) }
                assertSame(doc2.patternProperties, mergeCommonModels(model(), doc2, obj()).patternProperties)
            }

            @Test
            fun `should be merged when both sides are defined`() {
                val doc1 = model().apply { patternProperties = linkedMapOf("pattern2" to model("number")) }
                val doc2 = model().apply { patternProperties = linkedMapOf("pattern1" to model("string")) }
                val patterns = mergeCommonModels(doc1, doc2, obj()).patternProperties!!
                assertEquals(setOf("pattern1", "pattern2"), patterns.keys)
                assertEquals("string", patterns["pattern1"]?.typeValue)
                assertEquals("number", patterns["pattern2"]?.typeValue)
            }

            @Test
            fun `should be merged together when both sides are defined`() {
                val doc = obj()
                val doc1 = model().apply { patternProperties = linkedMapOf("pattern1" to model("number")) }
                val doc2 = model().apply { patternProperties = linkedMapOf("pattern1" to model("string")) }
                val pattern = mergeCommonModels(doc1, doc2, doc).patternProperties!!["pattern1"]!!
                assertEquals(listOf("number", "string"), pattern.typeValue)
                assertSame(doc, pattern.originalInput)
            }

            @Test
            fun `should not change if nothing is defined`() {
                assertNull(mergeCommonModels(model(), model(), obj()).patternProperties)
            }
        }

        class AddPatternProperty : MergeSpy() {
            @Test
            fun `should add patternProperty to model`() {
                val patternPropertyModel = model(id = "test")
                val m = model()
                m.addPatternProperty("TestPattern", patternPropertyModel, obj())
                assertSame(patternPropertyModel, m.patternProperties?.get("TestPattern"))
                assertMergeNotCalled()
            }

            @Test
            fun `should merge additionalProperties together`() {
                val patternPropertyModel = model(id = "test")
                val input = obj()
                val m = model()
                m.addPatternProperty("TestPattern", patternPropertyModel, input)
                m.addPatternProperty("TestPattern", patternPropertyModel, input)
                assertSame(patternPropertyModel, m.patternProperties?.get("TestPattern"))
                assertMergeNthCalledWith(1, patternPropertyModel, patternPropertyModel, input)
            }
        }

        class AdditionalProperties {
            @Test
            fun `should be merged when only right side is defined`() {
                val doc2 = model().apply { additionalProperties = model("string") }
                assertSame(doc2.additionalProperties, mergeCommonModels(model(), doc2, obj()).additionalProperties)
            }

            @Test
            fun `should be merged together when both sides are defined`() {
                val doc = obj()
                val doc1 = model().apply { additionalProperties = model("number") }
                val doc2 = model().apply { additionalProperties = model("string") }
                val merged = mergeCommonModels(doc1, doc2, doc).additionalProperties!!
                assertEquals(listOf("number", "string"), merged.typeValue)
                assertSame(doc, merged.originalInput)
            }

            @Test
            fun `should not change if nothing is defined`() {
                assertNull(mergeCommonModels(model(), model(), obj()).additionalProperties)
            }
        }

        class AdditionalItems {
            @Test
            fun `should be merged when only right side is defined`() {
                val doc2 = model().apply { additionalItems = model("string") }
                assertSame(doc2.additionalItems, mergeCommonModels(model(), doc2, obj()).additionalItems)
            }

            @Test
            fun `should be merged together when both sides are defined`() {
                val doc = obj()
                val doc1 = model().apply { additionalItems = model("number") }
                val doc2 = model().apply { additionalItems = model("string") }
                val merged = mergeCommonModels(doc1, doc2, doc).additionalItems!!
                assertEquals(listOf("number", "string"), merged.typeValue)
                assertSame(doc, merged.originalInput)
            }

            @Test
            fun `should not change if nothing is defined`() {
                assertNull(mergeCommonModels(model(), model(), obj()).additionalItems)
            }
        }
    }

    class AddItem : MergeSpy() {
        @Test
        fun `should add items to model`() {
            val itemModel = model(id = "test")
            val m = model()
            m.addItem(itemModel, obj())
            assertSame(itemModel, m.itemModel)
            assertMergeNotCalled()
        }

        @Test
        fun `should merge items together`() {
            val itemModel = model(id = "test")
            val input = obj()
            val m = model().apply { items = Items.Single(itemModel) }
            m.addItem(itemModel, input)
            m.addItem(itemModel, input)
            assertSame(itemModel, m.itemModel)
            assertMergeNthCalledWith(1, itemModel, itemModel, input)
        }
    }

    class AddItemTuple : MergeSpy() {
        @Test
        fun `should add tuple item to model`() {
            val itemModel = model(id = "test")
            val m = model()
            m.addItemTuple(itemModel, obj(), 0)
            assertEquals(1, m.tupleModels?.size)
            assertSame(itemModel, m.tupleModels!![0])
            assertMergeNotCalled()
        }

        @Test
        fun `should merge tuple item if same index`() {
            val itemModel = model(id = "test")
            val input = obj()
            val m = model().apply { items = Items.Single(itemModel) }
            m.addItemTuple(itemModel, input, 0)
            m.addItemTuple(itemModel, input, 0)
            assertEquals(1, m.tupleModels?.size)
            assertSame(itemModel, m.tupleModels!![0])
            assertMergeNthCalledWith(1, itemModel, itemModel, input)
        }

        @Test
        fun `should fill index gaps with any-type models`() {
            // QUIRK Q14 (fixed): upstream leaves a hole (sparse array)
            val itemModel = model(id = "test")
            val m = model()
            m.addItemTuple(itemModel, obj(), 1)
            assertEquals(ALL_TYPES, m.tupleModels!![0].typeValue)
            assertSame(itemModel, m.tupleModels!![1])
        }
    }

    class AddProperty : MergeSpy() {
        @Test
        fun `should add property to model`() {
            val propertyModel = model(id = "test")
            val m = model()
            m.addProperty("test", propertyModel, obj())
            assertEquals(listOf("test"), m.properties?.keys?.toList())
            assertSame(propertyModel, m.properties!!["test"])
            assertMergeNotCalled()
        }

        @Test
        fun `should merge if already existing property`() {
            val propertyModel = model(id = "test")
            val input = obj()
            val m = model().apply { properties = linkedMapOf("test" to propertyModel) }
            m.addProperty("test", propertyModel, input)
            assertSame(propertyModel, m.properties!!["test"])
            assertMergeNthCalledWith(1, propertyModel, propertyModel, input)
        }
    }

    class AddExtendedModel {
        @Test
        fun `should extend model`() {
            val extendedModel = model(id = "test")
            val m = model()
            m.addExtendedModel(extendedModel)
            assertEquals(1, m.extend?.size)
            assertSame(extendedModel, m.extend!![0])
        }

        @Test
        fun `should ignore model if it has no $id`() {
            val m = model()
            m.addExtendedModel(model())
            assertNull(m.extend)
        }

        @Test
        fun `should ignore duplicate model $id`() {
            val extendedModel = model(id = "test")
            val m = model()
            m.addExtendedModel(extendedModel)
            m.addExtendedModel(extendedModel)
            assertEquals(1, m.extend?.size)
            assertSame(extendedModel, m.extend!![0])
        }
    }

    class SetTypes {
        @Test
        fun `should set multiple types`() {
            val m = model()
            m.setType(mutableListOf("type1", "type2"))
            assertEquals(listOf("type1", "type2"), m.typeValue)
        }

        @Test
        fun `should set array type as regular type with length 1`() {
            val m = model()
            m.setType(mutableListOf("type"))
            assertEquals("type", m.typeValue)
        }

        @Test
        fun `should set type undefined with array of length 0`() {
            val m = model()
            m.setType(mutableListOf())
            assertNull(m.typeValue)
        }

        @Test
        fun `should set type as is`() {
            val m = model()
            m.setType("type")
            assertEquals("type", m.typeValue)
        }

        @Test
        fun `should set type overwriting existing type`() {
            val m = model().apply { type = types("type1") }
            m.setType("type2")
            assertEquals("type2", m.typeValue)
        }

        @Test
        fun `should overwrite already sat type`() {
            val m = model()
            m.setType("type1")
            m.setType("type2")
            assertEquals("type2", m.typeValue)
        }
    }

    class AddAdditionalProperty : MergeSpy() {
        @Test
        fun `should add additionalProperties to model`() {
            val additionalPropertiesModel = model(id = "test")
            val m = model()
            m.addAdditionalProperty(additionalPropertiesModel, obj())
            assertSame(additionalPropertiesModel, m.additionalProperties)
            assertMergeNotCalled()
        }

        @Test
        fun `should merge additionalProperties together`() {
            val additionalPropertiesModel = model(id = "test")
            val input = obj()
            val m = model()
            m.addAdditionalProperty(additionalPropertiesModel, input)
            m.addAdditionalProperty(additionalPropertiesModel, input)
            assertSame(additionalPropertiesModel, m.additionalProperties)
            assertMergeNthCalledWith(1, additionalPropertiesModel, additionalPropertiesModel, input)
        }
    }

    class AddAdditionalItems : MergeSpy() {
        @Test
        fun `should add additionalItems to model`() {
            val additionalItemsModel = model(id = "test")
            val m = model()
            m.addAdditionalItems(additionalItemsModel, obj())
            assertSame(additionalItemsModel, m.additionalItems)
            assertMergeNotCalled()
        }

        @Test
        fun `should merge additionalItems together`() {
            val additionalItemsModel = model(id = "test")
            val input = obj()
            val m = model()
            m.addAdditionalItems(additionalItemsModel, input)
            m.addAdditionalItems(additionalItemsModel, input)
            assertSame(additionalItemsModel, m.additionalItems)
            assertMergeNthCalledWith(1, additionalItemsModel, additionalItemsModel, input)
        }
    }

    class AddEnum {
        @Test
        fun `should add enum`() {
            val m = model()
            m.addEnum("test")
            assertEquals(listOf<Any?>("test"), m.enum?.toList())
        }

        @Test
        fun `should not add enum if it already exist`() {
            val m = model()
            m.addEnum("test")
            m.addEnum("test")
            assertEquals(listOf<Any?>("test"), m.enum?.toList())
        }
    }

    class AddTypes {
        @Test
        fun `should add multiple types`() {
            val m = model()
            m.addTypes(listOf("type1", "type2"))
            assertEquals(listOf("type1", "type2"), m.typeValue)
        }

        @Test
        fun `should add type as is`() {
            val m = model()
            m.addTypes("type")
            assertEquals("type", m.typeValue)
        }

        @Test
        fun `should add type to existing type`() {
            val m = model().apply { type = types("type1") }
            m.addTypes("type2")
            assertEquals(listOf("type1", "type2"), m.typeValue)
        }

        @Test
        fun `should set an array when adding two types`() {
            val m = model()
            m.addTypes("type1")
            m.addTypes("type2")
            assertEquals(listOf("type1", "type2"), m.typeValue)
        }
    }

    class RemoveType {
        @Test
        fun `should remove single type`() {
            val m = model()
            m.addTypes("type1")
            m.removeType("type1")
            assertNull(m.typeValue)
        }

        @Test
        fun `should not remove non matching type`() {
            val m = model()
            m.addTypes("type")
            m.removeType("type1")
            assertEquals("type", m.typeValue)
        }

        @Test
        fun `should remove multiple types`() {
            val m = model()
            m.addTypes(listOf("type1", "type2"))
            m.removeType(types("type1", "type2"))
            assertNull(m.typeValue)
        }

        @Test
        fun `should not remove a type that only contains the removed type`() {
            // QUIRK Q9 (fixed): upstream substring match on a string type
            val m = model("xobjecty")
            m.removeType("object")
            assertEquals("xobjecty", m.typeValue)
        }
    }

    class RemoveEnum {
        @Test
        fun `should remove single enum`() {
            val m = model()
            m.addEnum("enum1")
            m.removeEnum("enum1")
            assertNull(m.enum)
        }

        @Test
        fun `should not remove non matching enum`() {
            val m = model()
            m.addEnum("enum")
            m.removeEnum("enum1")
            assertEquals(listOf<Any?>("enum"), m.enum?.toList())
        }

        @Test
        fun `should remove multiple enums`() {
            val m = model()
            m.addEnum("enum1")
            m.addEnum("enum2")
            m.removeEnum(listOf("enum1", "enum2"))
            assertNull(m.enum)
        }
    }

    class Helpers {
        class GetFromOriginalInput {
            @Test
            fun `should work`() {
                val doc = obj("type" to "string", "description" to "Some description")
                val d = model("string").apply { originalInput = doc }
                assertEquals("Some description", d.getFromOriginalInput("description"))
            }
        }

        class IsRequired {
            @Test
            fun `check that property is required`() {
                val d = model("object").apply {
                    properties = linkedMapOf("prop" to model("string"))
                    required = mutableListOf("prop")
                }
                assertEquals(true, d.isRequired("prop"))
                assertEquals(false, d.isRequired("propX"))
            }
        }
    }
}
