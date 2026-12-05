package com.asyncapi.kmp.modelina.interpreter

import com.asyncapi.kmp.modelina.jscompat.jsTruthy
import com.asyncapi.kmp.modelina.metamodel.CommonModel
import com.asyncapi.kmp.modelina.metamodel.jsGet
import com.asyncapi.kmp.modelina.metamodel.objectEntries

/**
 * Interpreter function for interpreting properties keyword.
 *
 * @param schema
 * @param model
 * @param interpreter
 * @param interpreterOptions to control the interpret process
 */
internal fun interpretProperties(
    schema: Any?,
    model: CommonModel,
    interpreter: Interpreter,
    interpreterOptions: InterpreterOptions = Interpreter.defaultInterpreterOptions,
) {
    val properties = jsGet(schema, "properties")
    if (schema is Boolean || properties == null || jsTruthy(jsGet(schema, "oneOf"))) {
        return
    }
    model.addTypes("object")

    for ((propertyName, propertySchema) in objectEntries(properties)) {
        val discriminator = if (propertyName == interpreterOptions.discriminator) interpreterOptions.discriminator else null

        if (jsTruthy(discriminator)) {
            model.discriminator = discriminator
        }

        val propertyModel = interpreter.interpret(propertySchema, interpreterOptions.copy(discriminator = discriminator))
        if (propertyModel != null) {
            model.addProperty(propertyName, propertyModel, schema)
        }
    }
}
