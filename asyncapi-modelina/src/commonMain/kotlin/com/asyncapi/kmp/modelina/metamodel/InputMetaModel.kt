package com.asyncapi.kmp.modelina.metamodel

/**
 * Since each input processor can create multiple meta models this is a wrapper to a MetaModel to make that possible.
 *
 * Port of `models/InputMetaModel.ts`.
 */
open class InputMetaModel {
    var models: MutableMap<String, MetaModel> = LinkedHashMap()
    var originalInput: Any? = LinkedHashMap<String, Any?>()
}
