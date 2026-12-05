package com.asyncapi.kmp.modelina.interpreter

import com.asyncapi.kmp.modelina.metamodel.CommonModel
import com.asyncapi.kmp.modelina.metamodel.jsGet

/**
 * Interpreter function for enum keyword
 *
 * @param schema
 * @param model
 */
internal fun interpretEnum(schema: Any?, model: CommonModel) {
    val enum = jsGet(schema, "enum")
    if (schema is Boolean || enum == null) {
        return
    }
    for (enumValue in enum as List<*>) {
        if (jsGet(schema, "type") == null) {
            // (`inferredType !== undefined` always true: `typeof` never returns undefined)
            val inferredType = inferTypeFromValue(enumValue)
            model.addTypes(inferredType)
        }
        model.addEnum(enumValue)
    }
}
