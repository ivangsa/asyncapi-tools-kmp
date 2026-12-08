package com.asyncapi.kmp.generator

import com.asyncapi.kmp.parser.AsyncApiDiagnostic
import com.asyncapi.kmp.parser.AsyncApiDiagnosticSeverity
import com.asyncapi.kmp.parser.AsyncApiDocument
import com.asyncapi.kmp.parser.jsonpath.JSONPath
import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic

/**
 * **Semantic helpers** (D35): the AsyncAPI 3 rules a generator needs, over the resolved map (map contract: `$ref`s
 * inlined, same target = same instance, parser ids) without a typed document layer.
 *
 * - operations and their ids (`operations` keys), channels and their ids (`channels` keys);
 * - role × action → producer/consumer ([roleType]);
 * - operation messages ⊆ channel messages ([operationMessages], [checkMessages]);
 * - reply ([reply], [replyChannel], [replyMessages]);
 * - filters ([matches]) and **Services** by tag ([services]).
 *
 * Arguments are nodes of [document] (operations, channels): they are found by identity, never by `equals` (documents
 * may be cyclic). Results keep document order and are never copies. Only 3.x documents are accepted ([of]).
 *
 * Upstream: zenwave-sdk `io.zenwave360.sdk.generators.AbstractAsyncapiGenerator`, `utils.AsyncAPIUtils` (3.x paths),
 * `processors.AsyncApiProcessor` (`operationId`, `x--channel`, `x--normalizedTagName`: computed here, not written into
 * the document).
 */
public class AsyncApiSemantics private constructor(
    /** The resolved AsyncAPI 3 document. */
    public val document: Map<String, Any?>,
) {
    /** Operations of the document (`$.operations`), in document order. */
    public fun operations(): List<Map<String, Any?>> = mapValues(document["operations"])

    /** Operation with id [operationId] (its key in `$.operations`), `null` when absent. */
    public fun operation(operationId: String): Map<String, Any?>? = asMap(asMap(document["operations"])?.get(operationId))

    /** Id of [operation]: its key in `$.operations`, `null` when it is not a document operation. */
    public fun operationId(operation: Map<String, Any?>): String? = keyOf(document["operations"], operation)

    /** The operation's `action`, `null` when missing or invalid. */
    public fun action(operation: Map<String, Any?>): OperationAction? = OperationAction.fromValue(operation["action"])

    /** Role × action of [operation] for code generated as [role]; `null` without a valid `action`. */
    public fun roleType(operation: Map<String, Any?>, role: AsyncApiRole): OperationRoleType? =
        action(operation)?.let { OperationRoleType.of(role, it) }

    /** The operation's channel (`channel`, resolved). */
    public fun channel(operation: Map<String, Any?>): Map<String, Any?>? = asMap(operation["channel"])

    /** Id of [channel]: its key in `$.channels` (else `$.components.channels`), `null` when not declared. */
    public fun channelId(channel: Map<String, Any?>): String? =
        keyOf(document["channels"], channel) ?: keyOf(JSONPath.get<Any?>(document, "$.components.channels"), channel)

    /** Messages of [channel] (`messages` values), in document order. */
    public fun channelMessages(channel: Map<String, Any?>): List<Map<String, Any?>> = mapValues(channel["messages"])

    /**
     * Messages of [operation]: its `messages` when present (even empty), else all messages of its channel
     * (as parser-js `Operation.messages()`). Valid documents give a subset of the channel's messages ([checkMessages]).
     */
    public fun operationMessages(operation: Map<String, Any?>): List<Map<String, Any?>> {
        val messages = operation["messages"]
        if (messages is List<*>) return messages.mapNotNull { asMap(it) }
        return channel(operation)?.let { channelMessages(it) }.orEmpty()
    }

    /** Messages of all [operations], each message once (by identity), in first-use order. */
    public fun operationMessages(operations: List<Map<String, Any?>>): List<Map<String, Any?>> {
        val seen = IdentitySet()
        return operations.flatMap { operationMessages(it) }.filter { seen.add(it) }
    }

    /** The operation's `reply` (Operation Reply Object), `null` when it is not a request/reply operation. */
    public fun reply(operation: Map<String, Any?>): Map<String, Any?>? = asMap(operation["reply"])

    /** Channel the reply is sent on (`reply.channel`), `null` without reply or when only `reply.address` is given. */
    public fun replyChannel(operation: Map<String, Any?>): Map<String, Any?>? = reply(operation)?.let { asMap(it["channel"]) }

    /**
     * Reply messages of [operation]: `reply.messages` when present (even empty), else all messages of the reply channel;
     * empty without reply. Same rule as [operationMessages] (and Modelina's AsyncAPI walker).
     */
    public fun replyMessages(operation: Map<String, Any?>): List<Map<String, Any?>> {
        val reply = reply(operation) ?: return emptyList()
        val messages = reply["messages"]
        if (messages is List<*>) return messages.mapNotNull { asMap(it) }
        return asMap(reply["channel"])?.let { channelMessages(it) }.orEmpty()
    }

    /**
     * **Service** name of [operation]: its first tag name as a type name (`customer-order` → `CustomerOrder`),
     * else [DEFAULT_SERVICE].
     */
    public fun serviceName(operation: Map<String, Any?>): String {
        val tag = (operation["tags"] as? List<*>)?.firstOrNull()
        val name = (if (tag is Map<*, *>) tag["name"] else tag) as? String ?: return DEFAULT_SERVICE
        return serviceTypeName(name)
    }

    /** `true` when [operation] passes [filters] (ids by `$.operations` key, binding types by `bindings` keys). */
    public fun matches(operation: Map<String, Any?>, filters: OperationFilters): Boolean {
        val id = operationId(operation)
        if (filters.operationIds.isNotEmpty() && id !in filters.operationIds) return false
        if (id != null && id in filters.excludeOperationIds) return false
        if (filters.bindingTypes.isEmpty()) return true
        val bindings = asMap(operation["bindings"]) ?: return false
        return bindings.keys.any { it in filters.bindingTypes }
    }

    /**
     * Operations passing [filters], grouped into **Services** by [serviceName] and role × action for [role]; operations
     * without a valid `action` are skipped. Services in order of their first operation, operations in document order.
     */
    @JvmOverloads
    public fun services(role: AsyncApiRole, filters: OperationFilters = OperationFilters()): List<Service> {
        val groups = LinkedHashMap<Pair<String, OperationRoleType>, MutableList<Map<String, Any?>>>()
        for (operation in operations()) {
            val roleType = roleType(operation, role) ?: continue
            if (!matches(operation, filters)) continue
            groups.getOrPut(serviceName(operation) to roleType) { mutableListOf() } += operation
        }
        return groups.map { (key, operations) -> Service(key.first, key.second, operations) }
    }

    /**
     * Operation messages ⊆ channel messages: an `ERROR` per operation message (or reply message) that is not one of
     * its channel's (reply channel's) messages, by identity. Empty for valid documents.
     */
    public fun checkMessages(): List<AsyncApiDiagnostic> {
        val diagnostics = mutableListOf<AsyncApiDiagnostic>()
        val operations = asMap(document["operations"]) ?: return diagnostics
        for ((id, value) in operations) {
            val operation = asMap(value) ?: continue
            val pointer = "/operations/${escapePointerToken(id)}"
            checkSubset(operation["messages"], channel(operation), "$pointer/messages", diagnostics, OPERATION_MESSAGE)
            val reply = reply(operation) ?: continue
            val replyChannel = asMap(reply["channel"]) ?: continue
            checkSubset(reply["messages"], replyChannel, "$pointer/reply/messages", diagnostics, REPLY_MESSAGE)
        }
        return diagnostics
    }

    private fun checkSubset(
        messages: Any?,
        channel: Map<String, Any?>?,
        pointer: String,
        diagnostics: MutableList<AsyncApiDiagnostic>,
        code: String,
    ) {
        if (messages !is List<*> || channel == null) return
        val channelMessages = channelMessages(channel)
        messages.forEachIndexed { index, message ->
            if (channelMessages.none { it === message }) {
                diagnostics += AsyncApiDiagnostic(
                    code = code,
                    severity = AsyncApiDiagnosticSeverity.ERROR,
                    message = "Message is not one of the messages of channel '${channelId(channel) ?: "?"}'",
                    pointer = "$pointer/$index",
                )
            }
        }
    }

    public companion object {
        /** [serviceName] of operations without tags. */
        public const val DEFAULT_SERVICE: String = "DefaultService"

        /** Diagnostic code: the document is not AsyncAPI 3.x ([check]). */
        public const val VERSION_UNSUPPORTED: String = "ASYNCAPI_VERSION_UNSUPPORTED"

        /** Diagnostic code: an operation message is not a message of the operation's channel ([checkMessages]). */
        public const val OPERATION_MESSAGE: String = "OPERATION_MESSAGE_NOT_IN_CHANNEL"

        /** Diagnostic code: a reply message is not a message of the reply channel ([checkMessages]). */
        public const val REPLY_MESSAGE: String = "OPERATION_REPLY_MESSAGE_NOT_IN_CHANNEL"

        /** `null` when [document] is an AsyncAPI 3.x document, else the reason it is rejected (2.x included). */
        @JvmStatic
        public fun check(document: Map<String, Any?>): AsyncApiDiagnostic? {
            val version = document["asyncapi"]
            if (version is String && MAJOR_3.matches(version)) return null
            val shown = if (version is String) "'$version'" else "missing"
            return AsyncApiDiagnostic(
                code = VERSION_UNSUPPORTED,
                severity = AsyncApiDiagnosticSeverity.ERROR,
                message = "Unsupported AsyncAPI version ($shown): the generator accepts AsyncAPI 3.x documents only",
                pointer = "/asyncapi",
            )
        }

        /** Helpers over [document]; throws [AsyncApiGeneratorException] when it is not AsyncAPI 3.x ([check]). */
        @JvmStatic
        public fun of(document: Map<String, Any?>): AsyncApiSemantics {
            check(document)?.let { throw AsyncApiGeneratorException(it) }
            return AsyncApiSemantics(document)
        }

        /** Helpers over the effective (resolved) view of a parsed [document]. */
        @JvmStatic
        public fun of(document: AsyncApiDocument): AsyncApiSemantics = of(document.effectiveSchema)

        private val MAJOR_3 = Regex("""3\.\d+\.\d+(?:[-+].*)?""")
    }
}

/**
 * A **Service**: operations with the same [name] (first tag) and [roleType], for which a template set generates one
 * producer or consumer API. Holds document nodes: no structural `equals`.
 */
public class Service internal constructor(
    public val name: String,
    public val roleType: OperationRoleType,
    public val operations: List<Map<String, Any?>>,
) {
    public val isProducer: Boolean get() = roleType.isProducer
}

/** A document the generator rejects ([diagnostic] says why). */
public class AsyncApiGeneratorException(
    public val diagnostic: AsyncApiDiagnostic,
) : IllegalArgumentException(diagnostic.message)

/** ZenWave `NamingUtils.asJavaTypeName`: words split on whitespace, `.`, `-`; all-caps words lowered; capitalized. */
internal fun serviceTypeName(name: String): String =
    name.replace(SEPARATORS, " ").split(" ").joinToString("") { word ->
        val w = if (word.isNotEmpty() && word.all { it.isUpperCase() }) word.lowercase() else word
        w.replaceFirstChar { it.uppercaseChar() }
    }.replace(LEADING_DIGITS, "")

// Explicit class: Java `\s` (D15).
private val SEPARATORS = Regex("[ \\t\\n\\u000B\\f\\r.-]")
private val LEADING_DIGITS = Regex("^\\d+")

@Suppress("UNCHECKED_CAST")
private fun asMap(value: Any?): Map<String, Any?>? = value as? Map<String, Any?>

private fun mapValues(container: Any?): List<Map<String, Any?>> = asMap(container)?.values?.mapNotNull { asMap(it) }.orEmpty()

private fun keyOf(container: Any?, value: Any): String? = asMap(container)?.entries?.firstOrNull { it.value === value }?.key

private fun escapePointerToken(value: String): String = value.replace("~", "~0").replace("/", "~1")

/** Identity set (document nodes may be cyclic: never hashed). */
private class IdentitySet {
    private val values = mutableListOf<Any>()
    fun add(value: Any): Boolean = if (values.any { it === value }) false else values.add(value)
}
