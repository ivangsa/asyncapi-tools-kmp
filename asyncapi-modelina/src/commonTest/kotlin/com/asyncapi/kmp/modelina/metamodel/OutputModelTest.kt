package com.asyncapi.kmp.modelina.metamodel

import kotlin.test.Test
import kotlin.test.assertEquals

// Port of test/models/OutputModel.spec.ts.
// Upstream builds `new ConstrainedAnyModel('', undefined, '')` (options '', type undefined); Kotlin: empty options, type "".
class OutputModelTest {
    @Test
    fun `should return an OutputModel`() {
        val ioutput = ToOutputModelArg(
            result = "result",
            model = ConstrainedAnyModel("", null, ConstrainedMetaModelOptions(), ""),
            modelName = "someModel",
            inputModel = InputMetaModel(),
            dependencies = listOf("test"),
        )
        val output = OutputModel.toOutputModel(ioutput)

        assertEquals(ioutput.result, output.result)
        assertEquals(ioutput.model, output.model)
        assertEquals(ioutput.modelName, output.modelName)
        assertEquals(ioutput.inputModel, output.inputModel)
        assertEquals(ioutput.dependencies, output.dependencies)
    }

    @Test
    fun `should return an array of OutputModel`() {
        val ioutput = ToOutputModelArg(
            result = "result",
            model = ConstrainedAnyModel("", null, ConstrainedMetaModelOptions(), ""),
            modelName = "someModel",
            inputModel = InputMetaModel(),
            dependencies = listOf("test"),
        )
        val output = OutputModel.toOutputModel(listOf(ioutput, ioutput))

        assertEquals(ioutput.result, output[0].result)
        assertEquals(ioutput.model, output[0].model)
        assertEquals(ioutput.modelName, output[0].modelName)
        assertEquals(ioutput.inputModel, output[0].inputModel)
        assertEquals(ioutput.dependencies, output[0].dependencies)
        assertEquals(ioutput.result, output[1].result)
        assertEquals(ioutput.model, output[1].model)
        assertEquals(ioutput.modelName, output[1].modelName)
        assertEquals(ioutput.inputModel, output[1].inputModel)
        assertEquals(ioutput.dependencies, output[1].dependencies)
    }
}
