package com.asyncapi.kmp.modelina.interpreter

import com.asyncapi.kmp.modelina.jscompat.jsTruthy
import com.asyncapi.kmp.modelina.metamodel.CommonModel
import com.asyncapi.kmp.modelina.metamodel.Draft4Schema
import com.asyncapi.kmp.modelina.metamodel.Draft6Schema
import com.asyncapi.kmp.modelina.metamodel.MergingOptions
import com.asyncapi.kmp.modelina.metamodel.jsGet

/**
 * Interpreter function for then/else keywords.
 *
 * It merges schemas into existing model
 *
 * @param schema
 * @param model
 * @param interpreter
 * @param interpreterOptions to control the interpret process
 */
@Suppress("FunctionName")
internal fun InterpretThenElse(
    schema: Any?,
    model: CommonModel,
    interpreter: Interpreter,
    interpreterOptions: InterpreterOptions = Interpreter.defaultInterpreterOptions,
) {
    if (schema is Boolean || schema is Draft4Schema || schema is Draft6Schema) {
        return
    }

    val thenSchema = jsGet(schema, "then")
    if (jsTruthy(thenSchema)) {
        interpretThenElseItem(thenSchema, model, interpreter, interpreterOptions)
    }

    val elseSchema = jsGet(schema, "else")
    if (jsTruthy(elseSchema)) {
        interpretThenElseItem(elseSchema, model, interpreter, interpreterOptions)
    }
}

private fun interpretThenElseItem(
    thenOrElseSchema: Any?,
    model: CommonModel,
    interpreter: Interpreter,
    interpreterOptions: InterpreterOptions,
) {
    if (thenOrElseSchema is Boolean || thenOrElseSchema is Draft4Schema || thenOrElseSchema is Draft6Schema) {
        return
    }

    interpreter.interpretAndCombineSchema(
        thenOrElseSchema,
        model,
        thenOrElseSchema,
        interpreterOptions,
        MergingOptions(constrictModels = false),
    )
}
