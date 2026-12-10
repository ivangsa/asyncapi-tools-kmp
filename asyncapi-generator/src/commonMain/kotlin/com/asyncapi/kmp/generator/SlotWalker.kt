package com.asyncapi.kmp.generator

/** One rendering of a slot: [label] names it in diagnostics; [values] = slot keys of the template context (D35). */
internal class SlotItem(val label: String, val values: Map<String, Any?>)

/**
 * Items of each **Slot** (D36) for one run, in deterministic (document) order. Slot context keys:
 *
 * | slot | once per | keys |
 * |---|---|---|
 * | `common` | run | – |
 * | `producer`, `consumer` | run, if any producer/consumer **Service** | `services` (list of service contexts) |
 * | `*ByService` | **Service** | service context: `serviceName`, `operationRoleType`, `serviceSuffix`, `isProducer`, `operations`, `serviceOperationIds`, `messages` |
 * | `*ByOperation` | operation of a **Service** | service keys but `operations`/`serviceOperationIds`; `operation`, `operationId`, `channel`, `channelName`, `messages` (operation's) |
 * | `*ByChannel` | channel × **Service** (first-use order) | service keys; `channel`, `channelName`, `operations`, `channelOperationIds`, `messages` (of those operations) |
 * | `byMessage` | message (channel messages in document order, then unused `components.messages`; with operation filters only messages (incl. reply messages) of the selected operations, OQ27) | `message`, `messageName` (`components.messages` key, else channel key) |
 * | `bySchema` | `components.schemas` entry | `schema`, `schemaName` |
 * | `byServer` | `servers` entry | `server`, `serverName` |
 *
 * `operationRoleType` = [OperationRoleType] name (`EVENT_PRODUCER`, ...). Services come from
 * [AsyncApiSemantics.services] with the run's role and filters.
 *
 * Slot keys sit above the options in the template context, so they never reuse an option name: the ids of a
 * service's / channel's operations are `serviceOperationIds` / `channelOperationIds`, not `operationIds` (the
 * built-in filter option). [CONTEXT_KEYS] lists every key; manifest options may not use them
 * ([TemplateSetManifest.RESERVED_OPTION_NAMES]).
 *
 * Upstream: zenwave-sdk `AbstractAsyncapiGenerator.generate`, `processServiceOperations` (keys `serviceName`,
 * `operations`, `operation`, `messages`, `channel`, `channelName`, `operationRoleType`, `services`).
 */
internal class SlotWalker(
    private val semantics: AsyncApiSemantics,
    role: AsyncApiRole,
    private val filters: OperationFilters,
) {
    private val services = semantics.services(role, filters)
    private val cache = LinkedHashMap<TemplateSlot, List<SlotItem>>()

    fun items(slot: TemplateSlot): List<SlotItem> = cache.getOrPut(slot) { compute(slot) }

    private fun compute(slot: TemplateSlot): List<SlotItem> = when (slot) {
        TemplateSlot.COMMON -> listOf(SlotItem("common", emptyMap()))
        TemplateSlot.PRODUCER -> side(true, "producer")
        TemplateSlot.CONSUMER -> side(false, "consumer")
        TemplateSlot.PRODUCER_BY_SERVICE -> byService(true)
        TemplateSlot.CONSUMER_BY_SERVICE -> byService(false)
        TemplateSlot.PRODUCER_BY_OPERATION -> byOperation(true)
        TemplateSlot.CONSUMER_BY_OPERATION -> byOperation(false)
        TemplateSlot.PRODUCER_BY_CHANNEL -> byChannel(true)
        TemplateSlot.CONSUMER_BY_CHANNEL -> byChannel(false)
        TemplateSlot.BY_MESSAGE -> byMessage()
        TemplateSlot.BY_SCHEMA -> entries(semantics.document["components"].let { asMap(it)?.get("schemas") }, "schema", "schemaName")
        TemplateSlot.BY_SERVER -> entries(semantics.document["servers"], "server", "serverName")
    }

    private fun sideServices(producer: Boolean) = services.filter { it.isProducer == producer }

    private fun side(producer: Boolean, label: String): List<SlotItem> {
        val list = sideServices(producer)
        if (list.isEmpty()) return emptyList()
        return listOf(SlotItem(label, mapOf("services" to list.map { serviceContext(it) })))
    }

    private fun byService(producer: Boolean) = sideServices(producer).map { SlotItem(serviceLabel(it), serviceContext(it)) }

    private fun byOperation(producer: Boolean): List<SlotItem> = sideServices(producer).flatMap { service ->
        service.operations.map { operation ->
            val id = semantics.operationId(operation)
            val channel = semantics.channel(operation)
            val values = serviceKeys(service)
            values["operation"] = operation
            values["operationId"] = id
            values["channel"] = channel
            values["channelName"] = channel?.let { semantics.channelId(it) }
            values["messages"] = semantics.operationMessages(operation)
            SlotItem("${serviceLabel(service)} operation '$id'", values)
        }
    }

    private fun byChannel(producer: Boolean): List<SlotItem> = sideServices(producer).flatMap { service ->
        val groups = mutableListOf<Pair<Map<String, Any?>, MutableList<Map<String, Any?>>>>()
        for (operation in service.operations) {
            val channel = semantics.channel(operation) ?: continue
            val group = groups.firstOrNull { it.first === channel }
            if (group != null) group.second += operation else groups += channel to mutableListOf(operation)
        }
        groups.map { (channel, operations) ->
            val name = semantics.channelId(channel)
            val values = serviceKeys(service)
            values["channel"] = channel
            values["channelName"] = name
            values["operations"] = operations
            values["channelOperationIds"] = operations.map { semantics.operationId(it) }
            values["messages"] = semantics.operationMessages(operations)
            SlotItem("${serviceLabel(service)} channel '$name'", values)
        }
    }

    private fun byMessage(): List<SlotItem> {
        val components = asMap(asMap(semantics.document["components"])?.get("messages")).orEmpty()
        val found = mutableListOf<Pair<String, Map<String, Any?>>>()
        fun add(key: String, message: Map<String, Any?>) {
            if (found.any { it.second === message }) return
            found += (components.entries.firstOrNull { it.value === message }?.key ?: key) to message
        }
        for (channel in asMap(semantics.document["channels"]).orEmpty().values) {
            for ((key, message) in asMap(asMap(channel)?.get("messages")).orEmpty()) asMap(message)?.let { add(key, it) }
        }
        for ((key, message) in components) asMap(message)?.let { add(key, it) }
        if (filters != OperationFilters()) {
            val operations = services.flatMap { it.operations }
            val used = semantics.operationMessages(operations) + operations.flatMap { semantics.replyMessages(it) }
            found.retainAll { (_, message) -> used.any { it === message } }
        }
        return found.map { (name, message) -> SlotItem("message '$name'", mapOf("message" to message, "messageName" to name)) }
    }

    private fun entries(container: Any?, key: String, nameKey: String): List<SlotItem> =
        asMap(container).orEmpty().mapNotNull { (name, value) ->
            asMap(value)?.let { SlotItem("$key '$name'", mapOf(key to it, nameKey to name)) }
        }

    private fun serviceKeys(service: Service): LinkedHashMap<String, Any?> = linkedMapOf(
        "serviceName" to service.name,
        "operationRoleType" to service.roleType.name,
        "serviceSuffix" to service.roleType.serviceSuffix,
        "isProducer" to service.isProducer,
    )

    private fun serviceContext(service: Service): Map<String, Any?> = serviceKeys(service).apply {
        put("operations", service.operations)
        put("serviceOperationIds", service.operations.map { semantics.operationId(it) })
        put("messages", semantics.operationMessages(service.operations))
    }

    private fun serviceLabel(service: Service) = "service '${service.name}${service.roleType.serviceSuffix}'"

    companion object {
        /** Every slot context key (see the table above). */
        val CONTEXT_KEYS: Set<String> = linkedSetOf(
            "services", "serviceName", "operationRoleType", "serviceSuffix", "isProducer", "operations",
            "serviceOperationIds", "messages", "operation", "operationId", "channel", "channelName",
            "channelOperationIds", "message", "messageName", "schema", "schemaName", "server", "serverName",
        )
    }
}

@Suppress("UNCHECKED_CAST")
private fun asMap(value: Any?): Map<String, Any?>? = value as? Map<String, Any?>
