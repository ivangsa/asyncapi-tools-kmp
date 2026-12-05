package com.asyncapi.kmp.modelina.testing

import com.asyncapi.kmp.modelina.util.ModelLoggingInterface
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * Jest 27 `equals` as used by `toEqual` / `toHaveBeenCalledWith` (subset = false) and `toMatchObject`
 * (subset = true), over the JS value model of [prettyFormat]: Map / [JsPrettyObject] = object (class ignored,
 * [JsUndefined] props ignored), List/Array = array (length must match), numbers by `Object.is`.
 * Cycle-safe (identity stacks, like jest); never calls `equals`/`hashCode` on containers (rule 7).
 */
internal fun jestEquals(actual: Any?, expected: Any?, subset: Boolean = false): Boolean =
    JestEq(subset).eq(actual, expected)

internal fun assertJestEquals(expected: Any?, actual: Any?) {
    if (!jestEquals(actual, expected)) fail("toEqual failed:\nexpected: ${prettyFormat(expected)}\nactual: ${prettyFormat(actual)}")
}

internal fun assertJestMatchObject(expected: Any?, actual: Any?) {
    if (!jestEquals(actual, expected, subset = true)) {
        fail("toMatchObject failed:\nexpected: ${prettyFormat(expected)}\nactual: ${prettyFormat(actual)}")
    }
}

private class JestEq(val subset: Boolean) {
    private val aStack = mutableListOf<Any>()
    private val bStack = mutableListOf<Any>()

    fun eq(a: Any?, b: Any?): Boolean {
        if (a === b) return true
        if (a is Number && b is Number) return objectIs(a.toDouble(), b.toDouble())
        if (a == null || b == null || a === JsUndefined || b === JsUndefined) return false
        val aList = asList(a)
        val bList = asList(b)
        val aObj = asObject(a)
        val bObj = asObject(b)
        if (aList == null && aObj == null || bList == null && bObj == null) {
            // primitives (String, Boolean, Char...)
            return aList == null && aObj == null && bList == null && bObj == null && a::class == b::class && a == b
        }
        if ((aList == null) != (bList == null)) return false
        for (i in aStack.indices.reversed()) {
            if (aStack[i] === a) return bStack[i] === b
        }
        aStack.add(a)
        bStack.add(b)
        val result = if (aList != null) {
            aList.size == bList!!.size && aList.indices.all { eq(aList[it], bList[it]) }
        } else {
            val ao = aObj!!.filterValues { it !== JsUndefined }
            val bo = bObj!!.filterValues { it !== JsUndefined }
            if (subset) {
                bo.all { (k, v) -> ao.containsKey(k) && eq(ao[k], v) }
            } else {
                ao.keys.size == bo.keys.size && ao.keys.all { bo.containsKey(it) } && ao.all { (k, v) -> eq(v, bo[k]) }
            }
        }
        aStack.removeAt(aStack.size - 1)
        bStack.removeAt(bStack.size - 1)
        return result
    }

    private fun asList(v: Any): List<Any?>? = when (v) {
        is List<*> -> v
        is Array<*> -> v.toList()
        else -> null
    }

    private fun asObject(v: Any): Map<String, Any?>? = when (v) {
        is Map<*, *> -> v.entries.associate { it.key.toString() to it.value }
        is JsPrettyObject -> v.jsProperties()
        else -> null
    }

    private fun objectIs(x: Double, y: Double): Boolean = when {
        x.isNaN() && y.isNaN() -> true
        x == 0.0 && y == 0.0 -> (1.0 / x) == (1.0 / y)
        else -> x == y
    }
}

/** `jest.fn()` call recorder. */
internal class MockFn {
    val calls = mutableListOf<List<Any?>>()
    fun record(vararg args: Any?) {
        calls.add(args.toList())
    }
    fun mockClear() = calls.clear()
    fun assertCalledTimes(n: Int) = assertEquals(n, calls.size, "toHaveBeenCalledTimes")
    fun assertCalledWith(vararg args: Any?) =
        assertTrue(calls.any { jestEquals(it, args.toList()) }, "toHaveBeenCalledWith ${prettyFormat(args.toList())}")
    fun assertNthCalledWith(n: Int, vararg args: Any?) {
        assertTrue(calls.size >= n, "toHaveBeenNthCalledWith($n): only ${calls.size} calls")
        assertTrue(jestEquals(calls[n - 1], args.toList()), "toHaveBeenNthCalledWith($n) ${prettyFormat(args.toList())}")
    }
}

/** Logger whose four levels are [MockFn]s (upstream specs pass `{ debug: jest.fn(), ... }`). */
internal class MockLogger : ModelLoggingInterface {
    val debugMock = MockFn()
    val infoMock = MockFn()
    val warnMock = MockFn()
    val errorMock = MockFn()
    override fun debug(message: Any?, vararg optionalParams: Any?) = debugMock.record(message, *optionalParams)
    override fun info(message: Any?, vararg optionalParams: Any?) = infoMock.record(message, *optionalParams)
    override fun warn(message: Any?, vararg optionalParams: Any?) = warnMock.record(message, *optionalParams)
    override fun error(message: Any?, vararg optionalParams: Any?) = errorMock.record(message, *optionalParams)
}
