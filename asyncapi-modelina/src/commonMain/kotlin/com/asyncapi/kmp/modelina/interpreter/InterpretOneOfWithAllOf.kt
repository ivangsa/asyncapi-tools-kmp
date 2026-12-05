package com.asyncapi.kmp.modelina.interpreter

import com.asyncapi.kmp.modelina.jscompat.jsTruthy
import com.asyncapi.kmp.modelina.metamodel.CommonModel
import com.asyncapi.kmp.modelina.metamodel.jsGet
import com.asyncapi.kmp.modelina.metamodel.objectEntries

/**
 * Interpreter function for oneOf keyword combined with the allOf keyword.
 *
 * It merges the allOf schemas into all of the oneOf schemas. Shared properties are merged. The oneOf schemas are then added as union to the model.
 *
 * @param schema
 * @param model
 * @param interpreter
 * @param interpreterOptions to control the interpret process
 */
internal fun interpretOneOfWithAllOf(
    schema: Any?,
    model: CommonModel,
    interpreter: Interpreter,
    interpreterOptions: InterpreterOptions = Interpreter.defaultInterpreterOptions,
) {
    var options = interpreterOptions
    val oneOf = jsGet(schema, "oneOf")
    val allOf = jsGet(schema, "allOf")
    if (schema is Boolean ||
        !jsTruthy(oneOf) ||
        !jsTruthy(allOf) ||
        jsTruthy(jsGet(schema, "properties")) ||
        options.allowInheritance == true
    ) {
        return
    }
    allOf as List<*>

    for (allOfSchema in allOf) {
        val discriminator = interpreter.discriminatorProperty(allOfSchema)
        if (discriminator != null) {
            options = options.copy(discriminator = discriminator)
            model.discriminator = discriminator
        }
    }

    for (oneOfSchema in oneOf as List<*>) {
        val oneOfModel = interpreter.interpret(oneOfSchema, options) ?: continue

        val firstAllOfSchema = allOf.firstOrNull()
        val allOfSchemas = allOf.drop(1)

        if (firstAllOfSchema is Boolean) {
            continue
        }

        val allOfModel = interpreter.interpret(spreadObject(firstAllOfSchema), options) ?: continue

        for (allOfSchema in allOfSchemas) {
            interpreter.interpretAndCombineSchema(allOfSchema, allOfModel, firstAllOfSchema, options)
        }

        interpreter.interpretAndCombineSchema(oneOfSchema, allOfModel, firstAllOfSchema, options)
        allOfModel.`$id` = oneOfModel.`$id`

        model.addItemUnion(allOfModel)
    }
}

/** `{ ...value }`: new plain object (Map) with the own enumerable props of [value]. */
internal fun spreadObject(value: Any?): MutableMap<String, Any?> {
    val copy = LinkedHashMap<String, Any?>()
    if (value != null && value !is String) {
        for ((k, v) in objectEntries(value)) copy[k] = v
    }
    return copy
}
