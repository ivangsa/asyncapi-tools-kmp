package com.asyncapi.kmp.modelina.util

import kotlin.jvm.JvmField

/**
 * Logging interface for the model generation library. All levels default to no-op; override the ones you need.
 * Passed in generator/processor options (D21); no global logger.
 *
 * Upstream: src/utils/LoggingInterface.ts
 *
 * @see NONE
 */
public interface ModelLogger {
    /** @param context models/schemas the message is about (upstream `optionalParams`). */
    public fun debug(message: String, vararg context: Any?) {}
    public fun info(message: String, vararg context: Any?) {}
    public fun warn(message: String, vararg context: Any?) {}
    public fun error(message: String, vararg context: Any?) {}

    public companion object {
        /** Discards everything (default). */
        @JvmField
        public val NONE: ModelLogger = object : ModelLogger {}
    }
}
