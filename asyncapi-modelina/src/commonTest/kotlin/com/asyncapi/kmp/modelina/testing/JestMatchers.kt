package com.asyncapi.kmp.modelina.testing

import com.asyncapi.kmp.modelina.util.ModelLoggingInterface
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
