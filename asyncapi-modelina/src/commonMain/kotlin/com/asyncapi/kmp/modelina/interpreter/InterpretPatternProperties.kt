package com.asyncapi.kmp.modelina.interpreter

import com.asyncapi.kmp.modelina.jscompat.jsOr
import com.asyncapi.kmp.modelina.metamodel.CommonModel
import com.asyncapi.kmp.modelina.metamodel.jsGet
import com.asyncapi.kmp.modelina.metamodel.objectEntries

/**
 * Interpreter function for patternProperties keyword.
 *
 * @param schema
 * @param model
 * @param interpreter
 * @param interpreterOptions to control the interpret process
 */
internal fun interpretPatternProperties(
    schema: Any?,
    model: CommonModel,
    interpreter: Interpreter,
    interpreterOptions: InterpreterOptions = Interpreter.defaultInterpreterOptions,
) {
    if (schema is Boolean) {
        return
    }
    for ((pattern, patternSchema) in objectEntries(jsOr(jsGet(schema, "patternProperties")) { emptyMap<String, Any?>() })) {
        val patternModel = interpreter.interpret(patternSchema, interpreterOptions)
        if (patternModel != null) {
            model.addPatternProperty(pattern, patternModel, schema)
        }
    }
}
