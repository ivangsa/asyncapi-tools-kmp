package com.asyncapi.kmp.modelina.interpreter

import com.asyncapi.kmp.modelina.metamodel.CommonModel
import com.asyncapi.kmp.modelina.metamodel.ConstValue
import com.asyncapi.kmp.modelina.metamodel.Draft4Schema
import com.asyncapi.kmp.modelina.metamodel.jsGet
import com.asyncapi.kmp.modelina.metamodel.jsHas

/**
 * Interpreter function for const keyword for draft version > 4
 *
 * @param schema
 * @param model
 * @param interpreterOptions to control the interpret process
 */
@Suppress("UNUSED_PARAMETER")
internal fun interpretConst(
    schema: Any?,
    model: CommonModel,
    interpreterOptions: InterpreterOptions = Interpreter.defaultInterpreterOptions,
) {
    // `schema.const === undefined`: JSON `null` is a defined const
    if (schema is Draft4Schema || schema is Boolean || !jsHas(schema, "const")) {
        return
    }

    // TODO(M3.001-M3.003): `(schema instanceof AsyncapiV2Schema || SwaggerV2Schema || OpenapiV3Schema) &&
    //  interpreterOptions.discriminator` -> `model.enum = [schema.const]`

    val const = jsGet(schema, "const")
    model.const = ConstValue(const)

    //If schema does not contain type interpret the schema
    if (jsGet(schema, "type") == null) {
        // (`inferredType !== undefined` always true: `typeof` never returns undefined)
        val inferredType = inferTypeFromValue(const)
        model.setType(inferredType)
    }
}
