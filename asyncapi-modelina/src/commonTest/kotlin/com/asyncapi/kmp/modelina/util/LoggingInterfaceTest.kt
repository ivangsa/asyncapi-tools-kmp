package com.asyncapi.kmp.modelina.util

import com.asyncapi.kmp.modelina.testing.MockLogger
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

class LoggingInterfaceTest {
    @AfterTest
    fun reset() = Logger.setLogger(null)

    @Test
    fun `should work when no logging interface have been defined`() {
        Logger.setLogger(null)
        Logger.debug("test", emptyMap<String, Any?>(), "test2")
        Logger.info("test", emptyMap<String, Any?>(), "test2")
        Logger.warn("test", emptyMap<String, Any?>(), "test2")
        Logger.error("test", emptyMap<String, Any?>(), "test2")
    }

    class ShouldLogToCorrectLevel {
        private val mockedLogger = MockLogger()

        @BeforeTest
        fun setUp() {
            Logger.setLogger(null)
            Logger.setLogger(mockedLogger)
        }

        @AfterTest
        fun reset() = Logger.setLogger(null)

        @Test
        fun debug() = with(mockedLogger) {
            Logger.debug("test", emptyMap<String, Any?>(), "test2")
            debugMock.assertCalledTimes(1)
            debugMock.assertCalledWith("test", emptyMap<String, Any?>(), "test2")
            infoMock.assertCalledTimes(0)
            warnMock.assertCalledTimes(0)
            errorMock.assertCalledTimes(0)
        }

        @Test
        fun info() = with(mockedLogger) {
            Logger.info("test", emptyMap<String, Any?>(), "test2")
            infoMock.assertCalledTimes(1)
            infoMock.assertCalledWith("test", emptyMap<String, Any?>(), "test2")
            debugMock.assertCalledTimes(0)
            warnMock.assertCalledTimes(0)
            errorMock.assertCalledTimes(0)
        }

        @Test
        fun warn() = with(mockedLogger) {
            Logger.warn("test", emptyMap<String, Any?>(), "test2")
            warnMock.assertCalledTimes(1)
            warnMock.assertCalledWith("test", emptyMap<String, Any?>(), "test2")
            debugMock.assertCalledTimes(0)
            infoMock.assertCalledTimes(0)
            errorMock.assertCalledTimes(0)
        }

        @Test
        fun error() = with(mockedLogger) {
            Logger.error("test", emptyMap<String, Any?>(), "test2")
            errorMock.assertCalledTimes(1)
            errorMock.assertCalledWith("test", emptyMap<String, Any?>(), "test2")
            debugMock.assertCalledTimes(0)
            infoMock.assertCalledTimes(0)
            warnMock.assertCalledTimes(0)
        }
    }

    class ShouldOverwriteExistingLogger {
        private val oldMockedLogger = MockLogger()
        private val mockedLogger = MockLogger()

        @BeforeTest
        fun setUp() {
            Logger.setLogger(null)
            Logger.setLogger(oldMockedLogger)
            Logger.setLogger(mockedLogger)
        }

        @AfterTest
        fun reset() = Logger.setLogger(null)

        private fun assertOldNotCalled() = with(oldMockedLogger) {
            debugMock.assertCalledTimes(0)
            infoMock.assertCalledTimes(0)
            warnMock.assertCalledTimes(0)
            errorMock.assertCalledTimes(0)
        }

        @Test
        fun debug() = with(mockedLogger) {
            Logger.debug("test", emptyMap<String, Any?>(), "test2")
            debugMock.assertCalledTimes(1)
            debugMock.assertCalledWith("test", emptyMap<String, Any?>(), "test2")
            infoMock.assertCalledTimes(0)
            warnMock.assertCalledTimes(0)
            errorMock.assertCalledTimes(0)
            assertOldNotCalled()
        }

        @Test
        fun info() = with(mockedLogger) {
            Logger.info("test", emptyMap<String, Any?>(), "test2")
            infoMock.assertCalledTimes(1)
            infoMock.assertCalledWith("test", emptyMap<String, Any?>(), "test2")
            debugMock.assertCalledTimes(0)
            warnMock.assertCalledTimes(0)
            errorMock.assertCalledTimes(0)
            assertOldNotCalled()
        }

        @Test
        fun warn() = with(mockedLogger) {
            Logger.warn("test", emptyMap<String, Any?>(), "test2")
            warnMock.assertCalledTimes(1)
            warnMock.assertCalledWith("test", emptyMap<String, Any?>(), "test2")
            debugMock.assertCalledTimes(0)
            infoMock.assertCalledTimes(0)
            errorMock.assertCalledTimes(0)
            assertOldNotCalled()
        }

        @Test
        fun error() = with(mockedLogger) {
            Logger.error("test", emptyMap<String, Any?>(), "test2")
            errorMock.assertCalledTimes(1)
            errorMock.assertCalledWith("test", emptyMap<String, Any?>(), "test2")
            debugMock.assertCalledTimes(0)
            infoMock.assertCalledTimes(0)
            warnMock.assertCalledTimes(0)
            assertOldNotCalled()
        }
    }
}
