package com.asyncapi.kmp.modelina.interpreter

import com.asyncapi.kmp.modelina.metamodel.CommonModel
import com.asyncapi.kmp.modelina.metamodel.isJsObject
import com.asyncapi.kmp.modelina.metamodel.jsGet
import com.asyncapi.kmp.modelina.util.Logger

/**
 * Interpreter function for not keyword.
 *
 * @param schema
 * @param model
 * @param interpreter
 * @param interpreterOptions to control the interpret process
 */
internal fun interpretNot(
    schema: Any?,
    model: CommonModel,
    interpreter: Interpreter,
    interpreterOptions: InterpreterOptions = Interpreter.defaultInterpreterOptions,
) {
    if (schema is Boolean) {
        return
    }
    val notSchema = jsGet(schema, "not") ?: return
    if (isJsObject(notSchema)) {
        val newInterpreterOptions = interpreterOptions.copy(allowInheritance = false)
        val notModel = interpreter.interpret(notSchema, newInterpreterOptions)
        if (notModel != null) {
            notModel.type?.let { model.removeType(it) }
            notModel.enum?.let { model.removeEnum(it) }
        }
    } else if (notSchema is Boolean) {
        Logger.warn(
            "Encountered boolean not schema for model ${model.`$id` ?: "undefined"}. This schema are not applied!",
            schema,
        )
    }
}
