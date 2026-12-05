package com.asyncapi.kmp.modelina.interpreter

import com.asyncapi.kmp.modelina.metamodel.CommonModel
import com.asyncapi.kmp.modelina.metamodel.jsGet
import com.asyncapi.kmp.modelina.metamodel.typeIncludes

/**
 * Interpreter function for additionalItems keyword.
 *
 * @param schema
 * @param model
 * @param interpreter
 * @param interpreterOptions to control the interpret process
 */
internal fun interpretAdditionalItems(
    schema: Any?,
    model: CommonModel,
    interpreter: Interpreter,
    interpreterOptions: InterpreterOptions = Interpreter.defaultInterpreterOptions,
) {
    // `model.type?.includes('array') === false`. QUIRK Q9 (fixed): string type compared by equality, upstream substring.
    if (schema is Boolean || (model.type != null && !typeIncludes(model.type, "array"))) {
        return
    }
    val hasArrayTypes = jsGet(schema, "items") != null
    var defaultAdditionalItems = true
    if (hasArrayTypes && interpreterOptions.ignoreAdditionalItems != null) {
        defaultAdditionalItems = !interpreterOptions.ignoreAdditionalItems
    }

    val additionalItemsModel = interpreter.interpret(
        jsGet(schema, "additionalItems") ?: defaultAdditionalItems,
        interpreterOptions,
    )
    if (additionalItemsModel != null) {
        model.addAdditionalItems(additionalItemsModel, schema)
    }
}
