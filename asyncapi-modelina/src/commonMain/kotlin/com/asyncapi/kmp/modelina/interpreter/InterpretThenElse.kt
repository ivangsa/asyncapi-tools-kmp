package com.asyncapi.kmp.modelina.interpreter

import com.asyncapi.kmp.modelina.metamodel.CommonModel
import com.asyncapi.kmp.modelina.metamodel.MergingOptions

// Upstream: src/interpreter/InterpretThenElse.ts

/** Interpreter function for then/else keywords (draft 7+): merges the schemas into the model, not constricting it. */
internal fun Interpreter.interpretThenElse(schema: Schema, model: CommonModel, ctx: InterpretContext) {
    if (!dialect.hasIfThenElse) return
    for (thenOrElse in listOf(schema.then, schema.`else`)) {
        val subSchema = thenOrElse.asSchema() ?: continue // `true`/`false` are not applied
        interpretAndCombine(subSchema, model, subSchema, ctx, MergingOptions(constrictModels = false))
    }
}
