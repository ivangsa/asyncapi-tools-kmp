package com.asyncapi.kmp.modelina.interpreter

import com.asyncapi.kmp.modelina.metamodel.CommonModel
import com.asyncapi.kmp.modelina.metamodel.ConstValue

// Upstream: src/interpreter/InterpretConst.ts

/** Interpreter function for const keyword (draft > 4). JSON `null` is a defined const. */
internal fun Interpreter.interpretConst(schema: Schema, model: CommonModel, ctx: InterpretContext) {
    if (!dialect.hasConst || !schema.hasConst) return
    val const = schema.const
    if (dialect.constAsEnum && !ctx.discriminator.isNullOrEmpty()) {
        model.enum = mutableListOf(const)
    }
    model.const = ConstValue(const)
    //If schema does not contain type interpret the schema
    if (schema.type == null) model.setType(inferTypeFromValue(const))
}
