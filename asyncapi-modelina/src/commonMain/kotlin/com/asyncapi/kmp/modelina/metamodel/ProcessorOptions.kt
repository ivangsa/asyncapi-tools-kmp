package com.asyncapi.kmp.modelina.metamodel

import com.asyncapi.kmp.modelina.interpreter.InterpreterOptions

/**
 * Options for the input processors. TS optional fields: `null` = undefined.
 *
 * Not yet ported fields (added with their option types):
 * - `jsonSchema?: JsonSchemaProcessorOptions` (M1.018)
 * - `openapi?: OpenAPIInputProcessorOptions` (M3.x)
 * - `asyncapi?: ParseOptions` (parser-js options; AsyncAPI input arrives pre-parsed, map contract)
 * - `typescript?: TypeScriptInputProcessorOptions`: excluded (D3)
 */
public data class ProcessorOptions(
    /**
     * @deprecated Use the `jsonSchema` options instead of `interpreter`
     */
    @Deprecated("Use the `jsonSchema` options instead of `interpreter`")
    val interpreter: InterpreterOptions? = null,
)
