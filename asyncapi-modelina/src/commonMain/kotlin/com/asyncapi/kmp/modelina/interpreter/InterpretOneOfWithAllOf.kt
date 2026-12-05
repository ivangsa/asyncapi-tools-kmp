package com.asyncapi.kmp.modelina.interpreter

import com.asyncapi.kmp.modelina.metamodel.CommonModel

// Upstream: src/interpreter/InterpretOneOfWithAllOf.ts

/**
 * Interpreter function for oneOf combined with allOf: the allOf schemas are merged into each oneOf schema
 * (shared properties merged); the results become union members.
 */
internal fun Interpreter.interpretOneOfWithAllOf(schema: Schema, model: CommonModel, ctx0: InterpretContext) {
    val oneOf = schema.oneOf ?: return
    val allOf = schema.allOf ?: return
    if (schema.properties != null || ctx0.allowInheritance) return
    var ctx = ctx0
    for (allOfSchema in allOf) {
        val discriminator = discriminatorProperty(allOfSchema) ?: continue
        ctx = ctx.copy(discriminator = discriminator)
        model.discriminator = discriminator
    }

    for (oneOfSchema in oneOf) {
        val oneOfModel = interpret(oneOfSchema, ctx) ?: continue
        val firstAllOfSchema = allOf.firstOrNull()
        if (firstAllOfSchema is Boolean) continue
        // `{ ...firstAllOfSchema }`: a fresh object, so never a cache hit
        val allOfModel = interpret(LinkedHashMap(firstAllOfSchema.asSchema().orEmpty()), ctx) ?: continue
        for (allOfSchema in allOf.drop(1)) {
            interpretAndCombine(allOfSchema, allOfModel, firstAllOfSchema, ctx)
        }
        interpretAndCombine(oneOfSchema, allOfModel, firstAllOfSchema, ctx)
        allOfModel.id = oneOfModel.id
        model.addItemUnion(allOfModel)
    }
}
