package com.asyncapi.kmp.modelina.interpreter

import com.asyncapi.kmp.modelina.metamodel.CommonModel

// Upstream: src/interpreter/InterpretPatternProperties.ts

/** Interpreter function for patternProperties keyword. */
internal fun Interpreter.interpretPatternProperties(schema: Schema, model: CommonModel, ctx: InterpretContext) {
    for ((pattern, patternSchema) in schema.patternProperties.orEmpty()) {
        val patternModel = interpret(patternSchema, ctx) ?: continue
        model.addPatternProperty(pattern, patternModel, schema, logger)
    }
}
