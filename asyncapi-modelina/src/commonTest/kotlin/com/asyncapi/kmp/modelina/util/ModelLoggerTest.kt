package com.asyncapi.kmp.modelina.util

import com.asyncapi.kmp.modelina.interpreter.Interpreter
import com.asyncapi.kmp.modelina.interpreter.obj
import com.asyncapi.kmp.modelina.testing.MockLogger
import kotlin.test.Test

// Port of test/utils/LoggingInterface.spec.ts. No global logger any more (D21): the logger is injected.
// Dropped: `should overwrite existing logger` x4 (no global setter); `should log to correct level` x4 now test
// that only the injected logger of a run receives its messages.
class ModelLoggerTest {
    @Test
    fun `should work when no logging interface have been defined`() {
        val logger = ModelLogger.NONE
        logger.debug("test", emptyMap<String, Any?>(), "test2")
        logger.info("test", emptyMap<String, Any?>(), "test2")
        logger.warn("test", emptyMap<String, Any?>(), "test2")
        logger.error("test", emptyMap<String, Any?>(), "test2")
        val partial = object : ModelLogger {}
        partial.warn("test")
    }

    @Test
    fun `should log to correct level`() = with(MockLogger()) {
        debug("test", emptyMap<String, Any?>(), "test2")
        debugMock.assertCalledTimes(1)
        debugMock.assertCalledWith("test", emptyMap<String, Any?>(), "test2")
        infoMock.assertCalledTimes(0)
        warnMock.assertCalledTimes(0)
        errorMock.assertCalledTimes(0)
    }

    @Test
    fun `only the injected logger of a run receives its messages`() {
        val used = MockLogger()
        val other = MockLogger()
        Interpreter(logger = other)
        Interpreter(logger = used).interpret(obj("not" to true))
        used.warnMock.assertCalledTimes(1)
        other.warnMock.assertCalledTimes(0)
    }
}
