package com.asyncapi.kmp.modelina.interpreter

import com.asyncapi.kmp.modelina.metamodel.CommonModel

// Upstream: src/interpreter/InterpretAdditionalProperties.ts

/** Interpreter function for additionalProperties keyword. */
internal fun Interpreter.interpretAdditionalProperties(schema: Schema, model: CommonModel, ctx: InterpretContext) {
    if (!isModelObject(model)) return
    val hasProperties = !schema.properties.isNullOrEmpty()
    //Only ignore additionalProperties if the schema already has properties defined, otherwise its gonna be interpreted as a map
    val defaultAdditionalProperties = !(hasProperties && ctx.ignoreAdditionalProperties)
    val additionalPropertiesModel = interpret(schema.additionalProperties ?: defaultAdditionalProperties, ctx) ?: return
    model.addAdditionalProperty(additionalPropertiesModel, schema, logger)
}
