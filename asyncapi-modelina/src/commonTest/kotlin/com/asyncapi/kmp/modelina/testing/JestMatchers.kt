package com.asyncapi.kmp.modelina.testing

import com.asyncapi.kmp.modelina.util.ModelLogger
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** `jest.fn()` call recorder. */
internal class MockFn {
    val calls = mutableListOf<List<Any?>>()
    fun record(vararg args: Any?) {
        calls.add(args.toList())
    }
    fun mockClear() = calls.clear()
    fun assertCalledTimes(n: Int) = assertEquals(n, calls.size, "toHaveBeenCalledTimes")

    /** Plain-value args only (`equals`); never pass graph nodes (rule 7). */
    fun assertCalledWith(vararg args: Any?) =
        assertTrue(calls.any { it == args.toList() }, "toHaveBeenCalledWith ${args.toList()}")
}

/** Test logger whose four levels are [MockFn]s (upstream specs pass `{ debug: jest.fn(), ... }`); inject it. */
internal class MockLogger : ModelLogger {
    val debugMock = MockFn()
    val infoMock = MockFn()
    val warnMock = MockFn()
    val errorMock = MockFn()
    override fun debug(message: String, vararg context: Any?) = debugMock.record(message, *context)
    override fun info(message: String, vararg context: Any?) = infoMock.record(message, *context)
    override fun warn(message: String, vararg context: Any?) = warnMock.record(message, *context)
    override fun error(message: String, vararg context: Any?) = errorMock.record(message, *context)
}
