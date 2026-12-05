package com.asyncapi.kmp.modelina.util

/**
 * Logging interface for the model generation library
 */
public interface ModelLoggingInterface {
    public fun debug(message: Any? = null, vararg optionalParams: Any?)
    public fun info(message: Any? = null, vararg optionalParams: Any?)
    public fun warn(message: Any? = null, vararg optionalParams: Any?)
    public fun error(message: Any? = null, vararg optionalParams: Any?)
}

/**
 * Logger class for the model generation library
 *
 * This class acts as a forefront for any external loggers which is why it also implements the interface itself.
 */
public class LoggerClass : ModelLoggingInterface {
    private var logger: ModelLoggingInterface? = null

    override fun debug(message: Any?, vararg optionalParams: Any?) {
        logger?.debug(message, *optionalParams)
    }

    override fun info(message: Any?, vararg optionalParams: Any?) {
        logger?.info(message, *optionalParams)
    }

    override fun warn(message: Any?, vararg optionalParams: Any?) {
        logger?.warn(message, *optionalParams)
    }

    override fun error(message: Any?, vararg optionalParams: Any?) {
        logger?.error(message, *optionalParams)
    }

    /**
     * Sets the logger to use for the model generation library
     *
     * @param logger to add
     */
    public fun setLogger(logger: ModelLoggingInterface?) {
        this.logger = logger
    }
}

/** Global library logger (D18). */
public val Logger: LoggerClass = LoggerClass()
