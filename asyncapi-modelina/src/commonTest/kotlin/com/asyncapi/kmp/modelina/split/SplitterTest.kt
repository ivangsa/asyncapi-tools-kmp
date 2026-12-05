package com.asyncapi.kmp.modelina.split

import com.asyncapi.kmp.modelina.metamodel.ArrayModel
import com.asyncapi.kmp.modelina.metamodel.DictionaryModel
import com.asyncapi.kmp.modelina.metamodel.EnumModel
import com.asyncapi.kmp.modelina.metamodel.EnumValueModel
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
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

// Port of test/helpers/Splitter.spec.ts.
class SplitterTest {
    @Test
    fun `should split models when asked for it`() {
        val stringModel = StringModel("testString", null, MetaModelOptions())
        val propertyModel = ObjectPropertyModel("test", false, stringModel)
        val model = ObjectModel("testObj", null, MetaModelOptions(), linkedMapOf("test" to propertyModel))
        val options = SplitOptions(splitString = true)
        val splittedModels = split(model, options)

        val expectedObjectModel = model
        expectedObjectModel.properties["test"]!!.property = ReferenceModel(
            stringModel.name,
            stringModel.originalInput,
            MetaModelOptions(),
            stringModel,
        )

        assertEquals(2, splittedModels.size)
        assertEquals(true, splittedModels[0] is ObjectModel)
        assertToEqual(expectedObjectModel, splittedModels[0])
        assertEquals(true, splittedModels[1] is StringModel)
    }

    @Test
    fun `should not split models when not asked for`() {
        val stringModel = StringModel("testString", null, MetaModelOptions())
        val propertyModel = ObjectPropertyModel("test", false, stringModel)
        val model = ObjectModel("testObj", null, MetaModelOptions(), linkedMapOf("test" to propertyModel))
        val options = SplitOptions(splitString = false)
        val splittedModels = split(model, options)
        assertEquals(1, splittedModels.size)

        assertToEqual(model, splittedModels[0])
    }

    @Test
    fun `should not split models when asked for something else`() {
        val stringModel = StringModel("testString", null, MetaModelOptions())
        val propertyModel = ObjectPropertyModel("test", false, stringModel)
        val model = ObjectModel("testObj", null, MetaModelOptions(), linkedMapOf("test" to propertyModel))
        val options = SplitOptions(splitBoolean = true)
        val splittedModels = split(model, options)
        assertEquals(1, splittedModels.size)
        assertToEqual(model, splittedModels[0])
    }

    @Test
    fun `should split out nested models`() {
        val nestedStringModel = StringModel("nestedString", null, MetaModelOptions())
        val nestedPropertyModel = ObjectPropertyModel("nestedStringProp", false, nestedStringModel)
        val nestedObjectModel = ObjectModel(
            "nestedTestObj",
            null,
            MetaModelOptions(),
            linkedMapOf("test" to nestedPropertyModel),
        )
        val objectPropertyModel = ObjectPropertyModel("stringProp", false, nestedObjectModel)
        val stringModel = StringModel("string", null, MetaModelOptions())
        val propertyModel = ObjectPropertyModel("test", false, stringModel)
        val model = ObjectModel(
            "testObj",
            null,
            MetaModelOptions(),
            linkedMapOf("test" to propertyModel, "nested" to objectPropertyModel),
        )
        val options = SplitOptions(splitString = true, splitObject = true)
        val splittedModels = split(model, options)
        assertEquals(4, splittedModels.size)
        assertToEqual(model, splittedModels[0])
        assertToEqual(stringModel, splittedModels[1])
        assertToEqual(nestedObjectModel, splittedModels[2])
        assertToEqual(nestedStringModel, splittedModels[3])
    }

    @Test
    fun `should handle already seen models`() {
        val stringModel = StringModel("string", null, MetaModelOptions())
        val nestedPropertyModel = ObjectPropertyModel("nestedStringProp", false, stringModel)
        val nestedObjectModel = ObjectModel(
            "nestedTestObj",
            null,
            MetaModelOptions(),
            linkedMapOf("test" to nestedPropertyModel),
        )
        val objectPropertyModel = ObjectPropertyModel("stringProp", false, nestedObjectModel)
        val propertyModel = ObjectPropertyModel("test", false, stringModel)
        val model = ObjectModel(
            "testObj",
            null,
            MetaModelOptions(),
            linkedMapOf("test" to propertyModel, "nested" to objectPropertyModel),
        )
        val options = SplitOptions(splitString = true, splitObject = true)
        val splittedModels = split(model, options)
        assertEquals(3, splittedModels.size)
        assertToEqual(model, splittedModels[0])
        assertToEqual(stringModel, splittedModels[1])
        assertToEqual(nestedObjectModel, splittedModels[2])
    }

    @Test
    fun `should handle recursive models`() {
        val model = ObjectModel("testObj", null, MetaModelOptions(), linkedMapOf())
        val objectPropertyModel = ObjectPropertyModel("recursiveProp", false, model)
        model.properties["recursive"] = objectPropertyModel

        val options = SplitOptions(splitString = true, splitObject = true)
        val splittedModels = split(model, options)
        assertEquals(1, splittedModels.size)
        assertToEqual(model, splittedModels[0])
    }

    // describe('extend')
    @Test
    fun `should split models when extend exists in object model`() {
        val extendModel = ObjectModel("extend", null, MetaModelOptions(), linkedMapOf())
        val model = ObjectModel(
            "testObj",
            null,
            MetaModelOptions(extend = mutableListOf(extendModel)),
            linkedMapOf(),
        )

        val options = SplitOptions(splitObject = true)

        val splittedModels = split(model, options)

        assertEquals(2, splittedModels.size)
        assertEquals(true, splittedModels.getOrNull(0) is ObjectModel)
        assertToEqual(model, splittedModels[0])
        assertToEqual(
            listOf(
                ReferenceModel(
                    extendModel.name,
                    extendModel.originalInput,
                    MetaModelOptions(isExtended = true),
                    extendModel,
                ),
            ),
            splittedModels[0].options.extend,
        )
        assertEquals(true, splittedModels.getOrNull(1) is ObjectModel)
        assertToEqual(extendModel, splittedModels[1])
        assertNull(splittedModels[1].options.extend)
        assertEquals(true, splittedModels[1].options.isExtended)
    }

    @Test
    fun `should not set isExtended if a model with the same name is not extended somewhere`() {
        val extendModel = ObjectModel("test", null, MetaModelOptions(), linkedMapOf())
        val model = ObjectModel(
            "model",
            null,
            MetaModelOptions(extend = mutableListOf(extendModel)),
            linkedMapOf(),
        )

        val options = SplitOptions(splitObject = true)

        val splittedModels = split(
            ObjectModel(
                "",
                null,
                MetaModelOptions(),
                linkedMapOf(
                    "model" to ObjectPropertyModel(model.name, true, model),
                    "extendModel" to ObjectPropertyModel(
                        "test",
                        true,
                        ObjectModel("test", null, MetaModelOptions(), linkedMapOf()),
                    ),
                ),
            ),
            options,
        )

        assertEquals(4, splittedModels.size)
        assertEquals(false, splittedModels.getOrNull(2)?.options?.isExtended)
        assertEquals(false, splittedModels.getOrNull(3)?.options?.isExtended)
    }
}

/**
 * jest `toEqual` for MetaModel graphs: recursive structural equality over JS own props,
 * `null` (= undefined) props ignored, class not checked, cycles via aStack/bStack like jest `equals`.
 */
private fun assertToEqual(expected: Any?, actual: Any?) {
    assertTrue(jestEquals(actual, expected, ArrayList(), ArrayList()), "toEqual failed")
}

private fun jestEquals(a: Any?, b: Any?, aStack: MutableList<Any>, bStack: MutableList<Any>): Boolean {
    if (a === b) return true
    if (a == null || b == null) return false
    val aProps = jsProps(a)
    val bProps = jsProps(b)
    if (aProps == null || bProps == null) return a == b
    for (i in aStack.indices.reversed()) {
        if (aStack[i] === a) return bStack[i] === b
    }
    if ((a is List<*>) != (b is List<*>)) return false
    if (a is List<*> && b is List<*> && a.size != b.size) return false
    val aKeys = aProps.filterValues { it != null }.keys
    val bKeys = bProps.filterValues { it != null }.keys
    if (aKeys != bKeys) return false
    aStack.add(a)
    bStack.add(b)
    val result = aKeys.all { k -> jestEquals(aProps[k], bProps[k], aStack, bStack) }
    aStack.removeAt(aStack.size - 1)
    bStack.removeAt(bStack.size - 1)
    return result
}

/** JS own enumerable props; `null` for primitives. */
private fun jsProps(v: Any): Map<String, Any?>? = when (v) {
    is String, is Number, is Boolean -> null
    is List<*> -> v.withIndex().associate { (i, e) -> i.toString() to e }
    is Map<*, *> -> v.entries.associate { it.key.toString() to it.value }
    is MetaModel -> buildMap {
        put("name", v.name)
        put("originalInput", v.originalInput)
        put("options", v.options)
        when (v) {
            is ReferenceModel -> put("ref", v.ref)
            is ObjectModel -> put("properties", v.properties)
            is ArrayModel -> put("valueModel", v.valueModel)
            is UnionModel -> put("union", v.union)
            is EnumModel -> put("values", v.values)
            is TupleModel -> put("tuple", v.tuple)
            is DictionaryModel -> {
                put("key", v.key)
                put("value", v.value)
                put("serializationType", v.serializationType)
            }
            else -> Unit
        }
    }
    is MetaModelOptions -> mapOf(
        "const" to v.const,
        "discriminator" to v.discriminator,
        "isNullable" to v.isNullable,
        "format" to v.format,
        "extend" to v.extend,
        "isExtended" to v.isExtended,
    )
    is MetaModelOptionsConst -> mapOf("originalInput" to v.originalInput)
    is MetaModelOptionsDiscriminator -> mapOf("discriminator" to v.discriminator)
    is ObjectPropertyModel -> mapOf("propertyName" to v.propertyName, "required" to v.required, "property" to v.property)
    is TupleValueModel -> mapOf("index" to v.index, "value" to v.value)
    is EnumValueModel -> mapOf("key" to v.key, "value" to v.value)
    else -> error("toEqual: unsupported type ${v::class}")
}
