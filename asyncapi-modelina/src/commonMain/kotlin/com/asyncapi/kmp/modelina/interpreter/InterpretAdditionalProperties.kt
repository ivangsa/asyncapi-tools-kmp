package com.asyncapi.kmp.modelina.interpreter

import com.asyncapi.kmp.modelina.jscompat.jsOr
import com.asyncapi.kmp.modelina.metamodel.CommonModel
import com.asyncapi.kmp.modelina.metamodel.jsGet
import com.asyncapi.kmp.modelina.metamodel.objectEntries

/**
 * Interpreter function for additionalProperties keyword.
 *
 * @param schema
 * @param model
 * @param interpreter
 * @param interpreterOptions to control the interpret process
 */
internal fun interpretAdditionalProperties(
    schema: Any?,
    model: CommonModel,
    interpreter: Interpreter,
    interpreterOptions: InterpreterOptions = Interpreter.defaultInterpreterOptions,
) {
    if (schema is Boolean || !isModelObject(model)) {
        return
    }
    var defaultAdditionalProperties = true
    val hasProperties = objectEntries(jsOr(jsGet(schema, "properties")) { emptyMap<String, Any?>() }).isNotEmpty()
    //Only ignore additionalProperties if the schema already has properties defined, otherwise its gonna be interpreted as a map
    if (hasProperties && interpreterOptions.ignoreAdditionalProperties == true) {
        defaultAdditionalProperties = false
    }

    val additionalProperties = jsGet(schema, "additionalProperties") ?: defaultAdditionalProperties

    val additionalPropertiesModel = interpreter.interpret(additionalProperties, interpreterOptions)

    if (additionalPropertiesModel != null) {
        model.addAdditionalProperty(additionalPropertiesModel, schema)
    }
}
