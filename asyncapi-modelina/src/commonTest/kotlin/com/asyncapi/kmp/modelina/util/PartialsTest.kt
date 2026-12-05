package com.asyncapi.kmp.modelina.util

import kotlin.test.Test
import kotlin.test.assertEquals

// Port of test/utils/Partials.spec.ts. TS object literals -> Map (D15 value model).
class PartialsTest {
    @Test
    fun `should handle default objects`() {
        val defaultOptions = mapOf(
            "nestedObject" to mapOf("nested" to "test"),
            "testProp" to "test",
        )
        val partialOptions = mapOf("testProp" to "test2")
        val realizedOptions = mergePartialAndDefault(defaultOptions, partialOptions)
        assertEquals("test2", realizedOptions["testProp"])
        assertEquals("test", (realizedOptions["nestedObject"] as Map<*, *>)["nested"])
    }

    @Test
    fun `should handle overwriting nested objects`() {
        val defaultOptions = mapOf("nestedObject" to mapOf("nested" to "test"))
        val partialOptions = mapOf("nestedObject" to mapOf("nested" to "test2"))
        val realizedOptions = mergePartialAndDefault(defaultOptions, partialOptions)
        assertEquals("test2", (realizedOptions["nestedObject"] as Map<*, *>)["nested"])
    }

    @Test
    fun `should not overwrite old realized options`() {
        val defaultOptions = mapOf("nestedObject" to mapOf("nested" to "test"))
        val partialOptions = mapOf("nestedObject" to mapOf("nested" to "test2"))
        val partialOptions2 = mapOf("nestedObject" to mapOf("nested" to "test3"))
        val realizedOptions = mergePartialAndDefault(defaultOptions, partialOptions)
        mergePartialAndDefault(defaultOptions, partialOptions2)
        assertEquals("test2", (realizedOptions["nestedObject"] as Map<*, *>)["nested"])
    }

    private class TestClass {
        fun test(): Boolean = true
    }

    @Test
    fun `should keep class types for instances of non-regular objects`() {
        val defaultOptions = mapOf(
            "nestedObject" to TestClass(),
            "testProp" to "test",
        )
        val partialOptions = mapOf("testProp" to "test2")
        val realizedOptions = mergePartialAndDefault(defaultOptions, partialOptions)
        assertEquals("test2", realizedOptions["testProp"])
        assertEquals(true, realizedOptions["nestedObject"] is TestClass)
        assertEquals(true, (realizedOptions["nestedObject"] as TestClass).test())
    }

    @Test
    fun `should not return default options instance`() {
        val defaultOptions = mapOf("array" to listOf<String>())
        val partialOptions = mapOf("array" to listOf("test"))
        val realizedOptions = mergePartialAndDefault(defaultOptions, partialOptions)
        assertEquals(mapOf("array" to listOf<String>()), defaultOptions)
        assertEquals(mapOf<String, Any?>("array" to listOf("test")), realizedOptions)
    }

    // QUIRK Q6 (fixed): upstream throws TypeError on null partial values.
    @Test
    fun `should override with null partial values`() {
        val defaultOptions = mapOf("nestedObject" to mapOf("nested" to "test"), "testProp" to "test")
        val realizedOptions = mergePartialAndDefault(defaultOptions, mapOf("nestedObject" to null, "testProp" to null))
        assertEquals(mapOf<String, Any?>("nestedObject" to null, "testProp" to null), realizedOptions)
    }

    // QUIRK Q7 (fixed): upstream ignores falsy partial values (false, 0, "").
    @Test
    fun `should override with falsy partial values`() {
        val defaultOptions = mapOf("b" to true, "n" to 1, "s" to "x")
        val realizedOptions = mergePartialAndDefault(defaultOptions, mapOf("b" to false, "n" to 0, "s" to ""))
        assertEquals(mapOf<String, Any?>("b" to false, "n" to 0, "s" to ""), realizedOptions)
    }
}
