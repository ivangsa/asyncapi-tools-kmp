package com.asyncapi.kmp.modelina.interpreter

import com.asyncapi.kmp.modelina.jscompat.jsTruthy
import com.asyncapi.kmp.modelina.metamodel.CommonModel
import com.asyncapi.kmp.modelina.metamodel.jsGet

/**
 * Interpreter function for oneOf keyword.
 *
 * It puts the schema reference into the items field.
 *
 * @param schema
 * @param model
 * @param interpreter
 * @param interpreterOptions to control the interpret process
 */
internal fun interpretOneOf(
    schema: Any?,
    model: CommonModel,
    interpreter: Interpreter,
    interpreterOptions: InterpreterOptions = Interpreter.defaultInterpreterOptions,
) {
    val oneOf = jsGet(schema, "oneOf")
    if (schema is Boolean ||
        oneOf == null ||
        jsTruthy(jsGet(schema, "allOf")) ||
        jsTruthy(jsGet(schema, "properties"))
    ) {
        return
    }

    val discriminator = interpreter.discriminatorProperty(schema)
    val options = interpreterOptions.copy(discriminator = discriminator)
    model.discriminator = discriminator

    for (oneOfSchema in oneOf as List<*>) {
        val oneOfModel = interpreter.interpret(oneOfSchema, options) ?: continue

        if (jsTruthy(oneOfModel.discriminator)) {
            model.discriminator = oneOfModel.discriminator
        }

        model.addItemUnion(oneOfModel)
    }
}
