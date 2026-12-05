package com.asyncapi.kmp.modelina.metamodel

import com.asyncapi.kmp.modelina.testing.MockLogger
import com.asyncapi.kmp.modelina.util.Logger
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

private fun obj(vararg pairs: Pair<String, Any?>): MutableMap<String, Any?> = linkedMapOf(*pairs)

/**
 * `jest.spyOn(CommonModel, 'mergeCommonModels')` replacement: every call with a defined `mergeTo` logs
 * `Logger.debug('Merging model ...', mergeTo, mergeFrom, originalInput)` first, so the debug log records the calls.
 */
abstract class MergeSpy {
    private val logger = MockLogger()

    @BeforeTest
    fun spyOn() = Logger.setLogger(logger)

    @AfterTest
    fun clearAllMocks() = Logger.setLogger(null)

    fun assertMergeNotCalled() = logger.debugMock.assertCalledTimes(0)

    fun assertMergeNthCalledWith(n: Int, vararg args: Any?) {
        assertTrue(logger.debugMock.calls.size >= n, "mergeCommonModels called ${logger.debugMock.calls.size} times")
        assertJsEquals(args.toList(), logger.debugMock.calls[n - 1].drop(1))
    }
}

class CommonModelTest {
    class Id {
        @Test
        fun `should return a string`() {
            val doc = obj("\$id" to "test")
            val d = CommonModel.toCommonModel(doc)
            assertNotNull(d.`$id`)
            assertIs<String>(d.`$id`)
            assertEquals(doc["\$id"], d.`$id`)
        }
    }

    class EnumProp {
        @Test
        fun `should return a number`() {
            val doc = obj("type" to "string", "enum" to mutableListOf("test"))
            val d = CommonModel.toCommonModel(doc)
            assertNotNull(d.enum)
            assertIs<List<*>>(d.enum)
            assertJsEquals(doc["enum"], d.enum)
        }
    }

    class TypeProp {
        @Test
        fun `should return a string`() {
            val doc = obj("type" to "string")
            val d = CommonModel.toCommonModel(doc)
            assertNotNull(d.type)
            assertIs<String>(d.type)
            assertEquals(doc["type"], d.type)
        }

        @Test
        fun `should return an array of strings`() {
            val doc = obj("type" to mutableListOf("number", "string"))
            val d = CommonModel.toCommonModel(doc)
            assertNotNull(d.type)
            assertIs<List<*>>(d.type)
            assertJsEquals(doc["type"], d.type)
        }
    }

    class Items {
        @Test
        fun `should return a CommonModel object`() {
            val doc = obj("items" to obj("type" to "string"))
            val d = CommonModel.toCommonModel(doc)
            assertNotNull(d.items)
            assertIs<CommonModel>(d.items)
            assertJsEquals(doc["items"], d.items)
        }

        @Test
        fun `should return an array of CommonModel objects`() {
            val doc = obj("items" to mutableListOf(obj("type" to "string"), obj("type" to "number")))
            val d = CommonModel.toCommonModel(doc)
            assertNotNull(d.items)
            assertIs<List<*>>(d.items)
            for ((i, s) in (d.items as List<*>).withIndex()) {
                assertIs<CommonModel>(s)
                assertJsEquals((doc["items"] as List<*>)[i], s)
            }
        }
    }

    class Properties {
        @Test
        fun `should return a map of CommonModel objects`() {
            val doc = obj("properties" to obj("test" to obj("type" to "string")))
            val d = CommonModel.toCommonModel(doc)
            assertNotNull(d.properties)
            assertIs<Map<*, *>>(d.properties)
            for (key in d.properties!!.keys) {
                val s = d.properties!![key]
                assertNotNull(s)
                assertIs<CommonModel>(s)
                assertJsEquals((doc["properties"] as Map<*, *>)[key], s)
            }
        }
    }

    class AdditionalProperties {
        @Test
        fun `should return a CommonModel object`() {
            val doc = obj("additionalProperties" to obj("type" to "string"))
            val d = CommonModel.toCommonModel(doc)
            assertNotNull(d.additionalProperties)
            assertIs<CommonModel>(d.additionalProperties)
            assertJsEquals(doc["additionalProperties"], d.additionalProperties)
        }

        @Test
        fun `should return a boolean`() {
            val doc = obj("additionalProperties" to true)
            val d = CommonModel.toCommonModel(doc)
            // untyped access: the TS type says CommonModel, the value is a boolean
            assertNotNull(d["additionalProperties"])
            assertIs<Boolean>(d["additionalProperties"])
            assertEquals(doc["additionalProperties"], d["additionalProperties"])
        }

        @Test
        fun `should return undefined when not defined`() {
            val doc = obj()
            val d = CommonModel.toCommonModel(doc)
            assertNull(d.additionalProperties)
        }
    }

    class AdditionalItems {
        @Test
        fun `should return a CommonModel object`() {
            val doc = obj("additionalItems" to obj("type" to "string"))
            val d = CommonModel.toCommonModel(doc)
            assertIs<CommonModel>(d)
            assertNotNull(d.additionalItems)
            assertIs<CommonModel>(d.additionalItems)
            assertJsEquals(doc["additionalItems"], d.additionalItems)
        }

        @Test
        fun `should return undefined when not defined`() {
            val doc = obj()
            val d = CommonModel.toCommonModel(doc)
            assertIs<CommonModel>(d)
            assertNull(d.additionalItems)
        }

        @Test
        fun `should return undefined when undefined`() {
            // `{ additionalItems: undefined }`: map-contract maps cannot hold undefined (absent key)
            val doc = obj()
            val d = CommonModel.toCommonModel(doc)
            assertIs<CommonModel>(d)
            assertNull(d.additionalItems)
        }
    }

    class Extend {
        @Test
        fun `should return a string`() {
            val doc = obj("extend" to "reference")
            val d = CommonModel.toCommonModel(doc)
            // untyped access: the TS type says CommonModel[], the value is a string
            assertNotNull(d["extend"])
            assertIs<String>(d["extend"])
            assertEquals(doc["extend"], d["extend"])
        }
    }

    class OriginalInput {
        @Test
        fun `should return the input as is`() {
            val doc = obj("originalInput" to obj("type" to "string", "minLength" to 2L))
            val d = CommonModel.toCommonModel(doc)
            assertNotNull(d.originalInput)
            assertJsEquals(doc["originalInput"], d.originalInput)
        }
    }

    class ToCommonModel {
        @Test
        fun `should never return the same instance of properties`() {
            val doc = obj("type" to "string", "properties" to obj("test" to obj("type" to "string")))
            val d = CommonModel.toCommonModel(doc)
            val d2 = CommonModel.toCommonModel(d)
            d.properties!!["test"]!!.`$id` = "test"
            assertEquals("test", d.properties!!["test"]!!.`$id`)
            assertNotEquals("test", d2.properties!!["test"]!!.`$id`)
        }

        @Test
        fun `should never return the same instance of items`() {
            val doc = obj("type" to "string", "items" to mutableListOf(obj("type" to "string")))
            val d = CommonModel.toCommonModel(doc)
            val d2 = CommonModel.toCommonModel(d)
            @Suppress("UNCHECKED_CAST")
            val dItems = d.items as List<CommonModel>
            @Suppress("UNCHECKED_CAST")
            val d2Items = d2.items as List<CommonModel>
            dItems[0].`$id` = "test"
            assertEquals("test", dItems[0].`$id`)
            assertNotEquals("test", d2Items[0].`$id`)
        }
    }

    class MergeCommonModels {
        @Test
        fun `should handle recursive models`() {
            val doc = obj()
            var doc1 = CommonModel.toCommonModel(doc)
            doc1.properties = linkedMapOf("recursive" to doc1)
            val doc2 = CommonModel.toCommonModel(doc)
            doc2.properties = linkedMapOf("recursive" to doc2)
            doc1 = CommonModel.mergeCommonModels(doc1, doc2, doc)
            assertNotNull(doc1.properties)
            assertNotNull(doc1.properties!!["recursive"])
            assertJsEquals(doc1, doc1.properties!!["recursive"])
        }

        class Id {
            @Test
            fun `should be merged when only right side is defined`() {
                val doc = obj()
                var doc1 = CommonModel.toCommonModel(doc)
                val doc2 = CommonModel.toCommonModel(doc)
                doc2.`$id` = "test"
                doc1 = CommonModel.mergeCommonModels(doc1, doc2, doc)
                assertEquals(doc2.`$id`, doc1.`$id`)
            }

            @Test
            fun `should not be merged when both sides are defined`() {
                val doc = obj()
                var doc1 = CommonModel.toCommonModel(doc)
                val doc2 = CommonModel.toCommonModel(doc)
                doc2.`$id` = "test"
                doc1.`$id` = "temp"
                doc1 = CommonModel.mergeCommonModels(doc1, doc2, doc)
                assertNotEquals(doc2.`$id`, doc1.`$id`)
                assertEquals("temp", doc1.`$id`)
            }

            @Test
            fun `should not change if nothing is defined`() {
                val doc = obj()
                var doc1 = CommonModel.toCommonModel(doc)
                val doc2 = CommonModel.toCommonModel(doc)
                doc1 = CommonModel.mergeCommonModels(doc1, doc2, doc)
                assertNull(doc1.`$id`)
            }
        }

        class Required {
            @Test
            fun `should contain the same if right side is not defined`() {
                val doc = obj()
                var doc1 = CommonModel.toCommonModel(doc)
                val doc2 = CommonModel.toCommonModel(doc)
                doc1.required = mutableListOf("test")
                doc1 = CommonModel.mergeCommonModels(doc1, doc2, doc)
                assertJsEquals(listOf("test"), doc1.required)
            }

            @Test
            fun `should be merged when only right side is defined`() {
                val doc = obj()
                var doc1 = CommonModel.toCommonModel(doc)
                val doc2 = CommonModel.toCommonModel(doc)
                doc2.required = mutableListOf("test")
                doc1 = CommonModel.mergeCommonModels(doc1, doc2, doc)
                assertJsEquals(doc2.required, doc1.required)
            }

            @Test
            fun `should be merged when both sides are defined`() {
                val doc = obj()
                var doc1 = CommonModel.toCommonModel(doc)
                val doc2 = CommonModel.toCommonModel(doc)
                doc1.required = mutableListOf("test")
                doc2.required = mutableListOf("test2")
                doc1 = CommonModel.mergeCommonModels(doc1, doc2, doc)
                assertJsEquals(listOf("test", "test2"), doc1.required)
            }

            @Test
            fun `should only contain one if duplicate`() {
                val doc = obj()
                var doc1 = CommonModel.toCommonModel(doc)
                val doc2 = CommonModel.toCommonModel(doc)
                doc1.required = mutableListOf("test")
                doc2.required = mutableListOf("test")
                doc1 = CommonModel.mergeCommonModels(doc1, doc2, doc)
                assertJsEquals(listOf("test"), doc1.required)
            }

            @Test
            fun `should not change if nothing is defined`() {
                val doc = obj()
                var doc1 = CommonModel.toCommonModel(doc)
                val doc2 = CommonModel.toCommonModel(doc)
                doc1 = CommonModel.mergeCommonModels(doc1, doc2, doc)
                assertNull(doc1.required)
            }
        }

        class Format {
            @Test
            fun `should be merged when only right side is defined`() {
                val doc = obj()
                var doc1 = CommonModel.toCommonModel(doc)
                val doc2 = CommonModel.toCommonModel(doc)
                doc2.format = "date-time"
                doc1 = CommonModel.mergeCommonModels(doc1, doc2, doc)
                assertEquals(doc2.format, doc1.format)
            }

            @Test
            fun `should not be merged when both sides are defined`() {
                val doc = obj()
                var doc1 = CommonModel.toCommonModel(doc)
                val doc2 = CommonModel.toCommonModel(doc)
                doc2.format = "date-time"
                doc1.format = "date"
                doc1 = CommonModel.mergeCommonModels(doc1, doc2, doc)
                assertNotEquals(doc2.format, doc1.format)
                assertEquals("date", doc1.format)
            }

            @Test
            fun `should not change if nothing is defined`() {
                val doc = obj()
                var doc1 = CommonModel.toCommonModel(doc)
                val doc2 = CommonModel.toCommonModel(doc)
                doc1 = CommonModel.mergeCommonModels(doc1, doc2, doc)
                assertNull(doc1.format)
            }
        }

        class Extend {
            @Test
            fun `should be merged when only right side is defined`() {
                val doc = obj()
                var doc1 = CommonModel.toCommonModel(doc)
                val doc2 = CommonModel.toCommonModel(doc)
                doc2.extend = mutableListOf(doc1)
                doc1 = CommonModel.mergeCommonModels(doc1, doc2, doc)
                assertJsEquals(doc2.extend, doc1.extend)
            }

            @Test
            fun `should be merged when both sides are defined`() {
                val doc = obj()
                var doc1 = CommonModel.toCommonModel(doc)
                val doc2 = CommonModel.toCommonModel(doc)
                doc2.`$id` = "test"
                doc1.`$id` = "temp"
                doc1 = CommonModel.mergeCommonModels(doc1, doc2, doc)
                assertJsEquals(doc2.extend, doc1.extend)
            }

            @Test
            fun `should not change if nothing is defined`() {
                val doc = obj()
                var doc1 = CommonModel.toCommonModel(doc)
                val doc2 = CommonModel.toCommonModel(doc)
                doc1 = CommonModel.mergeCommonModels(doc1, doc2, doc)
                assertNull(doc1.extend)
            }
        }

        class TypeProp {
            @Test
            fun `should be merged when only right side is defined`() {
                val doc = obj()
                var doc1 = CommonModel.toCommonModel(doc)
                val doc2 = CommonModel.toCommonModel(doc)
                doc2.type = mutableListOf("string")
                doc1 = CommonModel.mergeCommonModels(doc1, doc2, doc)
                assertJsEquals(doc2.type, doc1.type)
            }

            @Test
            fun `should be merged when both sides are defined`() {
                val doc = obj()
                var doc1 = CommonModel.toCommonModel(doc)
                val doc2 = CommonModel.toCommonModel(doc)
                doc2.type = mutableListOf("string")
                doc1.type = mutableListOf("number")
                doc1 = CommonModel.mergeCommonModels(doc1, doc2, doc)
                assertJsEquals(listOf("number", "string"), doc1.type)
            }

            @Test
            fun `should not change if nothing is defined`() {
                val doc = obj()
                var doc1 = CommonModel.toCommonModel(doc)
                val doc2 = CommonModel.toCommonModel(doc)
                doc1 = CommonModel.mergeCommonModels(doc1, doc2, doc)
                assertNull(doc1.extend)
            }
        }

        class EnumProp {
            @Test
            fun `should be merged when only right side is defined`() {
                val doc = obj()
                var doc1 = CommonModel.toCommonModel(doc)
                val doc2 = CommonModel.toCommonModel(doc)
                doc2.enum = mutableListOf("string")
                doc1 = CommonModel.mergeCommonModels(doc1, doc2, doc)
                assertJsEquals(doc2.enum, doc1.enum)
            }

            @Test
            fun `Should not contain duplicate values`() {
                val doc = obj()
                var doc1 = CommonModel.toCommonModel(doc)
                val doc2 = CommonModel.toCommonModel(doc)
                doc2.enum = mutableListOf("string")
                doc1.enum = mutableListOf("string")
                doc1 = CommonModel.mergeCommonModels(doc1, doc2, doc)
                assertJsEquals(listOf("string"), doc1.enum)
            }

            @Test
            fun `should be merged when both sides are defined`() {
                val doc = obj()
                var doc1 = CommonModel.toCommonModel(doc)
                val doc2 = CommonModel.toCommonModel(doc)
                doc2.enum = mutableListOf("string")
                doc1.enum = mutableListOf("number")
                doc1 = CommonModel.mergeCommonModels(doc1, doc2, doc)
                assertJsEquals(listOf("number", "string"), doc1.enum)
            }

            @Test
            fun `should not change if nothing is defined`() {
                val doc = obj()
                var doc1 = CommonModel.toCommonModel(doc)
                val doc2 = CommonModel.toCommonModel(doc)
                doc1 = CommonModel.mergeCommonModels(doc1, doc2, doc)
                assertNull(doc1.enum)
            }
        }

        class Items {
            @Test
            fun `should be merged when only right side is defined`() {
                val doc = obj()
                var doc1 = CommonModel.toCommonModel(doc)
                val doc2 = CommonModel.toCommonModel(doc)
                doc2.items = CommonModel.toCommonModel(obj("type" to "string"))
                doc1 = CommonModel.mergeCommonModels(doc1, doc2, doc)
                assertJsEquals(doc2.items, doc1.items)
            }

            @Test
            fun `should be merged when only left side is defined`() {
                val doc = obj()
                var doc1 = CommonModel.toCommonModel(doc)
                val doc2 = CommonModel.toCommonModel(doc)
                doc1.items = CommonModel.toCommonModel(obj("type" to "string"))
                doc1 = CommonModel.mergeCommonModels(doc1, doc2, doc)
                assertJsMatchObject(obj("type" to "string"), doc1.items)
            }

            @Test
            fun `should handle empty items`() {
                val doc = obj()
                var doc1 = CommonModel.toCommonModel(doc)
                val doc2 = CommonModel.toCommonModel(doc)
                doc1 = CommonModel.mergeCommonModels(doc1, doc2, doc)
                assertNull(doc1.items)
            }

            @Test
            fun `should be merged when both sides are defined as schemas`() {
                val doc = obj()
                var doc1 = CommonModel.toCommonModel(doc)
                val doc2 = CommonModel.toCommonModel(doc)
                doc2.items = CommonModel.toCommonModel(obj("type" to "string"))
                doc1.items = CommonModel.toCommonModel(obj("type" to "number"))
                doc1 = CommonModel.mergeCommonModels(doc1, doc2, doc)
                assertJsMatchObject(obj("type" to listOf("number", "string")), doc1.items)
            }

            @Test
            fun `should not do anything if right side is an empty array`() {
                val doc = obj()
                var doc1 = CommonModel.toCommonModel(doc)
                val doc2 = CommonModel.toCommonModel(doc)
                doc2.items = mutableListOf<CommonModel>()
                doc1.items = CommonModel.toCommonModel(obj("type" to "number"))
                doc1 = CommonModel.mergeCommonModels(doc1, doc2, doc)
                assertJsMatchObject(obj("type" to "number"), doc1.items)
            }

            @Test
            fun `Should handle left side is a tuple and right side is not`() {
                val doc = obj()
                var doc1 = CommonModel.toCommonModel(doc)
                val doc2 = CommonModel.toCommonModel(doc)
                doc2.items = CommonModel.toCommonModel(obj("type" to "string"))
                doc1.items = mutableListOf(CommonModel.toCommonModel(obj("type" to "number")))
                doc1 = CommonModel.mergeCommonModels(doc1, doc2, doc)
                assertJsMatchObject(listOf(obj("type" to "number")), doc1.items)
            }

            @Test
            fun `Should handle right side is a tuple and left side is not`() {
                val doc = obj()
                var doc1 = CommonModel.toCommonModel(doc)
                val doc2 = CommonModel.toCommonModel(doc)
                doc2.items = mutableListOf(CommonModel.toCommonModel(obj("type" to "string")))
                doc1.items = CommonModel.toCommonModel(obj("type" to "number"))
                doc1 = CommonModel.mergeCommonModels(doc1, doc2, doc)
                assertJsMatchObject(listOf(obj("type" to "string")), doc1.items)
            }

            @Test
            fun `should be merged when both sides are defined as array of schemas with different lengths`() {
                val doc = obj()
                var doc1 = CommonModel.toCommonModel(doc)
                val doc2 = CommonModel.toCommonModel(doc)
                doc2.items = mutableListOf(
                    CommonModel.toCommonModel(obj("type" to "string")),
                    CommonModel.toCommonModel(obj("type" to "boolean")),
                )
                doc1.items = mutableListOf(CommonModel.toCommonModel(obj("type" to "number")))
                doc1 = CommonModel.mergeCommonModels(doc1, doc2, doc)
                assertJsMatchObject(
                    listOf(obj("type" to listOf("number", "string")), obj("type" to "boolean")),
                    doc1.items,
                )
            }

            @Test
            fun `should not change if nothing is defined`() {
                val doc = obj()
                var doc1 = CommonModel.toCommonModel(doc)
                val doc2 = CommonModel.toCommonModel(doc)
                doc1 = CommonModel.mergeCommonModels(doc1, doc2, doc)
                assertNull(doc1.items)
            }
        }

        class Properties {
            @Test
            fun `should be merged when only right side is defined`() {
                val doc = obj()
                var doc1 = CommonModel.toCommonModel(doc)
                val doc2 = CommonModel.toCommonModel(doc)
                doc2.properties = linkedMapOf("testProp" to CommonModel.toCommonModel(obj("type" to "string")))
                doc1 = CommonModel.mergeCommonModels(doc1, doc2, doc)
                assertJsEquals(doc2.properties, doc1.properties)
            }

            @Test
            fun `should be merged when both sides are defined`() {
                val doc = obj()
                var doc1 = CommonModel.toCommonModel(doc)
                val doc2 = CommonModel.toCommonModel(doc)
                doc2.properties = linkedMapOf("testProp" to CommonModel.toCommonModel(obj("type" to "string")))
                doc1.properties = linkedMapOf("testProp2" to CommonModel.toCommonModel(obj("type" to "number")))
                doc1 = CommonModel.mergeCommonModels(doc1, doc2, doc)
                assertJsEquals(
                    obj("testProp" to obj("type" to "string"), "testProp2" to obj("type" to "number")),
                    doc1.properties,
                )
            }

            @Test
            fun `should be merged together when both sides are defined`() {
                val doc = obj()
                var doc1 = CommonModel.toCommonModel(doc)
                val doc2 = CommonModel.toCommonModel(doc)
                doc2.properties = linkedMapOf("testProp" to CommonModel.toCommonModel(obj("type" to "string")))
                doc1.properties = linkedMapOf("testProp" to CommonModel.toCommonModel(obj("type" to "number")))
                doc1 = CommonModel.mergeCommonModels(doc1, doc2, doc)
                assertJsEquals(
                    obj("testProp" to obj("type" to listOf("number", "string"), "originalInput" to obj())),
                    doc1.properties,
                )
            }

            @Test
            fun `should not change if nothing is defined`() {
                val doc = obj()
                var doc1 = CommonModel.toCommonModel(doc)
                val doc2 = CommonModel.toCommonModel(doc)
                doc1 = CommonModel.mergeCommonModels(doc1, doc2, doc)
                assertNull(doc1.properties)
            }

            @Test
            fun `should not carry over properties to other models`() {
                val petModel = CommonModel.toCommonModel(
                    obj(
                        "title" to "Pet",
                        "type" to "object",
                        "discriminator" to "petType",
                        "properties" to obj(
                            "petType" to obj("\$id" to "PetType", "type" to "string"),
                            "name" to obj("type" to "string"),
                        ),
                    ),
                )

                val cat = obj()
                val catModel = CommonModel.toCommonModel(cat)
                CommonModel.mergeCommonModels(catModel, petModel, cat)
                CommonModel.mergeCommonModels(
                    catModel,
                    CommonModel.toCommonModel(
                        obj(
                            "title" to "Cat",
                            "properties" to obj(
                                "petType" to obj("const" to "Cat"),
                                "huntingSkill" to obj("type" to "string"),
                            ),
                        ),
                    ),
                    cat,
                )

                val dog = obj()
                val dogModel = CommonModel.toCommonModel(dog)
                CommonModel.mergeCommonModels(dogModel, petModel, dog)
                CommonModel.mergeCommonModels(
                    dogModel,
                    CommonModel.toCommonModel(
                        obj(
                            "title" to "Dog",
                            "properties" to obj(
                                "petType" to obj("const" to "Dog"),
                                "packSize" to obj("type" to "integer"),
                            ),
                        ),
                    ),
                    dog,
                )

                assertTrue(catModel.properties!!.containsKey("petType"))
                assertEquals("PetType", catModel.properties?.get("petType")?.`$id`)
                assertTrue(catModel.properties!!.containsKey("name"))
                assertTrue(catModel.properties!!.containsKey("huntingSkill"))
                assertFalse(catModel.properties!!.containsKey("packSize"))

                assertTrue(dogModel.properties!!.containsKey("petType"))
                assertEquals("PetType", dogModel.properties?.get("petType")?.`$id`)
                assertTrue(dogModel.properties!!.containsKey("name"))
                assertTrue(dogModel.properties!!.containsKey("packSize"))
                assertFalse(dogModel.properties!!.containsKey("huntingSkill"))
            }

            @Test
            fun `should not carry over properties to other models when mergeTo property is anonymous_schema`() {
                val pet = obj(
                    "title" to "Pet",
                    "type" to "object",
                    "properties" to obj(
                        "breed" to obj("\$id" to "anonymous_schema_1", "type" to "string"),
                    ),
                )
                val petModel = CommonModel.toCommonModel(pet)

                val cat = obj()
                val catModel = CommonModel.toCommonModel(cat)
                CommonModel.mergeCommonModels(catModel, petModel, cat)
                CommonModel.mergeCommonModels(
                    catModel,
                    CommonModel.toCommonModel(
                        obj(
                            "title" to "Cat",
                            "properties" to obj(
                                "breed" to obj("\$id" to "CatBreed", "type" to "string"),
                            ),
                        ),
                    ),
                    cat,
                )

                val dog = obj()
                val dogModel = CommonModel.toCommonModel(dog)
                CommonModel.mergeCommonModels(dogModel, petModel, dog)
                CommonModel.mergeCommonModels(
                    dogModel,
                    CommonModel.toCommonModel(
                        obj(
                            "title" to "Dog",
                            "properties" to obj(
                                "breed" to obj("\$id" to "DogBreed", "type" to "string"),
                            ),
                        ),
                    ),
                    dog,
                )

                assertTrue(catModel.properties!!.containsKey("breed"))
                assertEquals("CatBreed", catModel.properties?.get("breed")?.`$id`)

                assertTrue(dogModel.properties!!.containsKey("breed"))
                assertEquals("DogBreed", dogModel.properties?.get("breed")?.`$id`)
            }

            @Test
            fun `should be merged when mergeTo property is anonymous_schema and mergeFrom property is not anonymous_schema`() {
                val doc = obj(
                    "\$id" to "CloudEvent",
                    "type" to "object",
                    "properties" to obj(
                        "type" to obj("\$id" to "anonymous_schema_1", "type" to "string"),
                    ),
                )
                val mergeTo = CommonModel.toCommonModel(doc)
                val mergeFrom = CommonModel.toCommonModel(
                    obj(
                        "\$id" to "Cat",
                        "type" to "object",
                        "properties" to obj(
                            "type" to obj("\$id" to "CatType", "const" to "Cat"),
                        ),
                    ),
                )
                val merged = CommonModel.mergeCommonModels(mergeTo, mergeFrom, doc)
                assertTrue(merged.properties?.get("type")?.`$id`!!.contains("CatType"))
            }
        }

        class PatternProperties {
            @Test
            fun `should be merged when only right side is defined`() {
                val doc = obj()
                var doc1 = CommonModel.toCommonModel(doc)
                val doc2 = CommonModel.toCommonModel(doc)
                doc2.patternProperties = linkedMapOf("pattern1" to CommonModel.toCommonModel(obj("type" to "string")))
                doc1 = CommonModel.mergeCommonModels(doc1, doc2, doc)
                assertJsEquals(doc2.patternProperties, doc1.patternProperties)
            }

            @Test
            fun `should be merged when both sides are defined`() {
                val doc = obj()
                var doc1 = CommonModel.toCommonModel(doc)
                val doc2 = CommonModel.toCommonModel(doc)
                doc2.patternProperties = linkedMapOf("pattern1" to CommonModel.toCommonModel(obj("type" to "string")))
                doc1.patternProperties = linkedMapOf("pattern2" to CommonModel.toCommonModel(obj("type" to "number")))
                doc1 = CommonModel.mergeCommonModels(doc1, doc2, doc)
                assertJsEquals(
                    obj("pattern1" to obj("type" to "string"), "pattern2" to obj("type" to "number")),
                    doc1.patternProperties,
                )
            }

            @Test
            fun `should be merged together when both sides are defined`() {
                val doc = obj()
                var doc1 = CommonModel.toCommonModel(doc)
                val doc2 = CommonModel.toCommonModel(doc)
                doc2.patternProperties = linkedMapOf("pattern1" to CommonModel.toCommonModel(obj("type" to "string")))
                doc1.patternProperties = linkedMapOf("pattern1" to CommonModel.toCommonModel(obj("type" to "number")))
                doc1 = CommonModel.mergeCommonModels(doc1, doc2, doc)
                assertJsEquals(
                    obj("pattern1" to obj("type" to listOf("number", "string"), "originalInput" to obj())),
                    doc1.patternProperties,
                )
            }

            @Test
            fun `should not change if nothing is defined`() {
                val doc = obj()
                var doc1 = CommonModel.toCommonModel(doc)
                val doc2 = CommonModel.toCommonModel(doc)
                doc1 = CommonModel.mergeCommonModels(doc1, doc2, doc)
                assertNull(doc1.patternProperties)
            }
        }

        class AddPatternProperty : MergeSpy() {
            @Test
            fun `should add patternProperty to model`() {
                val patternPropertyModel = CommonModel()
                val pattern = "TestPattern"
                patternPropertyModel.`$id` = "test"
                val model = CommonModel()
                model.addPatternProperty(pattern, patternPropertyModel, obj())
                assertJsEquals(obj("TestPattern" to patternPropertyModel), model.patternProperties)
                assertMergeNotCalled()
            }

            @Test
            fun `should merge additionalProperties together`() {
                val patternPropertyModel = CommonModel()
                val pattern = "TestPattern"
                patternPropertyModel.`$id` = "test"
                val model = CommonModel()
                model.addPatternProperty(pattern, patternPropertyModel, obj())
                model.addPatternProperty(pattern, patternPropertyModel, obj())
                assertJsEquals(obj("TestPattern" to patternPropertyModel), model.patternProperties)
                assertMergeNthCalledWith(1, patternPropertyModel, patternPropertyModel, obj())
            }
        }

        class AdditionalProperties {
            @Test
            fun `should be merged when only right side is defined`() {
                val doc = obj()
                var doc1 = CommonModel.toCommonModel(doc)
                val doc2 = CommonModel.toCommonModel(doc)
                doc2.additionalProperties = CommonModel.toCommonModel(obj("type" to "string"))
                doc1 = CommonModel.mergeCommonModels(doc1, doc2, doc)
                assertJsEquals(doc2.additionalProperties, doc1.additionalProperties)
            }

            @Test
            fun `should be merged together when both sides are defined`() {
                val doc = obj()
                var doc1 = CommonModel.toCommonModel(doc)
                val doc2 = CommonModel.toCommonModel(doc)
                doc2.additionalProperties = CommonModel.toCommonModel(obj("type" to "string"))
                doc1.additionalProperties = CommonModel.toCommonModel(obj("type" to "number"))
                doc1 = CommonModel.mergeCommonModels(doc1, doc2, doc)
                assertJsEquals(
                    obj("type" to listOf("number", "string"), "originalInput" to obj()),
                    doc1.additionalProperties,
                )
            }

            @Test
            fun `should not change if nothing is defined`() {
                val doc = obj()
                var doc1 = CommonModel.toCommonModel(doc)
                val doc2 = CommonModel.toCommonModel(doc)
                doc1 = CommonModel.mergeCommonModels(doc1, doc2, doc)
                assertNull(doc1.additionalProperties)
            }
        }

        class AdditionalItems {
            @Test
            fun `should be merged when only right side is defined`() {
                val doc = obj()
                var doc1 = CommonModel.toCommonModel(doc)
                val doc2 = CommonModel.toCommonModel(doc)
                doc2.additionalItems = CommonModel.toCommonModel(obj("type" to "string"))
                doc1 = CommonModel.mergeCommonModels(doc1, doc2, doc)
                assertJsEquals(doc2.additionalItems, doc1.additionalItems)
            }

            @Test
            fun `should be merged together when both sides are defined`() {
                val doc = obj()
                var doc1 = CommonModel.toCommonModel(doc)
                val doc2 = CommonModel.toCommonModel(doc)
                doc2.additionalItems = CommonModel.toCommonModel(obj("type" to "string"))
                doc1.additionalItems = CommonModel.toCommonModel(obj("type" to "number"))
                doc1 = CommonModel.mergeCommonModels(doc1, doc2, doc)
                assertJsEquals(
                    obj("type" to listOf("number", "string"), "originalInput" to obj()),
                    doc1.additionalItems,
                )
            }

            @Test
            fun `should not change if nothing is defined`() {
                val doc = obj()
                var doc1 = CommonModel.toCommonModel(doc)
                val doc2 = CommonModel.toCommonModel(doc)
                doc1 = CommonModel.mergeCommonModels(doc1, doc2, doc)
                assertNull(doc1.additionalItems)
            }
        }
    }

    class AddItem : MergeSpy() {
        @Test
        fun `should add items to model`() {
            val itemModel = CommonModel()
            itemModel.`$id` = "test"
            val model = CommonModel()
            model.addItem(itemModel, obj())
            assertJsEquals(itemModel, model.items)
            assertMergeNotCalled()
        }

        @Test
        fun `should merge items together`() {
            val itemModel = CommonModel()
            itemModel.`$id` = "test"
            val model = CommonModel()
            model.items = itemModel
            model.addItem(itemModel, obj())
            model.addItem(itemModel, obj())
            assertJsEquals(itemModel, model.items)
            assertMergeNthCalledWith(1, itemModel, itemModel, obj())
        }
    }

    class AddItemTuple : MergeSpy() {
        @Test
        fun `should add tuple item to model`() {
            val itemModel = CommonModel()
            itemModel.`$id` = "test"
            val model = CommonModel()
            model.addItemTuple(itemModel, obj(), 0)
            assertJsEquals(listOf(itemModel), model.items)
            assertMergeNotCalled()
        }

        @Test
        fun `should merge tuple item if same index`() {
            val itemModel = CommonModel()
            itemModel.`$id` = "test"
            val model = CommonModel()
            model.items = itemModel
            model.addItemTuple(itemModel, obj(), 0)
            model.addItemTuple(itemModel, obj(), 0)
            assertJsEquals(listOf(itemModel), model.items)
            assertMergeNthCalledWith(1, itemModel, itemModel, obj())
        }
    }

    class AddProperty : MergeSpy() {
        @Test
        fun `should add property to model`() {
            val propertyModel = CommonModel()
            propertyModel.`$id` = "test"
            val model = CommonModel()
            model.addProperty("test", propertyModel, obj())
            assertJsEquals(obj("test" to propertyModel), model.properties)
            assertMergeNotCalled()
        }

        @Test
        fun `should merge if already existing property`() {
            val propertyModel = CommonModel()
            propertyModel.`$id` = "test"
            val model = CommonModel()
            model.properties = linkedMapOf("test" to propertyModel)
            model.addProperty("test", propertyModel, obj())
            assertJsEquals(obj("test" to propertyModel), model.properties)
            assertMergeNthCalledWith(1, propertyModel, propertyModel, obj())
        }
    }

    class AddExtendedModel {
        @Test
        fun `should extend model`() {
            val extendedModel = CommonModel()
            extendedModel.`$id` = "test"
            val model = CommonModel()
            model.addExtendedModel(extendedModel)
            assertJsEquals(listOf(extendedModel), model.extend)
        }

        @Test
        fun `should ignore model if it has no $id`() {
            val extendedModel = CommonModel()
            val model = CommonModel()
            model.addExtendedModel(extendedModel)
            assertNull(model.extend)
        }

        @Test
        fun `should ignore duplicate model $id`() {
            val extendedModel = CommonModel()
            extendedModel.`$id` = "test"
            val model = CommonModel()
            model.addExtendedModel(extendedModel)
            model.addExtendedModel(extendedModel)
            assertJsEquals(listOf(extendedModel), model.extend)
        }
    }

    class SetTypes {
        @Test
        fun `should set multiple types`() {
            val model = CommonModel()
            model.setType(mutableListOf("type1", "type2"))
            assertJsEquals(listOf("type1", "type2"), model.type)
        }

        @Test
        fun `should set array type as regular type with length 1`() {
            val model = CommonModel()
            model.setType(mutableListOf("type"))
            assertEquals("type", model.type)
        }

        @Test
        fun `should set type undefined with array of length 0`() {
            val model = CommonModel()
            model.setType(mutableListOf<String>())
            assertNull(model.type)
        }

        @Test
        fun `should set type as is`() {
            val model = CommonModel()
            model.setType("type")
            assertEquals("type", model.type)
        }

        @Test
        fun `should set type overwriting existing type`() {
            val model = CommonModel()
            model.type = mutableListOf("type1")
            model.setType("type2")
            assertEquals("type2", model.type)
        }

        @Test
        fun `should overwrite already sat type`() {
            val model = CommonModel()
            model.setType("type1")
            model.setType("type2")
            assertEquals("type2", model.type)
        }
    }

    class AddAdditionalProperty : MergeSpy() {
        @Test
        fun `should add additionalProperties to model`() {
            val additionalPropertiesModel = CommonModel()
            additionalPropertiesModel.`$id` = "test"
            val model = CommonModel()
            model.addAdditionalProperty(additionalPropertiesModel, obj())
            assertJsEquals(additionalPropertiesModel, model.additionalProperties)
            assertMergeNotCalled()
        }

        @Test
        fun `should merge additionalProperties together`() {
            val additionalPropertiesModel = CommonModel()
            additionalPropertiesModel.`$id` = "test"
            val model = CommonModel()
            model.addAdditionalProperty(additionalPropertiesModel, obj())
            model.addAdditionalProperty(additionalPropertiesModel, obj())
            assertJsEquals(additionalPropertiesModel, model.additionalProperties)
            assertMergeNthCalledWith(1, additionalPropertiesModel, additionalPropertiesModel, obj())
        }
    }

    class AddAdditionalItems : MergeSpy() {
        @Test
        fun `should add additionalItems to model`() {
            val additionalItemsModel = CommonModel()
            additionalItemsModel.`$id` = "test"
            val model = CommonModel()
            model.addAdditionalItems(additionalItemsModel, obj())
            assertJsEquals(additionalItemsModel, model.additionalItems)
            assertMergeNotCalled()
        }

        @Test
        fun `should merge additionalItems together`() {
            val additionalItemsModel = CommonModel()
            additionalItemsModel.`$id` = "test"
            val model = CommonModel()
            model.addAdditionalItems(additionalItemsModel, obj())
            model.addAdditionalItems(additionalItemsModel, obj())
            assertJsEquals(additionalItemsModel, model.additionalItems)
            assertMergeNthCalledWith(1, additionalItemsModel, additionalItemsModel, obj())
        }
    }

    class AddEnum {
        @Test
        fun `should add enum`() {
            val model = CommonModel()
            val enumToAdd = "test"
            model.addEnum(enumToAdd)
            assertJsEquals(listOf(enumToAdd), model.enum)
        }

        @Test
        fun `should not add enum if it already exist`() {
            val model = CommonModel()
            val enumToAdd = "test"
            model.addEnum(enumToAdd)
            model.addEnum(enumToAdd)
            assertJsEquals(listOf(enumToAdd), model.enum)
        }
    }

    class AddTypes {
        @Test
        fun `should add multiple types`() {
            val model = CommonModel()
            model.addTypes(listOf("type1", "type2"))
            assertJsEquals(listOf("type1", "type2"), model.type)
        }

        @Test
        fun `should add type as is`() {
            val model = CommonModel()
            model.addTypes("type")
            assertEquals("type", model.type)
        }

        @Test
        fun `should add type to existing type`() {
            val model = CommonModel()
            model.type = mutableListOf("type1")
            model.addTypes("type2")
            assertJsEquals(listOf("type1", "type2"), model.type)
        }

        @Test
        fun `should set an array when adding two types`() {
            val model = CommonModel()
            model.addTypes("type1")
            model.addTypes("type2")
            assertJsEquals(listOf("type1", "type2"), model.type)
        }
    }

    class RemoveType {
        @Test
        fun `should remove single type`() {
            val model = CommonModel()
            model.addTypes("type1")
            model.removeType("type1")
            assertNull(model.type)
        }

        @Test
        fun `should not remove non matching type`() {
            val model = CommonModel()
            model.addTypes("type")
            model.removeType("type1")
            assertEquals("type", model.type)
        }

        @Test
        fun `should remove multiple types`() {
            val model = CommonModel()
            model.addTypes(listOf("type1", "type2"))
            model.removeType(listOf("type1", "type2"))
            assertNull(model.type)
        }
    }

    class RemoveEnum {
        @Test
        fun `should remove single enum`() {
            val model = CommonModel()
            model.addEnum("enum1")
            model.removeEnum("enum1")
            assertNull(model.enum)
        }

        @Test
        fun `should not remove non matching enum`() {
            val model = CommonModel()
            model.addEnum("enum")
            model.removeEnum("enum1")
            assertJsEquals(listOf("enum"), model.enum)
        }

        @Test
        fun `should remove multiple enums`() {
            val model = CommonModel()
            model.addEnum("enum1")
            model.addEnum("enum2")
            model.removeEnum(listOf("enum1", "enum2"))
            assertNull(model.enum)
        }
    }

    class Helpers {
        class GetFromOriginalInput {
            @Test
            fun `should work`() {
                val doc = obj("type" to "string", "description" to "Some description")
                val d = CommonModel.toCommonModel(doc)
                d.originalInput = doc
                val desc = d.getFromOriginalInput("description")
                assertEquals(doc["description"], desc)
            }
        }

        class IsRequired {
            @Test
            fun `check that property is required`() {
                val doc = obj("type" to "object", "properties" to obj("prop" to obj("type" to "string")))
                val d = CommonModel.toCommonModel(doc)
                d.required = mutableListOf("prop")
                assertEquals(true, d.isRequired("prop"))
                assertEquals(false, d.isRequired("propX"))
            }
        }
    }
}

