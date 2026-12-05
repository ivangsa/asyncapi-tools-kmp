package com.asyncapi.kmp.modelina.interpreter

import com.asyncapi.kmp.modelina.jscompat.jsTruthy
import com.asyncapi.kmp.modelina.metamodel.CommonModel
import com.asyncapi.kmp.modelina.metamodel.jsGet
import com.asyncapi.kmp.modelina.util.Logger

/**
 * Interpreter function for allOf keyword.
 *
 * It either merges allOf schemas into existing model or if allowed, create inheritance.
 *
 * @param schema
 * @param model
 * @param interpreter
 * @param interpreterOptions to control the interpret process
 */
internal fun interpretAllOf(
    schema: Any?,
    model: CommonModel,
    interpreter: Interpreter,
    interpreterOptions: InterpreterOptions = Interpreter.defaultInterpreterOptions,
) {
    var options = interpreterOptions
    val allOf = jsGet(schema, "allOf")
    if (schema is Boolean || allOf == null || jsTruthy(jsGet(schema, "oneOf"))) {
        return
    }
    allOf as List<*>

    for (subSchema in allOf) {
        val discriminator = interpreter.discriminatorProperty(subSchema)
        if (discriminator != null) {
            options = options.copy(discriminator = discriminator)
            model.discriminator = discriminator
        }
    }

    if (options.allowInheritance == true && options.disableCache == true) {
        throw Exception(
            "Inheritance is enabled in combination with allOf but cache is disabled. Inheritance will not work as expected.",
        )
    }

    // Interpret each sub-schema in allOf
    for (subSchema in allOf) {
        val subModel = interpreter.interpret(subSchema, options) ?: continue

        // If inheritance is allowed, add subModel as an extended model
        if (options.allowInheritance == true) {
            val freshModel = interpreter.interpret(subSchema, options.copy())
            if (freshModel != null && isModelObject(freshModel)) {
                Logger.info(
                    "Processing allOf, inheritance is enabled, ${model.`$id` ?: "undefined"} inherits from ${freshModel.`$id` ?: "undefined"}",
                    model,
                    subModel,
                )
                model.addExtendedModel(freshModel)
            }
        }

        Logger.info(
            "Processing allOf, inheritance is not enabled. AllOf model is merged together with already interpreted model",
            model,
            subModel,
        )

        interpreter.interpretAndCombineSchema(subSchema, model, schema, options)
    }
}
