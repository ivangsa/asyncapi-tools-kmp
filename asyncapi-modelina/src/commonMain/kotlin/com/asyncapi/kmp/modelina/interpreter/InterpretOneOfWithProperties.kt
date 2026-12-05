package com.asyncapi.kmp.modelina.interpreter

import com.asyncapi.kmp.modelina.metamodel.CommonModel

// Upstream: src/interpreter/InterpretOneOfWithProperties.ts

/**
 * Interpreter function for oneOf combined with properties: the schema properties are merged into each oneOf
 * schema (shared properties merged); the results become union members.
 */
internal fun Interpreter.interpretOneOfWithProperties(schema: Schema, model: CommonModel, ctx0: InterpretContext) {
    val oneOf = schema.oneOf ?: return
    if (schema.properties == null || schema.allOf != null) return
    val discriminator = discriminatorProperty(schema)
    val ctx = ctx0.copy(discriminator = discriminator)
    model.discriminator = discriminator
    for (oneOfSchema in oneOf) {
        val oneOfModel = interpret(oneOfSchema, ctx) ?: continue
        // `{ ...schema, oneOf: undefined }`
        val schemaModel = interpret(LinkedHashMap(schema).apply { remove("oneOf") }, ctx) ?: continue
        interpretAndCombine(oneOfSchema, schemaModel, schema, ctx)
        model.setType(null)
        schemaModel.id = oneOfModel.id
        model.addItemUnion(schemaModel)
    }
}
