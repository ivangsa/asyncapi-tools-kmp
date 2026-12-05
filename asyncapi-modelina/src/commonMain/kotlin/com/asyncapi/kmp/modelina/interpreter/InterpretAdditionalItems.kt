package com.asyncapi.kmp.modelina.interpreter

import com.asyncapi.kmp.modelina.metamodel.CommonModel

// Upstream: src/interpreter/InterpretAdditionalItems.ts

/** Interpreter function for additionalItems keyword. */
internal fun Interpreter.interpretAdditionalItems(schema: Schema, model: CommonModel, ctx: InterpretContext) {
    // QUIRK Q9 (fixed): string type compared by equality, upstream substring.
    if (model.type?.contains("array") == false) return
    val hasArrayTypes = schema.items != null
    val defaultAdditionalItems = !(hasArrayTypes && ctx.ignoreAdditionalItems)
    val additionalItemsModel = interpret(schema.additionalItems ?: defaultAdditionalItems, ctx) ?: return
    model.addAdditionalItems(additionalItemsModel, schema, logger)
}
