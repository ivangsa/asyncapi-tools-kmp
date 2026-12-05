package com.asyncapi.kmp.modelina.interpreter

import com.asyncapi.kmp.modelina.metamodel.CommonModel

// Upstream: src/interpreter/InterpretEnum.ts

/** Interpreter function for enum keyword. */
internal fun interpretEnum(schema: Schema, model: CommonModel) {
    for (enumValue in schema.enum ?: return) {
        if (schema.type == null) model.addTypes(inferTypeFromValue(enumValue))
        model.addEnum(enumValue)
    }
}
