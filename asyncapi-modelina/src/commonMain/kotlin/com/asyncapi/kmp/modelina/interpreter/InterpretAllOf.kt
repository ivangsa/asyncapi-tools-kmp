package com.asyncapi.kmp.modelina.interpreter

import com.asyncapi.kmp.modelina.metamodel.CommonModel
import com.asyncapi.kmp.modelina.util.Logger

// Upstream: src/interpreter/InterpretAllOf.ts

/**
 * Interpreter function for allOf keyword.
 * Merges allOf schemas into the existing model or, if allowed, creates inheritance.
 */
internal fun Interpreter.interpretAllOf(schema: Schema, model: CommonModel, ctx0: InterpretContext) {
    val allOf = schema.allOf ?: return
    if (schema.oneOf != null) return
    var ctx = ctx0
    for (subSchema in allOf) {
        val discriminator = discriminatorProperty(subSchema) ?: continue
        ctx = ctx.copy(discriminator = discriminator)
        model.discriminator = discriminator
    }

    if (ctx.allowInheritance && ctx.disableCache) {
        throw Exception(
            "Inheritance is enabled in combination with allOf but cache is disabled. Inheritance will not work as expected.",
        )
    }

    // Interpret each sub-schema in allOf
    for (subSchema in allOf) {
        val subModel = interpret(subSchema, ctx) ?: continue

        // If inheritance is allowed, add subModel as an extended model
        if (ctx.allowInheritance) {
            val freshModel = interpret(subSchema, ctx)
            if (freshModel != null && isModelObject(freshModel)) {
                Logger.info(
                    "Processing allOf, inheritance is enabled, ${model.id ?: "undefined"} inherits from ${freshModel.id ?: "undefined"}",
                    model,
                    subModel,
                )
                model.addExtendedModel(freshModel)
            }
        }

        Logger.info(
            "Processing allOf, inheritance is not enabled. AllOf model is merged together with already interpreted model",
            model,
            subModel,
        )
        interpretAndCombine(subSchema, model, schema, ctx)
    }
}
