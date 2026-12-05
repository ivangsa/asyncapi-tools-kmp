package com.asyncapi.kmp.modelina.interpreter

import com.asyncapi.kmp.modelina.metamodel.CommonModel

// Upstream: src/interpreter/InterpretAnyOf.ts

/** Interpreter function for anyOf keyword: anyOf schemas become union members. */
internal fun Interpreter.interpretAnyOf(schema: Schema, model: CommonModel, ctx: InterpretContext) {
    for (anyOfSchema in schema.anyOf ?: return) {
        val anyOfModel = interpret(anyOfSchema, ctx) ?: continue
        model.addItemUnion(anyOfModel)
    }
}
