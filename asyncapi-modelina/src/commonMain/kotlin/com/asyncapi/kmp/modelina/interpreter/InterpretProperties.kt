package com.asyncapi.kmp.modelina.interpreter

import com.asyncapi.kmp.modelina.metamodel.CommonModel

// Upstream: src/interpreter/InterpretProperties.ts

/** Interpreter function for properties keyword. */
internal fun Interpreter.interpretProperties(schema: Schema, model: CommonModel, ctx: InterpretContext) {
    val properties = schema.properties ?: return
    if (schema.oneOf != null) return
    model.addTypes("object")
    for ((propertyName, propertySchema) in properties) {
        val discriminator = ctx.discriminator?.takeIf { it == propertyName }
        if (!discriminator.isNullOrEmpty()) model.discriminator = discriminator
        val propertyModel = interpret(propertySchema, ctx.copy(discriminator = discriminator)) ?: continue
        model.addProperty(propertyName, propertyModel, schema, logger)
    }
}
