package com.asyncapi.kmp.modelina.interpreter

import com.asyncapi.kmp.modelina.metamodel.CommonModel
import com.asyncapi.kmp.modelina.metamodel.jsGet

/**
 * Interpreter function for items keyword.
 *
 * @param schema
 * @param model
 * @param interpreter
 * @param interpreterOptions to control the interpret process
 */
internal fun interpretItems(
    schema: Any?,
    model: CommonModel,
    interpreter: Interpreter,
    interpreterOptions: InterpreterOptions = Interpreter.defaultInterpreterOptions,
) {
    val items = jsGet(schema, "items")
    if (schema is Boolean || items == null) {
        return
    }
    model.addTypes("array")
    interpretArrayItems(schema, items, model, interpreter, interpreterOptions)
}

/**
 * Internal function to process all item schemas
 *
 * @param rootSchema
 * @param itemSchemas
 * @param model
 * @param interpreter
 * @param interpreterOptions to control the interpret process
 */
private fun interpretArrayItems(
    rootSchema: Any?,
    itemSchemas: Any?,
    model: CommonModel,
    interpreter: Interpreter,
    interpreterOptions: InterpreterOptions = Interpreter.defaultInterpreterOptions,
) {
    if (itemSchemas is List<*>) {
        for ((index, itemSchema) in itemSchemas.withIndex()) {
            val itemModel = interpreter.interpret(itemSchema, interpreterOptions)
            if (itemModel != null) {
                model.addItemTuple(itemModel, rootSchema, index)
            }
        }
    } else {
        val itemModel = interpreter.interpret(itemSchemas, interpreterOptions)
        if (itemModel != null) {
            model.addItem(itemModel, rootSchema)
        }
    }
}
