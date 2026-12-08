package com.asyncapi.kmp.generator

import kotlin.jvm.JvmStatic

/**
 * **Role** of the generated code: the application the document describes ([PROVIDER]) or its counterpart ([CLIENT]).
 *
 * Upstream: zenwave-sdk `io.zenwave360.sdk.options.asyncapi.AsyncapiRoleType`
 */
public enum class AsyncApiRole(public val value: String) {
    PROVIDER("provider"),
    CLIENT("client"),
    ;

    public companion object {
        /** Role named [value] (`provider`/`client`), `null` when unknown. */
        @JvmStatic
        public fun fromValue(value: String?): AsyncApiRole? = entries.firstOrNull { it.value == value }
    }
}

/**
 * AsyncAPI 3 operation `action`, seen from the application the document describes.
 *
 * Upstream: zenwave-sdk `io.zenwave360.sdk.options.asyncapi.AsyncapiOperationType` (3.x values only)
 */
public enum class OperationAction(public val value: String) {
    SEND("send"),
    RECEIVE("receive"),
    ;

    public companion object {
        /** Action named [value] (`send`/`receive`), `null` when missing or unknown. */
        @JvmStatic
        public fun fromValue(value: Any?): OperationAction? = entries.firstOrNull { it.value == value }
    }
}

/**
 * Role × action: what an operation is for the generated code.
 *
 * | role \ action | `send` | `receive` |
 * |---|---|---|
 * | provider | [EVENT_PRODUCER] | [COMMAND_CONSUMER] |
 * | client | [EVENT_CONSUMER] | [COMMAND_PRODUCER] |
 *
 * Upstream: zenwave-sdk `AbstractAsyncapiGenerator.OperationRoleType`
 */
public enum class OperationRoleType(public val serviceSuffix: String) {
    EVENT_PRODUCER("EventsProducer"),
    EVENT_CONSUMER("EventsConsumer"),
    COMMAND_PRODUCER("CommandsProducer"),
    COMMAND_CONSUMER("CommandsConsumer"),
    ;

    /** `true` when the generated code sends the operation's messages. */
    public val isProducer: Boolean get() = this == EVENT_PRODUCER || this == COMMAND_PRODUCER

    public companion object {
        @JvmStatic
        public fun of(role: AsyncApiRole, action: OperationAction): OperationRoleType = when (action) {
            OperationAction.SEND -> if (role == AsyncApiRole.PROVIDER) EVENT_PRODUCER else EVENT_CONSUMER
            OperationAction.RECEIVE -> if (role == AsyncApiRole.PROVIDER) COMMAND_CONSUMER else COMMAND_PRODUCER
        }
    }
}
