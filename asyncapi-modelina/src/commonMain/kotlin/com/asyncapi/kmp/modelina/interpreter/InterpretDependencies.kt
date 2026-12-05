package com.asyncapi.kmp.modelina.interpreter

import com.asyncapi.kmp.modelina.metamodel.CommonModel

// Upstream: src/interpreter/InterpretDependencies.ts

/** Interpreter function for dependencies keyword: schema dependencies are merged, property dependencies skipped. */
internal fun Interpreter.interpretDependencies(schema: Schema, model: CommonModel, ctx: InterpretContext) {
    for (dependency in schema.dependencies?.values ?: return) {
        if (dependency !is List<*>) interpretAndCombine(dependency, model, schema, ctx)
    }
}
