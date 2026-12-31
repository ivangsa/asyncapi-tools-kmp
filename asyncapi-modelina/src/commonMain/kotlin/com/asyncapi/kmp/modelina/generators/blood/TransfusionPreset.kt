@file:JvmName("BloodPresets")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.blood

import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import com.asyncapi.kmp.modelina.render.PresetArgs
import com.asyncapi.kmp.modelina.render.PresetHook
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

private fun schemaId(schema: Any?): String? = (schema as? Map<*, *>)?.let {
    // A multi-format payload is `{schemaFormat, schema}`.
    val inner = it["schema"] as? Map<*, *> ?: it
    (inner["\$id"] ?: inner["x-parser-schema-id"]) as? String
}

/** The schema ids of the message payloads of an AsyncAPI document; `null` for other inputs. */
private fun payloadIds(input: Any?): Set<String>? {
    val document = input as? Map<*, *> ?: return null
    if (document["asyncapi"] == null) return null
    fun children(parent: Any?, key: String): List<Any?> = when (val value = (parent as? Map<*, *>)?.get(key)) {
        is Map<*, *> -> value.values.toList()
        is List<*> -> value
        else -> emptyList()
    }
    val operations = children(document, "operations")
    val channels = children(document, "channels") + operations.map { (it as? Map<*, *>)?.get("channel") }
    val messages = (channels + operations + operations.map { (it as? Map<*, *>)?.get("reply") } + document["components"]).flatMap { children(it, "messages") }
    return messages.mapNotNullTo(HashSet()) { schemaId((it as? Map<*, *>)?.get("payload")) }
}

private fun isPayload(model: ConstrainedMetaModel, inputModel: InputMetaModel): Boolean {
    val payloads = payloadIds(inputModel.originalInput) ?: return true
    return schemaId(model.originalInput) in payloads
}

private fun <M : ConstrainedMetaModel> deriveEvent(): PresetHook<PresetArgs<Any, M>> =
    PresetHook { if (isPayload(it.model, it.inputModel)) "${it.content}, events.Event" else it.content }

/**
 * Derives `events.Event` of [Transfusion](https://github.com/ZenWave360/blood-transfusion) for the message payloads, so
 * they can be published. An input that is not AsyncAPI has no messages: all its structs and unions derive it.
 */
public fun bloodTransfusionPreset(): BloodPreset = BloodPreset(
    structPreset = BloodStructPreset(derive = deriveEvent()),
    unionPreset = BloodUnionPreset(derive = deriveEvent()),
)
