package com.asyncapi.kmp.modelina.metamodel

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

// Port of test/models/OutputModel.spec.ts. `toOutputModel` factory -> constructor (D20);
// dropped: `should return an array of OutputModel` (array overload of the factory).
class OutputModelTest {
    @Test
    fun `should return an OutputModel`() {
        val model = ConstrainedAnyModel("", null, ConstrainedMetaModelOptions(), "")
        val inputModel = InputMetaModel()
        val output = OutputModel(
            result = "result",
            model = model,
            modelName = "someModel",
            inputModel = inputModel,
            dependencies = listOf("test"),
        )

        assertEquals("result", output.result)
        assertSame(model, output.model)
        assertEquals("someModel", output.modelName)
        assertSame(inputModel, output.inputModel)
        assertEquals(listOf("test"), output.dependencies)
    }
}
