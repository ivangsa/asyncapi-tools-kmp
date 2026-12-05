package com.asyncapi.kmp.modelina.interpreter

import com.asyncapi.kmp.modelina.metamodel.CommonModel
import com.asyncapi.kmp.modelina.util.Logger

// Upstream: src/interpreter/InterpretNot.ts

/** Interpreter function for not keyword: removes the types and enum values of the `not` schema. */
internal fun Interpreter.interpretNot(schema: Schema, model: CommonModel, ctx: InterpretContext) {
    when (val notSchema = schema.not) {
        is Boolean -> Logger.warn(
            "Encountered boolean not schema for model ${model.id ?: "undefined"}. This schema are not applied!",
            schema,
        )
        null -> {}
        else -> {
            val notModel = interpret(notSchema, ctx.copy(allowInheritance = false)) ?: return
            notModel.type?.let { model.removeType(it) }
            notModel.enum?.let { model.removeEnum(it) }
        }
    }
}
