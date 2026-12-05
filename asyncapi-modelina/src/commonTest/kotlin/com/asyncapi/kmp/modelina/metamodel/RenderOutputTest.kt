package com.asyncapi.kmp.modelina.metamodel

import kotlin.test.Test
import kotlin.test.assertEquals

/** Port of `test/models/RenderOutput.spec.ts`. */
class RenderOutputTest {
    @Test
    fun `should return an RenderOutput`() {
        val ioutput = ToRenderOutputArg(result = "result", renderedName = "renderedName", dependencies = listOf("test"))
        val output = RenderOutput.toRenderOutput(ioutput)
        assertEquals(ioutput.result, output.result)
        assertEquals(ioutput.renderedName, output.renderedName)
        assertEquals(ioutput.dependencies, output.dependencies)
    }

    @Test
    fun `should default to values`() {
        val ioutput = ToRenderOutputArg(result = "result", renderedName = "renderedName")
        val output = RenderOutput.toRenderOutput(ioutput)
        assertEquals(ioutput.result, output.result)
        assertEquals(ioutput.renderedName, output.renderedName)
        assertEquals(emptyList(), output.dependencies)
    }
}
