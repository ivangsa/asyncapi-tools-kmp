package com.asyncapi.kmp.modelina.metamodel

import kotlin.test.Test
import kotlin.test.assertEquals

// Port of test/models/ConstrainedMetaModel.spec.ts.
// Tests built with `constrainMetaModel` + TestUtils/TestConstrainer mocks are added with M1.022
// (helpers/MetaModelToConstrained.ts), which is not ported yet.
class ConstrainedMetaModelTest {
    private class ConstrainedTestModel(
        name: String,
        originalInput: Any?,
        options: ConstrainedMetaModelOptions,
        type: String,
    ) : ConstrainedMetaModel(name, originalInput, options, type)

    @Test
    fun `should not carry over options from metaModel to constrainedModel`() {
        val metaModel = StringModel(
            "",
            null,
            MetaModelOptions(
                const = MetaModelOptionsConst(originalInput = "testConst"),
                discriminator = MetaModelOptionsDiscriminator(discriminator = "testDiscriminator"),
            ),
        )

        // upstream passes `metaModel.options as any`; Kotlin needs a ConstrainedMetaModelOptions holding the same objects
        val constrainedTestModel = ConstrainedTestModel(
            "",
            null,
            ConstrainedMetaModelOptions(
                const = metaModel.options.const,
                discriminator = metaModel.options.discriminator,
            ),
            "",
        )

        assertEquals(false, constrainedTestModel.options === metaModel.options)
        assertEquals(false, constrainedTestModel.options.const === metaModel.options.const)
        assertEquals(false, constrainedTestModel.options.discriminator === metaModel.options.discriminator)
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
        assertEquals(true, rawModel.containsPropertyType(ConstrainedStringModel::class))
        assertEquals(false, rawModel.containsPropertyType(ConstrainedBooleanModel::class))
    }
}
