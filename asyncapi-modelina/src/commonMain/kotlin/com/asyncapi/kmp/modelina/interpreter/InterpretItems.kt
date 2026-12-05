package com.asyncapi.kmp.modelina.interpreter

import com.asyncapi.kmp.modelina.metamodel.CommonModel

// Upstream: src/interpreter/InterpretItems.ts

/** Interpreter function for items keyword. */
internal fun Interpreter.interpretItems(schema: Schema, model: CommonModel, ctx: InterpretContext) {
    val items = schema.items ?: return
    model.addTypes("array")
    if (items is List<*>) {
        for ((index, itemSchema) in items.withIndex()) {
            val itemModel = interpret(itemSchema, ctx) ?: continue
            model.addItemTuple(itemModel, schema, index, logger)
        }
    } else {
        val itemModel = interpret(items, ctx) ?: return
        model.addItem(itemModel, schema, logger)
    }
}
