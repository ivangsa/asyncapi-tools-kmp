package com.asyncapi.kmp.modelina.render

import com.asyncapi.kmp.modelina.testing.MockFn
import com.asyncapi.kmp.modelina.testing.TestCommonPreset
import com.asyncapi.kmp.modelina.testing.TestHook
import com.asyncapi.kmp.modelina.testing.TestRenderer
import com.asyncapi.kmp.modelina.util.IndentationTypes
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

// Port of test/generators/AbstractRenderer.spec.ts. Hooks are typed and return String (D8), so
// `should not render non-string values`, `... if undefined returned`, `... if null returned` are dropped (JS typing);
// `should not call incorrect preset` -> a preset without the hook (no name lookup).
class AbstractRendererTest {
    private fun hook(fn: MockFn, value: String): TestHook = PresetHook { args ->
        fn.record(args.content)
        value
    }

    @Test
    fun `renderLine function should render string with new line`() {
        assertEquals("Test\n", TestRenderer().renderLine("Test"))
    }

    @Test
    fun `renderBlock function should render multiple lines`() {
        assertEquals("Test1\nTest2", TestRenderer().renderBlock(listOf("Test1", "Test2")))
    }

    @Test
    fun `renderBlock skips empty lines and joins with newLines`() {
        assertEquals("Test1\n\nTest2", TestRenderer().renderBlock(listOf("Test1", "", "Test2"), 2))
    }

    @Test
    fun `indent - should render text with indentation`() {
        assertEquals("  Test", TestRenderer().indent("Test"))
    }

    @Test
    fun `indent - should render indentation  with options`() {
        assertEquals("    Test", TestRenderer().indent("Test", 4, IndentationTypes.SPACES))
    }

    @Test
    fun `runSelfPreset - should call correct preset`() {
        val fn = MockFn()
        TestRenderer(listOf(TestCommonPreset(self = hook(fn, "")))).runSelfPreset()
        fn.assertCalledTimes(1)
    }

    @Test
    fun `runSelfPreset - should not call incorrect preset`() {
        val fn = MockFn()
        TestRenderer(listOf(TestCommonPreset(additionalContent = hook(fn, "")))).runSelfPreset()
        fn.assertCalledTimes(0)
    }

    @Test
    fun `runAdditionalContentPreset - should call correct preset`() {
        val fn = MockFn()
        TestRenderer(listOf(TestCommonPreset(additionalContent = hook(fn, "")))).runAdditionalContentPreset()
        fn.assertCalledTimes(1)
    }

    @Test
    fun `runAdditionalContentPreset - should not call incorrect preset`() {
        val fn = MockFn()
        TestRenderer(listOf(TestCommonPreset(self = hook(fn, "")))).runAdditionalContentPreset()
        fn.assertCalledTimes(0)
    }

    @Test
    fun `runPreset - should use string`() {
        val fn = MockFn()
        val content = TestRenderer(listOf(TestCommonPreset(test = hook(fn, "value")))).runTestPreset()
        assertEquals("value", content)
        fn.assertCalledTimes(1)
    }

    @Test
    fun `runPreset - should overwrite previous preset`() {
        val fn1 = MockFn()
        val fn2 = MockFn()
        val renderer = TestRenderer(listOf(TestCommonPreset(test = hook(fn1, "value")), TestCommonPreset(test = hook(fn2, "value2"))))
        assertEquals("value2", renderer.runTestPreset())
        fn1.assertCalledWith("")
        fn2.assertCalledWith("value")
    }

    @Test
    fun `runPreset - should not use previous preset if empty string returned`() {
        val fn1 = MockFn()
        val fn2 = MockFn()
        val renderer = TestRenderer(listOf(TestCommonPreset(test = hook(fn1, "value")), TestCommonPreset(test = hook(fn2, ""))))
        assertEquals("", renderer.runTestPreset())
        fn1.assertCalledTimes(1)
        fn2.assertCalledTimes(1)
    }

    @Test
    fun `runPreset - presets without the hook keep the content`() {
        val fn = MockFn()
        val renderer = TestRenderer(listOf(TestCommonPreset(test = hook(fn, "value")), TestCommonPreset()))
        assertEquals("value", renderer.runTestPreset())
    }

    @Test
    fun `runPreset - should default to empty string with no presets`() {
        assertEquals("", TestRenderer(emptyList()).runTestPreset())
    }

    @Test
    fun `runPreset - hooks receive model, input model and renderer`() {
        val renderer = TestRenderer(
            listOf(
                TestCommonPreset(
                    self = PresetHook { args ->
                        assertSame(args.renderer.model, args.model)
                        assertSame(args.renderer.inputModel, args.inputModel)
                        "ok"
                    },
                ),
            ),
        )
        assertEquals("ok", renderer.runSelfPreset())
    }
}
