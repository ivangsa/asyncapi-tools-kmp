package com.asyncapi.kmp.modelina.interpreter

import com.asyncapi.kmp.modelina.jscompat.jsTruthy
import com.asyncapi.kmp.modelina.metamodel.CommonModel
import com.asyncapi.kmp.modelina.metamodel.jsGet

/**
 * Interpreter function for oneOf keyword combined with properties.
 *
 * It merges the properties of the schema into the oneOf schemas. Shared properties are merged. The oneOf schemas are then added as union to the model.
 *
 * @param schema
 * @param model
 * @param interpreter
 * @param interpreterOptions to control the interpret process
 */
internal fun interpretOneOfWithProperties(
    schema: Any?,
    model: CommonModel,
    interpreter: Interpreter,
    interpreterOptions: InterpreterOptions = Interpreter.defaultInterpreterOptions,
) {
    val oneOf = jsGet(schema, "oneOf")
    if (schema is Boolean ||
        !jsTruthy(oneOf) ||
        !jsTruthy(jsGet(schema, "properties")) ||
        jsTruthy(jsGet(schema, "allOf"))
    ) {
        return
    }

    val discriminator = interpreter.discriminatorProperty(schema)
    val options = interpreterOptions.copy(discriminator = discriminator)
    model.discriminator = discriminator

    for (oneOfSchema in oneOf as List<*>) {
        val oneOfModel = interpreter.interpret(oneOfSchema, options) ?: continue

        // `{ ...schema, oneOf: undefined }`: key removed (no own `undefined` props in the map contract)
        val schemaModel = interpreter.interpret(spreadObject(schema).apply { remove("oneOf") }, options) ?: continue

        interpreter.interpretAndCombineSchema(oneOfSchema, schemaModel, schema, options)
        model.setType(null as String?)
        schemaModel.`$id` = oneOfModel.`$id`

        model.addItemUnion(schemaModel)
    }
}
