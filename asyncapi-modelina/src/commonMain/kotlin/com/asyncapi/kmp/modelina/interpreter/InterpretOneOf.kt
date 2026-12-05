package com.asyncapi.kmp.modelina.interpreter

import com.asyncapi.kmp.modelina.metamodel.CommonModel

// Upstream: src/interpreter/InterpretOneOf.ts

/** Interpreter function for oneOf keyword: oneOf schemas become union members. */
internal fun Interpreter.interpretOneOf(schema: Schema, model: CommonModel, ctx0: InterpretContext) {
    val oneOf = schema.oneOf ?: return
    if (schema.allOf != null || schema.properties != null) return
    val discriminator = discriminatorProperty(schema)
    val ctx = ctx0.copy(discriminator = discriminator)
    model.discriminator = discriminator
    for (oneOfSchema in oneOf) {
        val oneOfModel = interpret(oneOfSchema, ctx) ?: continue
        if (!oneOfModel.discriminator.isNullOrEmpty()) model.discriminator = oneOfModel.discriminator
        model.addItemUnion(oneOfModel)
    }
}
