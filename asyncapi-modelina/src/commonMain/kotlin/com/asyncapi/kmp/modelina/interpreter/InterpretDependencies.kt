package com.asyncapi.kmp.modelina.interpreter

import com.asyncapi.kmp.modelina.metamodel.CommonModel
import com.asyncapi.kmp.modelina.metamodel.jsGet
import com.asyncapi.kmp.modelina.metamodel.objectEntries

/**
 * Interpreter function for dependencies keyword.
 *
 * @param schema
 * @param model
 */
internal fun interpretDependencies(
    schema: Any?,
    model: CommonModel,
    interpreter: Interpreter,
    interpreterOptions: InterpreterOptions = Interpreter.defaultInterpreterOptions,
) {
    val dependencies = jsGet(schema, "dependencies")
    if (schema is Boolean || dependencies == null) {
        return
    }
    for ((_, dependency) in objectEntries(dependencies)) {
        // Only handle schema dependency and skip property dependencies
        if (dependency !is List<*>) {
            interpreter.interpretAndCombineSchema(dependency, model, schema, interpreterOptions)
        }
    }
}
