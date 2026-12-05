package com.asyncapi.kmp.modelina.interpreter

import com.asyncapi.kmp.modelina.metamodel.CommonModel
import com.asyncapi.kmp.modelina.metamodel.jsGet

/**
 * Interpreter function for anyOf keyword.
 *
 * It puts the schema reference into the items field.
 *
 * @param schema
 * @param model
 * @param interpreter
 * @param interpreterOptions to control the interpret process
 */
internal fun interpretAnyOf(
    schema: Any?,
    model: CommonModel,
    interpreter: Interpreter,
    interpreterOptions: InterpreterOptions = Interpreter.defaultInterpreterOptions,
) {
    val anyOf = jsGet(schema, "anyOf")
    if (schema is Boolean || anyOf == null) {
        return
    }
    for (anyOfSchema in anyOf as List<*>) {
        val anyOfModel = interpreter.interpret(anyOfSchema, interpreterOptions) ?: continue
        model.addItemUnion(anyOfModel)
    }
}
