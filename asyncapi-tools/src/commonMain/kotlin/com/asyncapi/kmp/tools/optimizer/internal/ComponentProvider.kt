package com.asyncapi.kmp.tools.optimizer.internal

/**
 * Collects optimizable nodes from a (dereferenced) map-contract document.
 *
 * Matches parser-js `AsyncAPIDocument[type]().all().concat(components()[type]().all())` for the
 * types that actually exist on the document interface: servers, messages, channels, schemas,
 * operations, securitySchemes. Other names in the upstream table (`parameters`, `tags`, ...) are
 * never functions on the document, so `getAllComponents` returns `[]` for them
 * (Q402, kept).
 *
 * Upstream: packages/optimizer/src/ComponentProvider.ts
 */
internal fun getOptimizableComponents(root: Any?): List<OptimizableComponentGroup> {
    val doc = root.asStringMap() ?: return emptyList()
    val major = asyncApiMajor(doc)
    val groups = linkedMapOf<String, List<OptimizableComponent>>(
        "servers" to collectNamed(doc, "servers") + collectComponentNamed(doc, "servers"),
        "messages" to collectMessages(doc, major) + collectComponentNamed(doc, "messages"),
        "channels" to collectNamed(doc, "channels") + collectComponentNamed(doc, "channels"),
        "schemas" to collectSchemas(doc, major) + collectComponentNamed(doc, "schemas"),
        "operations" to collectOperations(doc, major) + collectComponentNamed(doc, "operations"),
        "securitySchemes" to collectComponentNamed(doc, "securitySchemes") + collectComponentNamed(doc, "securitySchemes"),
        // QUIRK Q402 (kept): remaining upstream keys have no document-level parser-js method → [].
        "serverVariables" to emptyList(),
        "parameters" to emptyList(),
        "correlationIds" to emptyList(),
        "replies" to emptyList(),
        "replyAddresses" to emptyList(),
        "externalDocs" to emptyList(),
        "tags" to emptyList(),
        "operationTraits" to emptyList(),
        "messageTraits" to emptyList(),
        "serverBindings" to emptyList(),
        "channelBindings" to emptyList(),
        "operationBindings" to emptyList(),
        "messageBindings" to emptyList(),
    )
    return groups.mapNotNull { (type, components) ->
        if (components.isEmpty()) null else OptimizableComponentGroup(type, components)
    }
}

private fun asyncApiMajor(doc: Map<String, Any?>): Int {
    val raw = doc["asyncapi"] as? String ?: return 3
    val major = raw.substringBefore('.').toIntOrNull()
    return major ?: 3
}

private fun collectNamed(doc: Map<String, Any?>, key: String): List<OptimizableComponent> {
    val map = doc[key].asStringMap() ?: return emptyList()
    val prefix = listOf(PathSeg.Key(key))
    return map.mapNotNull { (name, value) ->
        if (value == null) null else OptimizableComponent(child(prefix, name), value)
    }
}

private fun collectComponentNamed(doc: Map<String, Any?>, key: String): List<OptimizableComponent> {
    val map = doc["components"].asStringMap()?.get(key).asStringMap() ?: return emptyList()
    val prefix = listOf(PathSeg.Key("components"), PathSeg.Key(key))
    return map.mapNotNull { (name, value) ->
        if (value == null) null else OptimizableComponent(child(prefix, name), value)
    }
}

private fun collectOperations(doc: Map<String, Any?>, major: Int): List<OptimizableComponent> {
    if (major >= 3) return collectNamed(doc, "operations")
    val result = mutableListOf<OptimizableComponent>()
    val channels = doc["channels"].asStringMap() ?: return result
    for ((channelId, channel) in channels) {
        val ch = channel.asStringMap() ?: continue
        val channelPath = child(listOf(PathSeg.Key("channels")), channelId)
        for (action in listOf("publish", "subscribe")) {
            val op = ch[action] ?: continue
            result += OptimizableComponent(child(channelPath, action), op)
        }
    }
    return result
}

private fun collectMessages(doc: Map<String, Any?>, major: Int): List<OptimizableComponent> {
    val seen = IdentitySet()
    val result = mutableListOf<OptimizableComponent>()
    fun add(segments: List<PathSeg>, value: Any?) {
        if (value == null) return
        if (value is Map<*, *> || value is List<*>) {
            if (!seen.add(value)) return
        }
        result += OptimizableComponent(segments, value)
    }
    if (major >= 3) {
        val channels = doc["channels"].asStringMap() ?: return result
        for ((channelId, channel) in channels) {
            val messages = channel.asStringMap()?.get("messages").asStringMap() ?: continue
            val messagesPath = child(child(listOf(PathSeg.Key("channels")), channelId), "messages")
            for ((messageId, message) in messages) add(child(messagesPath, messageId), message)
        }
        return result
    }
    for (op in collectOperations(doc, 2)) {
        val message = op.component.asStringMap()?.get("message") ?: continue
        val messagePath = child(op.segments, "message")
        val oneOf = message.asStringMap()?.get("oneOf") as? List<*>
        if (oneOf != null) {
            val oneOfPath = child(messagePath, "oneOf")
            oneOf.forEachIndexed { index, item -> add(child(oneOfPath, index), item) }
        } else {
            add(messagePath, message)
        }
    }
    return result
}

private fun collectSchemas(doc: Map<String, Any?>, major: Int): List<OptimizableComponent> {
    val collected = IdentitySet()
    val result = mutableListOf<OptimizableComponent>()
    val seenOnPath = IdentitySet()

    fun consider(segments: List<PathSeg>, node: Any?) {
        val schemaMap = node.asStringMap() ?: return
        traverseSchema(schemaMap, segments, collected, result, seenOnPath)
    }

    if (major >= 3) {
        val channels = doc["channels"].asStringMap() ?: return result
        for ((channelId, channel) in channels) {
            val ch = channel.asStringMap() ?: continue
            val channelPath = child(listOf(PathSeg.Key("channels")), channelId)
            val messages = ch["messages"].asStringMap() ?: continue
            val messagesPath = child(channelPath, "messages")
            for ((messageId, message) in messages) {
                val msg = message.asStringMap() ?: continue
                val messagePath = child(messagesPath, messageId)
                msg["headers"]?.let { consider(child(messagePath, "headers"), it) }
                msg["payload"]?.let { consider(child(messagePath, "payload"), it) }
            }
        }
    } else {
        for (op in collectOperations(doc, 2)) {
            val message = op.component.asStringMap()?.get("message") ?: continue
            val messagePath = child(op.segments, "message")
            val oneOf = message.asStringMap()?.get("oneOf") as? List<*>
            if (oneOf != null) {
                val oneOfPath = child(messagePath, "oneOf")
                oneOf.forEachIndexed { index, item ->
                    val msg = item.asStringMap() ?: return@forEachIndexed
                    val mp = child(oneOfPath, index)
                    msg["headers"]?.let { consider(child(mp, "headers"), it) }
                    msg["payload"]?.let { consider(child(mp, "payload"), it) }
                }
            } else {
                val msg = message.asStringMap() ?: continue
                msg["headers"]?.let { consider(child(messagePath, "headers"), it) }
                msg["payload"]?.let { consider(child(messagePath, "payload"), it) }
            }
        }
        val channels = doc["channels"].asStringMap() ?: emptyMap()
        for ((channelId, channel) in channels) {
            val params = channel.asStringMap()?.get("parameters").asStringMap() ?: continue
            val channelPath = child(listOf(PathSeg.Key("channels")), channelId)
            val paramsPath = child(channelPath, "parameters")
            for ((name, parameter) in params) {
                val schema = parameter.asStringMap()?.get("schema") ?: continue
                consider(child(child(paramsPath, name), "schema"), schema)
            }
        }
    }
    return result
}

private fun traverseSchema(
    node: Map<String, Any?>,
    segments: List<PathSeg>,
    collected: IdentitySet,
    result: MutableList<OptimizableComponent>,
    seenOnPath: IdentitySet,
) {
    if (!seenOnPath.add(node)) return
    val types = schemaTypes(node)
    if (collected.add(node)) {
        result += OptimizableComponent(segments, node)
    }
    val body = schemaBody(node)
    if ("object" in types) {
        walkObjectFields(body, segments, collected, result, seenOnPath)
    }
    if ("array" in types) {
        walkArrayFields(body, segments, collected, result, seenOnPath)
    }
    walkCombiners(body, segments, collected, result, seenOnPath)
    seenOnPath.remove(node)
}

private fun walkObjectFields(
    body: Map<String, Any?>,
    segments: List<PathSeg>,
    collected: IdentitySet,
    result: MutableList<OptimizableComponent>,
    seenOnPath: IdentitySet,
) {
    body["properties"].asStringMap()?.forEach { (name, prop) ->
        val map = prop.asStringMap() ?: return@forEach
        traverseSchema(map, child(child(segments, "properties"), name), collected, result, seenOnPath)
    }
    body["additionalProperties"].asStringMap()?.let {
        traverseSchema(it, child(segments, "additionalProperties"), collected, result, seenOnPath)
    }
    body["propertyNames"].asStringMap()?.let {
        traverseSchema(it, child(segments, "propertyNames"), collected, result, seenOnPath)
    }
    body["patternProperties"].asStringMap()?.forEach { (name, prop) ->
        val map = prop.asStringMap() ?: return@forEach
        traverseSchema(map, child(child(segments, "patternProperties"), name), collected, result, seenOnPath)
    }
}

private fun walkArrayFields(
    body: Map<String, Any?>,
    segments: List<PathSeg>,
    collected: IdentitySet,
    result: MutableList<OptimizableComponent>,
    seenOnPath: IdentitySet,
) {
    when (val items = body["items"]) {
        is List<*> -> items.forEachIndexed { index, item ->
            val map = item.asStringMap() ?: return@forEachIndexed
            traverseSchema(map, child(child(segments, "items"), index), collected, result, seenOnPath)
        }
        is Map<*, *> -> items.asStringMap()?.let {
            traverseSchema(it, child(segments, "items"), collected, result, seenOnPath)
        }
    }
    body["additionalItems"].asStringMap()?.let {
        traverseSchema(it, child(segments, "additionalItems"), collected, result, seenOnPath)
    }
    body["contains"].asStringMap()?.let {
        traverseSchema(it, child(segments, "contains"), collected, result, seenOnPath)
    }
}

private fun walkCombiners(
    body: Map<String, Any?>,
    segments: List<PathSeg>,
    collected: IdentitySet,
    result: MutableList<OptimizableComponent>,
    seenOnPath: IdentitySet,
) {
    fun list(key: String) {
        val items = body[key] as? List<*> ?: return
        items.forEachIndexed { index, item ->
            val map = item.asStringMap() ?: return@forEachIndexed
            traverseSchema(map, child(child(segments, key), index), collected, result, seenOnPath)
        }
    }
    list("oneOf")
    list("anyOf")
    list("allOf")
    body["not"].asStringMap()?.let { traverseSchema(it, child(segments, "not"), collected, result, seenOnPath) }
    body["if"].asStringMap()?.let { traverseSchema(it, child(segments, "if"), collected, result, seenOnPath) }
    body["then"].asStringMap()?.let { traverseSchema(it, child(segments, "then"), collected, result, seenOnPath) }
    body["else"].asStringMap()?.let { traverseSchema(it, child(segments, "else"), collected, result, seenOnPath) }
    body["dependencies"].asStringMap()?.forEach { (name, dep) ->
        val map = dep.asStringMap() ?: return@forEach
        traverseSchema(map, child(child(segments, "dependencies"), name), collected, result, seenOnPath)
    }
    body["definitions"].asStringMap()?.forEach { (name, def) ->
        val map = def.asStringMap() ?: return@forEach
        traverseSchema(map, child(child(segments, "definitions"), name), collected, result, seenOnPath)
    }
}

/** Inner schema of a 3.x multi-format wrapper, else [node] itself. */
private fun schemaBody(node: Map<String, Any?>): Map<String, Any?> {
    val inner = node["schema"]
    return if (node["schemaFormat"] is String && inner is Map<*, *>) inner.asStringMap() ?: node else node
}

private fun schemaTypes(node: Map<String, Any?>): List<String> {
    val body = schemaBody(node)
    return when (val t = body["type"]) {
        is String -> listOf(t)
        is List<*> -> t.filterIsInstance<String>()
        else -> emptyList()
    }
}
