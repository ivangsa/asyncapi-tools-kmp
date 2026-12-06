package com.asyncapi.kmp.modelina.metamodel

import kotlin.test.Test
import kotlin.test.assertEquals

/** Port of `test/models/RenderOutput.spec.ts`. `toRenderOutput` factory -> constructor (D20). */
class RenderOutputTest {
    @Test
    fun `should return an RenderOutput`() {
        val output = RenderOutput(result = "result", renderedName = "renderedName", dependencies = listOf("test"))
        assertEquals("result", output.result)
        assertEquals("renderedName", output.renderedName)
        assertEquals(listOf("test"), output.dependencies)
    }

    @Test
    fun `should default to values`() {
        val output = RenderOutput(result = "result", renderedName = "renderedName")
        assertEquals("result", output.result)
        assertEquals("renderedName", output.renderedName)
        assertEquals(emptyList(), output.dependencies)
    }
}
