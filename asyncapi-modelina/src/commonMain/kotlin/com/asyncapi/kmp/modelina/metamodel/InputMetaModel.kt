package com.asyncapi.kmp.modelina.metamodel

/**
 * Since each input processor can create multiple meta models this is a wrapper to a MetaModel to make that possible.
 *
 * Port of `models/InputMetaModel.ts`.
 */
public class InputMetaModel {
    public var models: MutableMap<String, MetaModel> = LinkedHashMap()
    public var originalInput: Any? = LinkedHashMap<String, Any?>()
}
